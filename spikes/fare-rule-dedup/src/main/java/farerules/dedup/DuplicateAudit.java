package farerules.dedup;

import java.util.ArrayList;
import java.util.List;
import org.bson.Document;

/**
 * Finds duplicates that are already inside the collection (legacy data, or writes that
 * bypassed the check). This is the job aggregation is best at: one pass over the collection,
 * sorted within each market, using the ruleKey index.
 */
public final class DuplicateAudit {

    private final FareRuleRepository repo;

    public DuplicateAudit(FareRuleRepository repo) {
        this.repo = repo;
    }

    public static List<Document> pipeline() {
        return List.of(
                new Document("$match", new Document("status", FareRule.ACTIVE)),
                new Document("$setWindowFields", new Document("partitionBy", "$ruleKey")
                        .append("sortBy", new Document("effectiveFrom", 1).append("_id", 1))
                        .append("output", new Document("earlier", new Document("$top", new Document()
                                .append("sortBy", new Document("effectiveTo", -1).append("_id", 1))
                                .append("output", new Document("ruleId", "$ruleId")
                                        .append("effectiveFrom", "$effectiveFrom")
                                        .append("effectiveTo", "$effectiveTo")
                                        .append("conversionRate", "$conversionRate")))
                                .append("window", new Document("documents", List.of("unbounded", -1)))))),
                new Document("$match", new Document("$expr", new Document("$and", List.of(
                        new Document("$ne", java.util.Arrays.asList("$earlier", null)),
                        new Document("$lte", List.of("$effectiveFrom", "$earlier.effectiveTo")))))),
                new Document("$project", new Document("_id", 0).append("ruleKey", 1).append("ruleId", 1)
                        .append("effectiveFrom", 1).append("effectiveTo", 1).append("conversionRate", 1)
                        .append("overlaps", "$earlier")));
    }

    public List<Document> run() {
        List<Document> out = new ArrayList<>();
        repo.rules().aggregate(pipeline()).allowDiskUse(true).into(out);
        return out;
    }
}
