package farerules.dedup;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * Writes rules only after the duplicate check passes, inside a transaction that also locks the
 * markets being written (see {@link FareRuleRepository#lockKeys}). Check-then-insert without
 * that lock lets two concurrent writers both pass the check. Needs a replica set (transactions).
 */
@Service
public class FareRuleService {

    /** Rows per import transaction. Small enough to stay well inside transaction limits. */
    static final int IMPORT_CHUNK = 500;

    public enum Strategy { QUERY, AGGREGATE }

    public record ImportResult(int inserted, CheckReport report) {}

    private final FareRuleRepository repo;
    private final DuplicateChecker checker;
    private final AggregationChecker aggregationChecker;
    private final TransactionRunner tx;

    public FareRuleService(FareRuleRepository repo, DuplicateChecker checker,
                           AggregationChecker aggregationChecker, TransactionRunner tx) {
        this.repo = repo;
        this.checker = checker;
        this.aggregationChecker = aggregationChecker;
        this.tx = tx;
    }

    public Optional<FareRule> get(String id) {
        return repo.findById(id);
    }

    /** CRUD create. Returns the new document id. */
    public String create(FareRule rule) {
        return tx.inTransaction(() -> {
            repo.lockKeys(List.of(RuleKey.of(rule)));
            reject(checker.checkOne(rule, null));
            try {
                return repo.insert(rule);
            } catch (DuplicateKeyException e) {
                throw rejectedByIndex(rule, e);
            }
        });
    }

    /** CRUD update. The rule is compared with every rule except itself. */
    public boolean update(String id, FareRule rule) {
        return tx.inTransaction(() -> {
            repo.lockKeys(List.of(RuleKey.of(rule)));
            reject(checker.checkOne(rule, id));
            try {
                return repo.replace(id, rule);
            } catch (DuplicateKeyException e) {
                throw rejectedByIndex(rule, e);
            }
        });
    }

    /** CRUD delete is a soft delete: an INACTIVE rule never clashes, so no check is needed. */
    public boolean deactivate(String id) {
        return repo.deactivate(id);
    }

    public Optional<Finding> checkOne(FareRule rule, String excludeId) {
        return checker.checkOne(rule, excludeId);
    }

    public CheckReport checkBatch(List<FareRule> batch, Strategy strategy) {
        return strategy == Strategy.AGGREGATE
                ? aggregationChecker.checkBatch(batch)
                : checker.checkBatch(batch);
    }

    /**
     * Upload: check the whole file first (so the user gets every problem in one report), then
     * insert the accepted rows in chunks. Each chunk re-checks against the database under the
     * market locks, so a rule created by someone else after the first check is still caught.
     */
    public ImportResult importBatch(List<FareRule> batch, Strategy strategy) {
        CheckReport report = checkBatch(batch, strategy);
        List<Integer> accepted = report.acceptedRows();
        List<Finding> findings = new ArrayList<>(report.findings());
        int inserted = 0;
        for (int start = 0; start < accepted.size(); start += IMPORT_CHUNK) {
            List<Integer> rowNumbers = accepted.subList(start, Math.min(start + IMPORT_CHUNK, accepted.size()));
            List<FareRule> chunk = rowNumbers.stream().map(batch::get).toList();
            ChunkResult result = tx.inTransaction(() -> insertChunk(chunk));
            inserted += result.inserted();
            result.clashes().forEach(f -> findings.add(f.atRow(rowNumbers.get(f.rowIndex()))));
        }
        return new ImportResult(inserted, new CheckReport(report.strategy(), report.rows(),
                report.elapsedMillis(), findings));
    }

    private record ChunkResult(int inserted, List<Finding> clashes) {}

    private ChunkResult insertChunk(List<FareRule> chunk) {
        Set<String> keys = new LinkedHashSet<>();
        chunk.forEach(r -> keys.add(RuleKey.of(r)));
        repo.lockKeys(keys);
        List<InBatchDuplicates.Row> rows = DuplicateChecker.validRows(chunk, new ArrayList<>());
        List<Finding> clashes = checker.againstDatabase(rows);
        Set<Integer> clash = new HashSet<>();
        clashes.forEach(f -> clash.add(f.rowIndex()));
        List<FareRule> toInsert = new ArrayList<>();
        for (int i = 0; i < chunk.size(); i++) {
            if (!clash.contains(i)) {
                toInsert.add(chunk.get(i));
            }
        }
        repo.insertAll(toInsert);
        return new ChunkResult(toInsert.size(), clashes);
    }

    private static void reject(Optional<Finding> finding) {
        finding.ifPresent(f -> {
            throw new DuplicateRuleException(List.of(f));
        });
    }

    private static DuplicateRuleException rejectedByIndex(FareRule rule, DuplicateKeyException e) {
        return new DuplicateRuleException(List.of(new Finding(0, rule.ruleId(),
                Finding.Type.EXACT_DUPLICATE, RuleKey.of(rule), false, List.of(),
                "Rejected by a unique index (same market and start date, or same ruleId)")));
    }
}
