package farerules.dedup;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

/**
 * MongoDB access for fare rules. Every method joins the current Spring transaction if there
 * is one, because MongoTemplate picks up the session bound by MongoTransactionManager.
 */
@Repository
public class FareRuleRepository {

    public static final String RULES = "fare_rules";
    public static final String KEY_LOCKS = "fare_rule_key_locks";
    public static final String STAGING = "fare_rules_staging";

    /** Keys per $in query. Keeps each query small; the index does the work per key. */
    static final int KEY_CHUNK = 1_000;

    private final MongoTemplate mongo;

    public FareRuleRepository(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public MongoTemplate template() {
        return mongo;
    }

    /**
     * Indexes the duplicate check relies on.
     * <ul>
     *   <li>{@code ruleKey, status, effectiveFrom, effectiveTo}: serves every candidate lookup.</li>
     *   <li>Unique on {@code ruleKey, effectiveFrom} for ACTIVE rules: a last line of defence
     *       the database enforces itself, even against writers that skip the check.</li>
     * </ul>
     */
    public void ensureIndexes() {
        IndexOperations rules = mongo.indexOps(RULES);
        rules.createIndex(new Index().named("ruleKey_status_period")
                .on("ruleKey", Sort.Direction.ASC).on("status", Sort.Direction.ASC)
                .on("effectiveFrom", Sort.Direction.ASC).on("effectiveTo", Sort.Direction.ASC));
        rules.createIndex(new Index().named("uniq_active_ruleKey_start").unique()
                .on("ruleKey", Sort.Direction.ASC).on("effectiveFrom", Sort.Direction.ASC)
                .partial(PartialIndexFilter.of(where("status").is(FareRule.ACTIVE))));
        rules.createIndex(new Index().named("uniq_ruleId").unique().on("ruleId", Sort.Direction.ASC));
        IndexOperations staging = mongo.indexOps(STAGING);
        staging.createIndex(new Index().named("batch_key_start").on("batchId", Sort.Direction.ASC)
                .on("ruleKey", Sort.Direction.ASC).on("effectiveFrom", Sort.Direction.ASC));
        staging.createIndex(new Index().named("ttl_1d").on("createdAt", Sort.Direction.ASC)
                .expire(java.time.Duration.ofDays(1)));
    }

    /** Computes ruleKey on the server for documents imported without one (e.g. by mongoimport). */
    public long backfillRuleKeys() {
        return mongo.execute(RULES, collection -> collection.updateMany(new Document(),
                List.of(new Document("$set", new Document("ruleKey", RuleKey.mongoExpression()))))
                .getModifiedCount());
    }

    /** Single-row check: ACTIVE rules for this market whose period overlaps [from, to]. */
    public List<FareRule> findOverlapping(String ruleKey, LocalDate from, LocalDate to, String excludeId) {
        Criteria c = activeFor(ruleKey).and("effectiveFrom").lte(to).and("effectiveTo").gte(from);
        if (excludeId != null) {
            c = c.and("_id").ne(new org.bson.types.ObjectId(excludeId));
        }
        return candidates(new Query(c));
    }

    /**
     * Batch check: every ACTIVE rule for the given markets whose period touches [minFrom, maxTo],
     * grouped by key. One query per {@value #KEY_CHUNK} distinct keys.
     */
    public Map<String, List<FareRule>> findActiveByKeys(Collection<String> keys, LocalDate minFrom, LocalDate maxTo) {
        Map<String, List<FareRule>> byKey = new HashMap<>();
        List<String> all = new ArrayList<>(keys);
        for (int start = 0; start < all.size(); start += KEY_CHUNK) {
            List<String> chunk = all.subList(start, Math.min(start + KEY_CHUNK, all.size()));
            Query q = new Query(where("ruleKey").in(chunk).and("status").is(FareRule.ACTIVE)
                    .and("effectiveFrom").lte(maxTo).and("effectiveTo").gte(minFrom));
            for (FareRuleDocument d : candidateDocuments(q)) {
                byKey.computeIfAbsent(d.ruleKey(), k -> new ArrayList<>()).add(d.toRule());
            }
        }
        return byKey;
    }

    public Optional<FareRule> findById(String id) {
        return Optional.ofNullable(mongo.findById(id, FareRuleDocument.class)).map(FareRuleDocument::toRule);
    }

    public String insert(FareRule rule) {
        return mongo.insert(FareRuleDocument.from(rule, null)).id();
    }

    public void insertAll(List<FareRule> rules) {
        if (!rules.isEmpty()) {
            mongo.insertAll(rules.stream().map(r -> FareRuleDocument.from(r, null)).toList());
        }
    }

    /** Replaces the stored rule. Returns false if there is no rule with this id. */
    public boolean replace(String id, FareRule rule) {
        if (!mongo.exists(Query.query(where("_id").is(id)), FareRuleDocument.class)) {
            return false;
        }
        mongo.save(FareRuleDocument.from(rule, id));
        return true;
    }

    public boolean deactivate(String id) {
        return mongo.updateFirst(Query.query(where("_id").is(id)),
                Update.update("status", "INACTIVE"), FareRuleDocument.class).getMatchedCount() == 1;
    }

    /**
     * Writes to one small document per market inside the current transaction. Two transactions
     * that touch the same market then conflict, so one of them is retried and sees the other's
     * insert. Without this, two concurrent creates could both pass the overlap check.
     */
    public void lockKeys(Collection<String> keys) {
        for (String key : keys.stream().sorted().toList()) { // fixed order avoids lock cycles
            mongo.upsert(Query.query(where("_id").is(key)), new Update().inc("version", 1L), KEY_LOCKS);
        }
    }

    private static Criteria activeFor(String ruleKey) {
        return where("ruleKey").is(ruleKey).and("status").is(FareRule.ACTIVE);
    }

    private List<FareRule> candidates(Query q) {
        return candidateDocuments(q).stream().map(FareRuleDocument::toRule).toList();
    }

    private List<FareRuleDocument> candidateDocuments(Query q) {
        q.fields().include("ruleId", "ruleKey", "conversionRate", "effectiveFrom", "effectiveTo", "status");
        return mongo.find(q, FareRuleDocument.class);
    }

    static Date toDate(LocalDate d) {
        return Date.from(d.atStartOfDay(ZoneOffset.UTC).toInstant());
    }

    static LocalDate toLocalDate(Date d) {
        return d == null ? null : d.toInstant().atZone(ZoneOffset.UTC).toLocalDate();
    }
}
