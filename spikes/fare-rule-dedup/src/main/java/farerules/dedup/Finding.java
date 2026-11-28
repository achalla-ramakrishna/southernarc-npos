package farerules.dedup;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Why one incoming row was rejected. */
public record Finding(
        int rowIndex,
        String ruleId,
        Type type,
        String ruleKey,
        boolean rateDiffers,
        List<Conflict> conflicts,
        String message) {

    public enum Type {
        /** The row fails basic validation (missing field, from after to, ...). */
        INVALID,
        /** An ACTIVE rule in the database has the same market, period and rate. */
        EXACT_DUPLICATE,
        /** An ACTIVE rule in the database has the same market and an overlapping period. */
        OVERLAPPING_PERIOD,
        /** An earlier row in the same upload has the same market and an overlapping period. */
        DUPLICATE_IN_BATCH
    }

    public enum Source { DATABASE, BATCH }

    public record Conflict(Source source, String ruleId, LocalDate effectiveFrom,
                           LocalDate effectiveTo, BigDecimal conversionRate) {

        static Conflict of(Source source, FareRule r) {
            return new Conflict(source, r.ruleId(), r.effectiveFrom(), r.effectiveTo(),
                    r.conversionRate());
        }
    }

    Finding atRow(int row) {
        return new Finding(row, ruleId, type, ruleKey, rateDiffers, conflicts, message);
    }

    static Finding invalid(int row, FareRule r, String message) {
        return new Finding(row, r.ruleId(), Type.INVALID, null, false, List.of(), message);
    }

    /** Builds the finding for a row that overlaps one or more existing database rules. */
    static Finding againstDatabase(int row, FareRule incoming, String key, List<FareRule> existing) {
        boolean exact = existing.stream().anyMatch(incoming::isExactCopyOf);
        boolean rateDiffers = existing.stream().anyMatch(e -> !incoming.sameRate(e));
        List<Conflict> conflicts = existing.stream().map(e -> Conflict.of(Source.DATABASE, e)).toList();
        String ids = String.join(", ", existing.stream().map(FareRule::ruleId).toList());
        return exact
                ? new Finding(row, incoming.ruleId(), Type.EXACT_DUPLICATE, key, rateDiffers, conflicts,
                        "Same market, period and rate as " + ids)
                : new Finding(row, incoming.ruleId(), Type.OVERLAPPING_PERIOD, key, rateDiffers, conflicts,
                        "Same market and overlapping period as " + ids
                                + (rateDiffers ? " with a different rate" : " (same rate)"));
    }

    static Finding inBatch(int row, FareRule incoming, String key, FareRule earlier) {
        return new Finding(row, incoming.ruleId(), Type.DUPLICATE_IN_BATCH, key,
                !incoming.sameRate(earlier), List.of(Conflict.of(Source.BATCH, earlier)),
                "Same market and overlapping period as row " + earlier.ruleId() + " in this upload");
    }
}
