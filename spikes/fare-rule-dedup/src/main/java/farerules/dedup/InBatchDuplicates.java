package farerules.dedup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds rows in one upload that duplicate each other, without touching the database.
 *
 * <p>Rows are grouped by key and each group is sorted by start date. One pass then keeps the
 * row with the latest end date seen so far: a row that starts on or before that end date
 * overlaps it. That is O(n log n) for the whole batch instead of comparing every pair.
 */
final class InBatchDuplicates {

    record Row(int index, FareRule rule, String key) {}

    private InBatchDuplicates() {}

    static List<Finding> find(List<Row> rows) {
        Map<String, List<Row>> byKey = new HashMap<>();
        for (Row row : rows) {
            byKey.computeIfAbsent(row.key(), k -> new ArrayList<>()).add(row);
        }
        List<Finding> findings = new ArrayList<>();
        Comparator<Row> byStartThenRow = Comparator
                .comparing((Row r) -> r.rule().effectiveFrom())
                .thenComparingInt(Row::index);
        for (List<Row> group : byKey.values()) {
            if (group.size() < 2) {
                continue;
            }
            group.sort(byStartThenRow);
            Row latestEnding = group.get(0);
            for (int i = 1; i < group.size(); i++) {
                Row current = group.get(i);
                if (!current.rule().effectiveFrom().isAfter(latestEnding.rule().effectiveTo())) {
                    // Report the later row in file order, so the first occurrence is kept.
                    Row kept = latestEnding.index() < current.index() ? latestEnding : current;
                    Row dropped = kept == current ? latestEnding : current;
                    findings.add(Finding.inBatch(dropped.index(), dropped.rule(), dropped.key(), kept.rule()));
                }
                if (current.rule().effectiveTo().isAfter(latestEnding.rule().effectiveTo())) {
                    latestEnding = current;
                }
            }
        }
        return findings;
    }
}
