package farerules.dedup;

import java.util.List;

/** Thrown when a write is refused because of a duplicate or invalid rule. */
public final class DuplicateRuleException extends RuntimeException {

    private final transient List<Finding> findings;

    public DuplicateRuleException(List<Finding> findings) {
        super(findings.get(0).message());
        this.findings = List.copyOf(findings);
    }

    public List<Finding> findings() {
        return findings;
    }
}
