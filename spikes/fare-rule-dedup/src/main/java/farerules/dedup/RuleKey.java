package farerules.dedup;

import java.util.List;
import java.util.Locale;
import org.bson.Document;

/**
 * The market a rule applies to. Two ACTIVE rules with the same key and overlapping
 * effective periods are duplicates, whatever their rates.
 *
 * <p>The key is stored on every document as {@code ruleKey} so that one indexed equality
 * match finds the candidates. Java ({@link #of}) and MongoDB ({@link #mongoExpression}) must
 * normalise the same way, otherwise backfilled keys will not match keys computed here.
 */
public final class RuleKey {

    /** The fields that identify a market. Agree this list with the rule owners. */
    public static final List<String> FIELDS =
            List.of("carrier", "origin", "destination", "cabin", "pointOfSale", "channel");

    public static final String ANY = "*";
    private static final String SEPARATOR = "|";

    private RuleKey() {}

    public static String of(FareRule r) {
        return String.join(SEPARATOR,
                normalise(r.carrier()), normalise(r.origin()), normalise(r.destination()),
                normalise(r.cabin()), normalise(r.pointOfSale()), normalise(r.channel()));
    }

    static String normalise(String value) {
        if (value == null || value.isBlank()) {
            return ANY;
        }
        return value.strip().toUpperCase(Locale.ROOT);
    }

    /** Aggregation expression that computes the same key on the server (used for backfill). */
    public static Document mongoExpression() {
        List<Object> parts = new java.util.ArrayList<>();
        for (int i = 0; i < FIELDS.size(); i++) {
            if (i > 0) {
                parts.add(SEPARATOR);
            }
            Document trimmed = new Document("$toUpper",
                    new Document("$trim", new Document("input",
                            new Document("$ifNull", List.of("$" + FIELDS.get(i), "")))));
            parts.add(new Document("$let", new Document("vars", new Document("v", trimmed))
                    .append("in", new Document("$cond",
                            List.of(new Document("$eq", List.of("$$v", "")), ANY, "$$v")))));
        }
        return new Document("$concat", parts);
    }
}
