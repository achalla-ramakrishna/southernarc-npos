package farerules.dedup;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.gte;
import static com.mongodb.client.model.Filters.in;
import static com.mongodb.client.model.Filters.lte;
import static com.mongodb.client.model.Filters.ne;

import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;

/** MongoDB access for fare rules. Dates are stored as UTC midnight; rates as Decimal128. */
public final class FareRuleRepository {

    public static final String RULES = "fare_rules";
    public static final String KEY_LOCKS = "fare_rule_key_locks";
    public static final String STAGING = "fare_rules_staging";

    /** Keys per $in query. Keeps each query small; the index does the work per key. */
    static final int KEY_CHUNK = 1_000;

    private final MongoDatabase db;
    private final MongoCollection<Document> rules;

    public FareRuleRepository(MongoDatabase db) {
        this.db = db;
        this.rules = db.getCollection(RULES);
    }

    public MongoDatabase database() {
        return db;
    }

    public MongoCollection<Document> rules() {
        return rules;
    }

    /**
     * Indexes the duplicate check relies on.
     * <ul>
     *   <li>{@code ruleKey, status, effectiveFrom}: serves every candidate lookup.</li>
     *   <li>Unique on {@code ruleKey, effectiveFrom} for ACTIVE rules: a last line of defence
     *       the database enforces itself, even against writers that skip the check.</li>
     * </ul>
     */
    public void ensureIndexes() {
        rules.createIndex(Indexes.ascending("ruleKey", "status", "effectiveFrom", "effectiveTo"),
                new IndexOptions().name("ruleKey_status_period"));
        rules.createIndex(Indexes.ascending("ruleKey", "effectiveFrom"),
                new IndexOptions().name("uniq_active_ruleKey_start").unique(true)
                        .partialFilterExpression(eq("status", FareRule.ACTIVE)));
        rules.createIndex(Indexes.ascending("ruleId"),
                new IndexOptions().name("uniq_ruleId").unique(true));
        MongoCollection<Document> staging = db.getCollection(STAGING);
        staging.createIndex(Indexes.ascending("batchId", "ruleKey", "effectiveFrom"),
                new IndexOptions().name("batch_key_start"));
        staging.createIndex(Indexes.ascending("createdAt"),
                new IndexOptions().name("ttl_1d").expireAfter(1L, java.util.concurrent.TimeUnit.DAYS));
    }

    /** Computes ruleKey on the server for documents imported without one (e.g. by mongoimport). */
    public long backfillRuleKeys() {
        return rules.updateMany(new Document(),
                List.of(new Document("$set", new Document("ruleKey", RuleKey.mongoExpression()))))
                .getModifiedCount();
    }

    /** Single-row check: ACTIVE rules for this market whose period overlaps [from, to]. */
    public List<FareRule> findOverlapping(ClientSession session, String ruleKey,
                                          LocalDate from, LocalDate to, String excludeId) {
        List<Bson> filters = new ArrayList<>(List.of(
                eq("ruleKey", ruleKey),
                eq("status", FareRule.ACTIVE),
                lte("effectiveFrom", toDate(to)),
                gte("effectiveTo", toDate(from))));
        if (excludeId != null) {
            filters.add(ne("_id", new ObjectId(excludeId)));
        }
        var cursor = session == null ? rules.find(and(filters)) : rules.find(session, and(filters));
        List<FareRule> out = new ArrayList<>();
        cursor.projection(CANDIDATE_FIELDS).forEach(d -> out.add(fromDocument(d)));
        return out;
    }

    /**
     * Batch check: every ACTIVE rule for the given markets whose period touches [minFrom, maxTo],
     * grouped by key. One query per {@value #KEY_CHUNK} distinct keys.
     */
    public Map<String, List<FareRule>> findActiveByKeys(ClientSession session, Collection<String> keys,
                                                        LocalDate minFrom, LocalDate maxTo) {
        Map<String, List<FareRule>> byKey = new HashMap<>();
        List<String> all = new ArrayList<>(keys);
        for (int start = 0; start < all.size(); start += KEY_CHUNK) {
            List<String> chunk = all.subList(start, Math.min(start + KEY_CHUNK, all.size()));
            Bson filter = and(in("ruleKey", chunk), eq("status", FareRule.ACTIVE),
                    lte("effectiveFrom", toDate(maxTo)), gte("effectiveTo", toDate(minFrom)));
            var cursor = session == null ? rules.find(filter) : rules.find(session, filter);
            cursor.projection(CANDIDATE_FIELDS).batchSize(5_000).forEach(d ->
                    byKey.computeIfAbsent(d.getString("ruleKey"), k -> new ArrayList<>()).add(fromDocument(d)));
        }
        return byKey;
    }

    public String insert(ClientSession session, FareRule rule) {
        Document doc = toDocument(rule);
        rules.insertOne(session, doc);
        return doc.getObjectId("_id").toHexString();
    }

    public void insertMany(ClientSession session, List<FareRule> batch) {
        if (!batch.isEmpty()) {
            rules.insertMany(session, batch.stream().map(FareRuleRepository::toDocument).toList());
        }
    }

    public void replace(ClientSession session, String id, FareRule rule) {
        Document doc = toDocument(rule);
        doc.remove("_id");
        rules.replaceOne(session, eq("_id", new ObjectId(id)), doc);
    }

    /**
     * Writes to one small document per market inside the caller's transaction. Two transactions
     * that touch the same market then conflict, so one of them is retried and sees the other's
     * insert. Without this, two concurrent creates could both pass the overlap check.
     */
    public void lockKeys(ClientSession session, Collection<String> keys) {
        MongoCollection<Document> locks = db.getCollection(KEY_LOCKS);
        for (String key : keys.stream().sorted().toList()) { // fixed order avoids lock cycles
            locks.updateOne(session, eq("_id", key), Updates.inc("version", 1L),
                    new UpdateOptions().upsert(true));
        }
    }

    // --- mapping ---------------------------------------------------------------------------

    static final Bson CANDIDATE_FIELDS = Projections.include(
            "ruleId", "ruleKey", "conversionRate", "effectiveFrom", "effectiveTo", "status");

    public static Document toDocument(FareRule r) {
        Document d = new Document();
        if (r.id() != null) {
            d.put("_id", new ObjectId(r.id()));
        }
        d.append("ruleId", r.ruleId())
                .append("carrier", RuleKey.normalise(r.carrier()))
                .append("origin", RuleKey.normalise(r.origin()))
                .append("destination", RuleKey.normalise(r.destination()))
                .append("cabin", RuleKey.normalise(r.cabin()))
                .append("pointOfSale", RuleKey.normalise(r.pointOfSale()))
                .append("channel", RuleKey.normalise(r.channel()))
                .append("currency", r.currency())
                .append("conversionRate", new Decimal128(r.conversionRate()))
                .append("effectiveFrom", toDate(r.effectiveFrom()))
                .append("effectiveTo", toDate(r.effectiveTo()))
                .append("status", r.status() == null ? FareRule.ACTIVE : r.status())
                .append("ruleKey", RuleKey.of(r))
                .append("createdAt", new Date());
        return d;
    }

    public static FareRule fromDocument(Document d) {
        Object rate = d.get("conversionRate");
        BigDecimal conversionRate = rate instanceof Decimal128 dec ? dec.bigDecimalValue()
                : rate instanceof Number n ? new BigDecimal(n.toString()) : null;
        ObjectId id = d.getObjectId("_id");
        return new FareRule(id == null ? null : id.toHexString(), d.getString("ruleId"),
                d.getString("carrier"), d.getString("origin"), d.getString("destination"),
                d.getString("cabin"), d.getString("pointOfSale"), d.getString("channel"),
                d.getString("currency"), conversionRate,
                toLocalDate(d.getDate("effectiveFrom")), toLocalDate(d.getDate("effectiveTo")),
                d.getString("status"));
    }

    static Date toDate(LocalDate d) {
        return Date.from(d.atStartOfDay(ZoneOffset.UTC).toInstant());
    }

    static LocalDate toLocalDate(Date d) {
        return d == null ? null : d.toInstant().atZone(ZoneOffset.UTC).toLocalDate();
    }
}
