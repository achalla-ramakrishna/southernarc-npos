package farerules.dedup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.bson.Document;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Runs against a real MongoDB replica set (transactions need one). Skipped when none is
 * reachable at MONGODB_URI (default mongodb://localhost:27017/?directConnection=true).
 */
class MongoIntegrationTest {

    static MongoClient client;
    static MongoDatabase db;
    FareRuleRepository repo;

    @BeforeAll
    static void connect() {
        String uri = System.getenv().getOrDefault("MONGODB_URI",
                "mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=2000");
        try {
            client = MongoClients.create(uri);
            client.getDatabase("admin").runCommand(new Document("ping", 1));
        } catch (RuntimeException e) {
            Assumptions.abort("No MongoDB at " + uri);
        }
        db = client.getDatabase("farerules_test");
    }

    @AfterAll
    static void close() {
        if (client != null) {
            db.drop();
            client.close();
        }
    }

    @BeforeEach
    void reset() {
        db.drop();
        repo = new FareRuleRepository(db);
        repo.ensureIndexes();
    }

    static FareRule rule(String id, String from, String to, String rate) {
        return new FareRule(null, id, "VA", "SYD", "MEL", "Y", "AU", "WEB", "AUD",
                new BigDecimal(rate), LocalDate.parse(from), LocalDate.parse(to), "ACTIVE");
    }

    @Test
    void createRejectsOverlapAndAcceptsAdjacentPeriod() {
        FareRuleService service = new FareRuleService(client, repo);
        service.create(rule("R1", "2026-01-01", "2026-06-30", "1.05"));
        DuplicateRuleException e = assertThrows(DuplicateRuleException.class,
                () -> service.create(rule("R2", "2026-06-30", "2026-12-31", "1.10")));
        assertEquals(Finding.Type.OVERLAPPING_PERIOD, e.findings().get(0).type());
        service.create(rule("R3", "2026-07-01", "2026-12-31", "1.10"));
        assertEquals(2, repo.rules().countDocuments());
    }

    @Test
    void updateDoesNotClashWithItself() {
        FareRuleService service = new FareRuleService(client, repo);
        String id = service.create(rule("R1", "2026-01-01", "2026-06-30", "1.05"));
        service.update(id, rule("R1", "2026-01-01", "2026-07-31", "1.07"));
        service.create(rule("R2", "2026-08-01", "2026-12-31", "1.10"));
        assertThrows(DuplicateRuleException.class,
                () -> service.update(id, rule("R1", "2026-01-01", "2026-08-15", "1.07")));
    }

    @Test
    void concurrentCreatesForOneMarketLetExactlyOneThrough() throws Exception {
        FareRuleService service = new FareRuleService(client, repo);
        int writers = 8;
        ExecutorService pool = Executors.newFixedThreadPool(writers);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < writers; i++) {
            // Different start dates, so the unique index alone would not stop them.
            String from = LocalDate.parse("2026-01-01").plusDays(i).toString();
            FareRule r = rule("C" + i, from, "2026-12-31", "1.0" + i);
            results.add(pool.submit(() -> {
                go.await();
                try {
                    service.create(r);
                    return true;
                } catch (DuplicateRuleException e) {
                    return false;
                }
            }));
        }
        go.countDown();
        int created = 0;
        for (Future<Boolean> f : results) {
            created += f.get() ? 1 : 0;
        }
        pool.shutdown();
        assertEquals(1, created);
        assertEquals(1, repo.rules().countDocuments());
    }

    @Test
    void bothStrategiesAgreeOnTheSampleFile() throws Exception {
        List<FareRule> existing = List.of(
                rule("VA-MFR-0001", "2026-01-01", "2026-06-30", "1.0850"),
                rule("VA-MFR-0002", "2026-07-01", "2026-12-31", "1.0700"));
        existing.forEach(r -> repo.rules().insertOne(FareRuleRepository.toDocument(r)));
        List<FareRule> batch = Main.readBatch(Path.of("data/fare-rules-incoming.json").toString());

        CheckReport query = new DuplicateChecker(repo).checkBatch(batch);
        CheckReport aggregate = new AggregationChecker(repo).checkBatch(batch);

        assertEquals(summary(query), summary(aggregate));
        assertTrue(query.acceptedRows().contains(3), "NEW-004 starts the day after the last rule ends");
        assertTrue(!query.acceptedRows().contains(0), "NEW-001 is an exact copy");
        assertEquals(0, db.getCollection(FareRuleRepository.STAGING).countDocuments(),
                "staging rows are removed after the check");
    }

    @Test
    void importInsertsOnlyAcceptedRowsAndAuditFindsNothingAfterwards() throws Exception {
        repo.rules().insertOne(FareRuleRepository.toDocument(rule("VA-MFR-0001", "2026-01-01", "2026-06-30", "1.0850")));
        List<FareRule> batch = Main.readBatch(Path.of("data/fare-rules-incoming.json").toString());
        CheckReport report = new DuplicateChecker(repo).checkBatch(batch);
        new FareRuleService(client, repo).importBatch(batch, report);
        assertEquals(1 + report.acceptedRows().size(), repo.rules().countDocuments());
        assertTrue(new DuplicateAudit(repo).run().isEmpty());
    }

    @Test
    void candidateLookupUsesTheIndex() {
        repo.rules().insertOne(FareRuleRepository.toDocument(rule("R1", "2026-01-01", "2026-06-30", "1.05")));
        Document plan = repo.rules().find(new Document("ruleKey", "VA|SYD|MEL|Y|AU|WEB")
                        .append("status", "ACTIVE")
                        .append("effectiveFrom", new Document("$lte", FareRuleRepository.toDate(LocalDate.parse("2026-03-01"))))
                        .append("effectiveTo", new Document("$gte", FareRuleRepository.toDate(LocalDate.parse("2026-02-01")))))
                .explain();
        assertTrue(plan.toJson().contains("IXSCAN"), plan.toJson());
        assertTrue(!plan.toJson().contains("COLLSCAN"), plan.toJson());
    }

    private static List<String> summary(CheckReport r) {
        return r.findings().stream()
                .sorted(Comparator.comparingInt(Finding::rowIndex).thenComparing(f -> f.type().name()))
                .map(f -> f.rowIndex() + ":" + f.type() + ":" + f.conflicts().stream()
                        .map(Finding.Conflict::ruleId).sorted().toList())
                .toList();
    }
}
