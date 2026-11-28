package farerules.dedup;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Result of checking a batch. Rows with no finding are safe to insert. */
public record CheckReport(String strategy, int rows, long elapsedMillis, List<Finding> findings) {

    public List<Integer> acceptedRows() {
        Set<Integer> rejected = findings.stream().map(Finding::rowIndex).collect(Collectors.toSet());
        return IntStream.range(0, rows).filter(i -> !rejected.contains(i)).boxed().toList();
    }

    public int rejectedCount() {
        return rows - acceptedRows().size();
    }
}
