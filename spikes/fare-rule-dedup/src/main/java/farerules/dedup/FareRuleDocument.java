package farerules.dedup;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

/** How a rule is stored. Fields are normalised and {@code ruleKey} is computed on write. */
@Document(collection = FareRuleRepository.RULES)
public record FareRuleDocument(
        @Id String id,
        String ruleId,
        String carrier,
        String origin,
        String destination,
        String cabin,
        String pointOfSale,
        String channel,
        String currency,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal conversionRate,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        String status,
        String ruleKey,
        Instant createdAt) {

    static FareRuleDocument from(FareRule r, String id) {
        return new FareRuleDocument(id, r.ruleId(),
                RuleKey.normalise(r.carrier()), RuleKey.normalise(r.origin()),
                RuleKey.normalise(r.destination()), RuleKey.normalise(r.cabin()),
                RuleKey.normalise(r.pointOfSale()), RuleKey.normalise(r.channel()),
                r.currency(), r.conversionRate(), r.effectiveFrom(), r.effectiveTo(),
                r.status() == null ? FareRule.ACTIVE : r.status(), RuleKey.of(r), Instant.now());
    }

    FareRule toRule() {
        return new FareRule(id, ruleId, carrier, origin, destination, cabin, pointOfSale, channel,
                currency, conversionRate, effectiveFrom, effectiveTo, status);
    }
}
