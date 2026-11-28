package farerules.dedup;

import com.mongodb.MongoWriteException;
import com.mongodb.ErrorCategory;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoClient;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Writes rules only after the duplicate check passes, inside a transaction that also locks the
 * markets being written (see {@link FareRuleRepository#lockKeys}). Check-then-insert without
 * that lock lets two concurrent writers both pass the check. Needs a replica set (transactions).
 */
public final class FareRuleService {

    /** Rows per import transaction. Small enough to stay well inside transaction limits. */
    static final int IMPORT_CHUNK = 500;

    private final MongoClient client;
    private final FareRuleRepository repo;
    private final DuplicateChecker checker;

    public FareRuleService(MongoClient client, FareRuleRepository repo) {
        this.client = client;
        this.repo = repo;
        this.checker = new DuplicateChecker(repo);
    }

    /** CRUD create. Returns the new document id. */
    public String create(FareRule rule) {
        return inTransaction(session -> {
            repo.lockKeys(session, List.of(RuleKey.of(rule)));
            reject(checker.checkOne(session, rule, null));
            try {
                return repo.insert(session, rule);
            } catch (MongoWriteException e) {
                throw translate(e, rule);
            }
        });
    }

    /** CRUD update. The rule is compared with every rule except itself. */
    public void update(String id, FareRule rule) {
        inTransaction(session -> {
            repo.lockKeys(session, List.of(RuleKey.of(rule)));
            reject(checker.checkOne(session, rule, id));
            repo.replace(session, id, rule);
            return null;
        });
    }

    /**
     * Upload: check the whole file first (so the user gets every problem in one report), then
     * insert the accepted rows in chunks. Each chunk re-checks against the database under the
     * market locks, so a rule created by someone else after the first check is still caught.
     */
    public CheckReport importBatch(List<FareRule> batch, CheckReport report) {
        List<Integer> accepted = report.acceptedRows();
        List<Finding> findings = new ArrayList<>(report.findings());
        for (int start = 0; start < accepted.size(); start += IMPORT_CHUNK) {
            List<Integer> rowNumbers = accepted.subList(start, Math.min(start + IMPORT_CHUNK, accepted.size()));
            List<FareRule> chunk = rowNumbers.stream().map(batch::get).toList();
            List<Finding> late = inTransaction(session -> {
                Set<String> keys = new LinkedHashSet<>();
                chunk.forEach(r -> keys.add(RuleKey.of(r)));
                repo.lockKeys(session, keys);
                List<InBatchDuplicates.Row> rows = DuplicateChecker.validRows(chunk, new ArrayList<>());
                List<Finding> clashes = checker.againstDatabase(session, rows);
                Set<Integer> clash = new HashSet<>();
                clashes.forEach(f -> clash.add(f.rowIndex()));
                List<FareRule> toInsert = new ArrayList<>();
                for (int i = 0; i < chunk.size(); i++) {
                    if (!clash.contains(i)) {
                        toInsert.add(chunk.get(i));
                    }
                }
                repo.insertMany(session, toInsert);
                return clashes;
            });
            late.forEach(f -> findings.add(f.atRow(rowNumbers.get(f.rowIndex()))));
        }
        return new CheckReport(report.strategy(), report.rows(), report.elapsedMillis(), findings);
    }

    private <T> T inTransaction(Function<ClientSession, T> body) {
        try (ClientSession session = client.startSession()) {
            return session.withTransaction(() -> body.apply(session));
        }
    }

    private static void reject(Optional<Finding> finding) {
        finding.ifPresent(f -> {
            throw new DuplicateRuleException(List.of(f));
        });
    }

    private static RuntimeException translate(MongoWriteException e, FareRule rule) {
        if (e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY) {
            return new DuplicateRuleException(List.of(new Finding(0, rule.ruleId(),
                    Finding.Type.EXACT_DUPLICATE, RuleKey.of(rule), false, List.of(),
                    "Rejected by the unique index: " + e.getError().getMessage())));
        }
        return e;
    }
}
