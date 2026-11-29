package farerules.dedup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.aggregation.AggregationOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

/**
 * Duplicate check done entirely on the server with one aggregation pipeline.
 *
 * <p>The upload is written to a staging collection, then a pipeline over the staging rows:
 * <ol>
 *   <li>{@code $lookup} joins each row to ACTIVE rules with the same {@code ruleKey}
 *       (an indexed equality join) and keeps those whose period overlaps;</li>
 *   <li>{@code $setWindowFields} partitions the upload by {@code ruleKey}, sorts by start date
 *       and finds the earlier row with the latest end date, which is the in-batch overlap
 *       check done as a single sorted pass;</li>
 *   <li>{@code $match} returns only rows that have a problem.</li>
 * </ol>
 * Existing rules never leave the server, which is what makes this worth it for large uploads.
 * The staging rows can also back an "upload, review, confirm" screen.
 *
 * <p>The stages are written as raw documents and passed through MongoTemplate. Spring's typed
 * builders do not cover {@code $lookup} with both localField and a sub-pipeline together with
 * {@code $top} inside {@code $setWindowFields}, and raw stages match what you run in mongosh.
 */
@Service
public class AggregationChecker {

    private final MongoTemplate mongo;

    public AggregationChecker(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public CheckReport checkBatch(List<FareRule> batch) {
        long start = System.nanoTime();
        List<Finding> findings = new ArrayList<>();
        List<InBatchDuplicates.Row> rows = DuplicateChecker.validRows(batch, findings);
        String batchId = UUID.randomUUID().toString();
        try {
            stage(batchId, rows);
            for (Document d : mongo.aggregate(toAggregation(pipeline(batchId)),
                    FareRuleRepository.STAGING, Document.class)) {
                findings.addAll(toFindings(d, batch));
            }
        } finally {
            mongo.remove(Query.query(Criteria.where("batchId").is(batchId)), FareRuleRepository.STAGING);
        }
        findings.sort(Comparator.comparingInt(Finding::rowIndex));
        return new CheckReport("aggregate", batch.size(), (System.nanoTime() - start) / 1_000_000, findings);
    }

    static Aggregation toAggregation(List<Document> stages) {
        List<AggregationOperation> ops = stages.stream()
                .map(stage -> (AggregationOperation) context -> stage).toList();
        return Aggregation.newAggregation(ops)
                .withOptions(AggregationOptions.builder().allowDiskUse(true).build());
    }

    private void stage(String batchId, List<InBatchDuplicates.Row> rows) {
        Date now = new Date();
        List<Document> docs = new ArrayList<>(Math.min(rows.size(), 10_000));
        for (InBatchDuplicates.Row row : rows) {
            docs.add(new Document("batchId", batchId)
                    .append("rowIndex", row.index())
                    .append("ruleId", row.rule().ruleId())
                    .append("ruleKey", row.key())
                    .append("conversionRate", new Decimal128(row.rule().conversionRate()))
                    .append("effectiveFrom", FareRuleRepository.toDate(row.rule().effectiveFrom()))
                    .append("effectiveTo", FareRuleRepository.toDate(row.rule().effectiveTo()))
                    .append("createdAt", now));
            if (docs.size() == 10_000) {
                mongo.insert(docs, FareRuleRepository.STAGING);
                docs = new ArrayList<>(10_000);
            }
        }
        if (!docs.isEmpty()) {
            mongo.insert(docs, FareRuleRepository.STAGING);
        }
    }

    /** The pipeline, also shown in the README for use from mongosh. */
    static List<Document> pipeline(String batchId) {
        Document overlapsThisRow = new Document("$and", List.of(
                new Document("$lte", List.of("$effectiveFrom", "$$to")),
                new Document("$gte", List.of("$effectiveTo", "$$from"))));
        return List.of(
                new Document("$match", new Document("batchId", batchId)),
                new Document("$lookup", new Document("from", FareRuleRepository.RULES)
                        .append("localField", "ruleKey")
                        .append("foreignField", "ruleKey")
                        .append("let", new Document("from", "$effectiveFrom").append("to", "$effectiveTo"))
                        .append("pipeline", List.of(
                                new Document("$match", new Document("status", FareRule.ACTIVE)
                                        .append("$expr", overlapsThisRow)),
                                new Document("$project", new Document("_id", 0).append("ruleId", 1)
                                        .append("effectiveFrom", 1).append("effectiveTo", 1)
                                        .append("conversionRate", 1)),
                                new Document("$limit", 20)))
                        .append("as", "dbConflicts")),
                new Document("$setWindowFields", new Document("partitionBy", "$ruleKey")
                        .append("sortBy", new Document("effectiveFrom", 1).append("rowIndex", 1))
                        .append("output", new Document("earlier", new Document("$top", new Document()
                                .append("sortBy", new Document("effectiveTo", -1).append("rowIndex", 1))
                                .append("output", new Document("rowIndex", "$rowIndex")
                                        .append("effectiveTo", "$effectiveTo")))
                                .append("window", new Document("documents", List.of("unbounded", -1)))))),
                new Document("$addFields", new Document("batchOverlap", new Document("$and", List.of(
                        new Document("$ne", java.util.Arrays.asList("$earlier", null)),
                        new Document("$lte", List.of("$effectiveFrom", "$earlier.effectiveTo")))))),
                new Document("$match", new Document("$or", List.of(
                        new Document("dbConflicts.0", new Document("$exists", true)),
                        new Document("batchOverlap", true)))),
                new Document("$project", new Document("_id", 0).append("rowIndex", 1)
                        .append("ruleKey", 1).append("dbConflicts", 1).append("batchOverlap", 1)
                        .append("earlier", 1)));
    }

    private static List<Finding> toFindings(Document d, List<FareRule> batch) {
        int row = d.getInteger("rowIndex");
        FareRule incoming = batch.get(row);
        String key = d.getString("ruleKey");
        List<Finding> out = new ArrayList<>(2);
        List<Document> db = d.getList("dbConflicts", Document.class);
        if (!db.isEmpty()) {
            List<FareRule> existing = db.stream().map(c -> new FareRule(null, c.getString("ruleId"),
                    null, null, null, null, null, null, null,
                    ((Decimal128) c.get("conversionRate")).bigDecimalValue(),
                    FareRuleRepository.toLocalDate(c.getDate("effectiveFrom")),
                    FareRuleRepository.toLocalDate(c.getDate("effectiveTo")), FareRule.ACTIVE)).toList();
            out.add(Finding.againstDatabase(row, incoming, key, existing));
        }
        if (Boolean.TRUE.equals(d.getBoolean("batchOverlap"))) {
            int earlierRow = d.get("earlier", Document.class).getInteger("rowIndex");
            // Keep the first occurrence in file order, as the query strategy does.
            int dropped = Math.max(row, earlierRow);
            int kept = Math.min(row, earlierRow);
            out.add(Finding.inBatch(dropped, batch.get(dropped), key, batch.get(kept)));
        }
        return out;
    }
}
