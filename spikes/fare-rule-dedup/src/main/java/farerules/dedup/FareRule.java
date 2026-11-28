package farerules.dedup;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One market fare conversion rule. {@code effectiveFrom} and {@code effectiveTo} are both
 * inclusive. {@code id} is the MongoDB {@code _id} (null for a rule that is not stored yet).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FareRule(
        String id,
        String ruleId,
        String carrier,
        String origin,
        String destination,
        String cabin,
        String pointOfSale,
        String channel,
        String currency,
        BigDecimal conversionRate,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        String status) {

    public static final String ACTIVE = "ACTIVE";

    public boolean overlaps(LocalDate from, LocalDate to) {
        return !effectiveFrom.isAfter(to) && !from.isAfter(effectiveTo);
    }

    /** Same market, same period and same rate: a copy of the other rule. */
    public boolean isExactCopyOf(FareRule other) {
        return effectiveFrom.equals(other.effectiveFrom)
                && effectiveTo.equals(other.effectiveTo)
                && sameRate(other);
    }

    public boolean sameRate(FareRule other) {
        return conversionRate != null && other.conversionRate != null
                && conversionRate.compareTo(other.conversionRate) == 0;
    }
}
