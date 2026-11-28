package farerules.dedup;

import com.mongodb.client.ClientSession;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Duplicate check using indexed queries, with the overlap comparison done in Java.
 *
 * <ul>
 *   <li>One row (CRUD create/update): one indexed {@code find}. Cost does not grow with the
 *       size of the collection.</li>
 *   <li>A batch (CSV/JSON upload): validate, find in-batch duplicates in memory, then one
 *       {@code $in} query per 1,000 distinct markets to fetch only the candidate rules.</li>
 * </ul>
 */
public final class DuplicateChecker {

    private final FareRuleRepository repo;

    public DuplicateChecker(FareRuleRepository repo) {
        this.repo = repo;
    }

    /** Checks one rule. Pass the rule's own id as {@code excludeId} when updating it. */
    public Optional<Finding> checkOne(FareRule rule, String excludeId) {
        return checkOne(null, rule, excludeId);
    }

    Optional<Finding> checkOne(ClientSession session, FareRule rule, String excludeId) {
        Optional<String> problem = RowValidator.problem(rule);
        if (problem.isPresent()) {
            return Optional.of(Finding.invalid(0, rule, problem.get()));
        }
        if (!FareRule.ACTIVE.equals(statusOf(rule))) {
            return Optional.empty(); // inactive rules never take effect, so they cannot clash
        }
        String key = RuleKey.of(rule);
        List<FareRule> existing = repo.findOverlapping(session, key,
                rule.effectiveFrom(), rule.effectiveTo(), excludeId);
        return existing.isEmpty() ? Optional.empty()
                : Optional.of(Finding.againstDatabase(0, rule, key, existing));
    }

    public CheckReport checkBatch(List<FareRule> batch) {
        long start = System.nanoTime();
        List<Finding> findings = new ArrayList<>();
        List<InBatchDuplicates.Row> rows = validRows(batch, findings);
        findings.addAll(InBatchDuplicates.find(rows));
        findings.addAll(againstDatabase(null, rows));
        findings.sort(Comparator.comparingInt(Finding::rowIndex));
        return new CheckReport("query", batch.size(), (System.nanoTime() - start) / 1_000_000, findings);
    }

    /** Validates rows; invalid ones become findings and are left out of later checks. */
    static List<InBatchDuplicates.Row> validRows(List<FareRule> batch, List<Finding> findings) {
        List<InBatchDuplicates.Row> rows = new ArrayList<>(batch.size());
        for (int i = 0; i < batch.size(); i++) {
            FareRule r = batch.get(i);
            Optional<String> problem = RowValidator.problem(r);
            if (problem.isPresent()) {
                findings.add(Finding.invalid(i, r, problem.get()));
            } else if (FareRule.ACTIVE.equals(statusOf(r))) {
                rows.add(new InBatchDuplicates.Row(i, r, RuleKey.of(r)));
            }
        }
        return rows;
    }

    List<Finding> againstDatabase(ClientSession session, List<InBatchDuplicates.Row> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<String> keys = new LinkedHashSet<>();
        LocalDate minFrom = LocalDate.MAX;
        LocalDate maxTo = LocalDate.MIN;
        for (InBatchDuplicates.Row row : rows) {
            keys.add(row.key());
            if (row.rule().effectiveFrom().isBefore(minFrom)) minFrom = row.rule().effectiveFrom();
            if (row.rule().effectiveTo().isAfter(maxTo)) maxTo = row.rule().effectiveTo();
        }
        Map<String, List<FareRule>> existingByKey = repo.findActiveByKeys(session, keys, minFrom, maxTo);
        List<Finding> findings = new ArrayList<>();
        for (InBatchDuplicates.Row row : rows) {
            List<FareRule> overlapping = existingByKey.getOrDefault(row.key(), List.of()).stream()
                    .filter(e -> e.overlaps(row.rule().effectiveFrom(), row.rule().effectiveTo()))
                    .toList();
            if (!overlapping.isEmpty()) {
                findings.add(Finding.againstDatabase(row.index(), row.rule(), row.key(), overlapping));
            }
        }
        return findings;
    }

    static String statusOf(FareRule r) {
        return r.status() == null ? FareRule.ACTIVE : r.status();
    }
}
