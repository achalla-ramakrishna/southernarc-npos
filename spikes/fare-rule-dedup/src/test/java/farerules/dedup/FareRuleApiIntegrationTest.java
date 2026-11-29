package farerules.dedup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.bson.BsonArray;
import org.bson.BsonValue;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Starts the whole application against MongoDB 8.0 in Docker (a single-node replica set, so
 * transactions work). Surefire runs this with the JVM time zone set to Australia/Sydney to
 * prove dates are still stored as UTC midnight.
 */
@SpringBootTest(properties = "farerules.setup-on-startup=false")
@AutoConfigureMockMvc
@Testcontainers
class FareRuleApiIntegrationTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0").withReplicaSet(); // transactions need one

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired MongoTemplate template;
    @Autowired FareRuleRepository repo;
    @Autowired FareRuleService service;
    @Autowired DuplicateChecker queryChecker;
    @Autowired AggregationChecker aggregationChecker;
    @Autowired DuplicateAudit audit;

    @BeforeEach
    void reset() {
        template.getDb().drop();
        repo.ensureIndexes();
    }

    static FareRule rule(String id, String from, String to, String rate) {
        return new FareRule(null, id, "VA", "SYD", "MEL", "Y", "AU", "WEB", "AUD",
                new BigDecimal(rate), LocalDate.parse(from), LocalDate.parse(to), null);
    }

    String body(Object o) {
        return json.writeValueAsString(o);
    }

    /**
     * Loads data/fare-rules-seed.json the way mongoimport would, then runs the startup setup.
     * The collection is dropped first: with the unique index in place, documents without a
     * ruleKey all share the key null and the third one is rejected.
     */
    void loadSeed() throws Exception {
        template.dropCollection(FareRuleRepository.RULES);
        BsonArray seed = BsonArray.parse(Files.readString(Path.of("data/fare-rules-seed.json")));
        List<Document> docs = new ArrayList<>();
        for (BsonValue v : seed) {
            docs.add(Document.parse(v.asDocument().toJson()));
        }
        template.getCollection(FareRuleRepository.RULES).insertMany(docs);
        repo.backfillRuleKeys();
        repo.ensureIndexes();
    }

    // --- CRUD over HTTP --------------------------------------------------------------------

    @Test
    void createRejectsOverlapAcceptsAdjacentAndRejectsInvalid() throws Exception {
        mvc.perform(post("/api/fare-rules").contentType(MediaType.APPLICATION_JSON)
                        .content(body(rule("R1", "2026-01-01", "2026-06-30", "1.05"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists());

        mvc.perform(post("/api/fare-rules").contentType(MediaType.APPLICATION_JSON)
                        .content(body(rule("R2", "2026-06-30", "2026-12-31", "1.10"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.findings[0].type").value("OVERLAPPING_PERIOD"))
                .andExpect(jsonPath("$.findings[0].rateDiffers").value(true))
                .andExpect(jsonPath("$.findings[0].conflicts[0].ruleId").value("R1"));

        mvc.perform(post("/api/fare-rules").contentType(MediaType.APPLICATION_JSON)
                        .content(body(rule("R3", "2026-07-01", "2026-12-31", "1.10"))))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/fare-rules").contentType(MediaType.APPLICATION_JSON)
                        .content(body(rule("R4", "2027-12-31", "2027-01-01", "1.10"))))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.findings[0].type").value("INVALID"));
    }

    @Test
    void updateIgnoresItselfAndSoftDeleteFreesTheMarket() throws Exception {
        String id = service.create(rule("R1", "2026-01-01", "2026-06-30", "1.05"));
        service.create(rule("R2", "2026-08-01", "2026-12-31", "1.10"));

        mvc.perform(put("/api/fare-rules/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(body(rule("R1", "2026-01-01", "2026-07-31", "1.07"))))
                .andExpect(status().isNoContent());
        mvc.perform(put("/api/fare-rules/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(body(rule("R1", "2026-01-01", "2026-08-15", "1.07"))))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/fare-rules/" + id))
                .andExpect(jsonPath("$.effectiveTo").value("2026-07-31"))
                .andExpect(jsonPath("$.conversionRate").value(1.07));

        mvc.perform(delete("/api/fare-rules/" + id)).andExpect(status().isNoContent());
        mvc.perform(post("/api/fare-rules").contentType(MediaType.APPLICATION_JSON)
                        .content(body(rule("R5", "2026-03-01", "2026-03-31", "1.20"))))
                .andExpect(status().isCreated());
    }

    @Test
    void datesAreStoredAsUtcMidnightWhateverTheJvmTimeZone() {
        assertEquals("Australia/Sydney", TimeZone.getDefault().getID(), "surefire sets this");
        service.create(rule("R1", "2026-01-01", "2026-06-30", "1.05"));
        Document raw = template.getCollection(FareRuleRepository.RULES).find().first();
        assertEquals(Date.from(java.time.Instant.parse("2026-01-01T00:00:00Z")), raw.getDate("effectiveFrom"));
        assertEquals(org.bson.types.Decimal128.class, raw.get("conversionRate").getClass());
        assertEquals("VA|SYD|MEL|Y|AU|WEB", raw.getString("ruleKey"));
    }

    @Test
    void concurrentCreatesForOneMarketLetExactlyOneThrough() throws Exception {
        int writers = 8;
        ExecutorService pool = Executors.newFixedThreadPool(writers);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < writers; i++) {
            // Different start dates, so the unique index alone would not stop them.
            FareRule r = rule("C" + i, LocalDate.parse("2026-01-01").plusDays(i).toString(), "2026-12-31", "1.0" + i);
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
        assertEquals(1, template.getCollection(FareRuleRepository.RULES).countDocuments());
    }

    // --- Uploads against the sample data ----------------------------------------------------

    @Test
    void sampleFileGivesTheExpectedResultWithBothStrategiesAndBothFormats() throws Exception {
        loadSeed();
        List<Integer> expectedAccepted = List.of(3, 4, 5, 7, 10);
        byte[] jsonFile = Files.readAllBytes(Path.of("data/fare-rules-incoming.json"));
        byte[] csvFile = Files.readAllBytes(Path.of("data/fare-rules-incoming.csv"));

        List<List<String>> summaries = new ArrayList<>();
        for (String strategy : List.of("QUERY", "AGGREGATE")) {
            String fromJson = mvc.perform(post("/api/fare-rules/batch/check").param("strategy", strategy)
                            .contentType(MediaType.APPLICATION_JSON).content(jsonFile))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            String fromCsv = mvc.perform(multipart("/api/fare-rules/batch/check").param("strategy", strategy)
                            .file(new MockMultipartFile("file", "rules.csv", "text/csv", csvFile)))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            for (String response : List.of(fromJson, fromCsv)) {
                JsonNode report = json.readTree(response);
                assertEquals(expectedAccepted, accepted(report), strategy + " " + response);
                summaries.add(summary(report));
            }
        }
        assertTrue(summaries.stream().distinct().count() == 1, "all four reports should match: " + summaries);
        assertEquals(0, template.getCollection(FareRuleRepository.STAGING).countDocuments(),
                "staging rows are removed after the aggregation check");
    }

    @Test
    void importInsertsOnlyAcceptedRowsAndAuditStillShowsOnlyTheOldDuplicate() throws Exception {
        loadSeed();
        long before = template.getCollection(FareRuleRepository.RULES).countDocuments();
        mvc.perform(multipart("/api/fare-rules/batch/import").file(new MockMultipartFile("file",
                        "rules.json", "application/json", Files.readAllBytes(Path.of("data/fare-rules-incoming.json")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inserted").value(5));
        assertEquals(before + 5, template.getCollection(FareRuleRepository.RULES).countDocuments());

        mvc.perform(get("/api/fare-rules/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].ruleId").value("VA-MFR-0243"))
                .andExpect(jsonPath("$[0].overlaps.ruleId").value("VA-MFR-0242"));
    }

    @Test
    void singleRowDryRun() throws Exception {
        loadSeed();
        mvc.perform(post("/api/fare-rules/check").contentType(MediaType.APPLICATION_JSON)
                        .content(Files.readAllBytes(Path.of("data/fare-rule-single.json"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate").value(true))
                .andExpect(jsonPath("$.finding.type").value("OVERLAPPING_PERIOD"))
                .andExpect(jsonPath("$.finding.conflicts.length()").value(2));
    }

    @Test
    void badCsvIsA400() throws Exception {
        mvc.perform(multipart("/api/fare-rules/batch/check").file(new MockMultipartFile("file", "x.csv",
                        "text/csv", "ruleId,effectiveFrom\nA,not-a-date\n".getBytes())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void candidateLookupUsesTheIndex() {
        service.create(rule("R1", "2026-01-01", "2026-06-30", "1.05"));
        Document plan = template.getCollection(FareRuleRepository.RULES).find(new Document("ruleKey", "VA|SYD|MEL|Y|AU|WEB")
                        .append("status", "ACTIVE")
                        .append("effectiveFrom", new Document("$lte", FareRuleRepository.toDate(LocalDate.parse("2026-03-01"))))
                        .append("effectiveTo", new Document("$gte", FareRuleRepository.toDate(LocalDate.parse("2026-02-01")))))
                .explain();
        assertTrue(plan.toJson().contains("IXSCAN"), plan.toJson());
        assertFalse(plan.toJson().contains("COLLSCAN"), plan.toJson());
    }

    private static List<Integer> accepted(JsonNode report) {
        List<Integer> rejected = new ArrayList<>();
        report.get("findings").forEach(f -> rejected.add(f.get("rowIndex").asInt()));
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < report.get("rows").asInt(); i++) {
            if (!rejected.contains(i)) out.add(i);
        }
        return out;
    }

    private static List<String> summary(JsonNode report) {
        List<String> out = new ArrayList<>();
        report.get("findings").forEach(f -> {
            List<String> ids = new ArrayList<>();
            f.get("conflicts").forEach(c -> ids.add(c.get("ruleId").asString()));
            ids.sort(Comparator.naturalOrder());
            out.add(f.get("rowIndex").asInt() + ":" + f.get("type").asString() + ":" + ids);
        });
        out.sort(Comparator.naturalOrder());
        return out;
    }
}
