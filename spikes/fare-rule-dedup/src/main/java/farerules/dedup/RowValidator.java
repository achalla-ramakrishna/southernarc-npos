package farerules.dedup;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** Field checks that must pass before a row is compared with anything. */
final class RowValidator {

    private static final Pattern AIRPORT = Pattern.compile("[A-Z]{3}");

    private RowValidator() {}

    static Optional<String> problem(FareRule r) {
        List<String> problems = new ArrayList<>();
        if (RuleKey.normalise(r.carrier()).equals(RuleKey.ANY)) {
            problems.add("carrier is required");
        }
        if (!AIRPORT.matcher(RuleKey.normalise(r.origin())).matches()) {
            problems.add("origin must be a 3-letter airport code");
        }
        if (!AIRPORT.matcher(RuleKey.normalise(r.destination())).matches()) {
            problems.add("destination must be a 3-letter airport code");
        }
        if (r.conversionRate() == null || r.conversionRate().compareTo(BigDecimal.ZERO) <= 0) {
            problems.add("conversionRate must be greater than zero");
        }
        if (r.effectiveFrom() == null || r.effectiveTo() == null) {
            problems.add("effectiveFrom and effectiveTo are required");
        } else if (r.effectiveFrom().isAfter(r.effectiveTo())) {
            problems.add("effectiveFrom is after effectiveTo");
        }
        return problems.isEmpty() ? Optional.empty() : Optional.of(String.join("; ", problems));
    }
}
