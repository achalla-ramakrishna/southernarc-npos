package farerules.dedup;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Command line entry point.
 *
 * <pre>
 *   setup                                  create indexes and backfill ruleKey after mongoimport
 *   check-one   FILE [--exclude-id ID]     check one rule (a CRUD create or update)
 *   check-batch FILE [--strategy query|aggregate]
 *   import      FILE [--strategy query|aggregate]   check, then insert the accepted rows
 *   audit                                  list duplicates already in the collection
 *   bench                                  time both strategies (uses database farerules_bench)
 * </pre>
 * MONGODB_URI (default mongodb://localhost:27017/?directConnection=true) and
 * MONGODB_DB (default farerules) select the database.
 */
public final class Main {

    static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(SerializationFeature.INDENT_OUTPUT);

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            System.err.println("usage: setup | check-one FILE [--exclude-id ID] | check-batch FILE "
                    + "[--strategy query|aggregate] | import FILE [--strategy ...] | audit | bench");
            System.exit(2);
        }
        String uri = env("MONGODB_URI", "mongodb://localhost:27017/?directConnection=true");
        String dbName = env("MONGODB_DB", "farerules");
        try (MongoClient client = MongoClients.create(uri)) {
            if (args[0].equals("bench")) {
                Bench.run(client);
                return;
            }
            FareRuleRepository repo = new FareRuleRepository(client.getDatabase(dbName));
            switch (args[0]) {
                case "setup" -> {
                    // Backfill first: the unique index is on ruleKey, which imported data lacks.
                    long n = repo.backfillRuleKeys();
                    System.out.println("ruleKey set on " + n + " documents.");
                    try {
                        repo.ensureIndexes();
                        System.out.println("Indexes created.");
                    } catch (com.mongodb.MongoException e) {
                        System.err.println("Index build failed. ACTIVE rules with the same market and start "
                                + "date already exist; run 'audit', fix them, then run setup again.\n"
                                + e.getMessage());
                        System.exit(1);
                    }
                }
                case "check-one" -> {
                    FareRule rule = JSON.readValue(Path.of(args[1]).toFile(), FareRule.class);
                    Optional<Finding> f = new DuplicateChecker(repo).checkOne(rule, option(args, "--exclude-id"));
                    print(f.<Object>map(x -> x).orElse(Map.of("result", "OK", "ruleId", rule.ruleId())));
                }
                case "check-batch" -> print(check(repo, readBatch(args[1]), option(args, "--strategy")));
                case "import" -> {
                    List<FareRule> batch = readBatch(args[1]);
                    CheckReport report = check(repo, batch, option(args, "--strategy"));
                    CheckReport after = new FareRuleService(client, repo).importBatch(batch, report);
                    print(after);
                    System.out.println("Inserted " + (after.rows() - after.rejectedCount())
                            + " of " + after.rows() + " rows.");
                }
                case "audit" -> new DuplicateAudit(repo).run().forEach(d -> System.out.println(d.toJson()));
                default -> throw new IllegalArgumentException("unknown command " + args[0]);
            }
        }
    }

    static CheckReport check(FareRuleRepository repo, List<FareRule> batch, String strategy) {
        return "aggregate".equals(strategy)
                ? new AggregationChecker(repo).checkBatch(batch)
                : new DuplicateChecker(repo).checkBatch(batch);
    }

    static List<FareRule> readBatch(String file) throws IOException {
        return JSON.readValue(Path.of(file).toFile(), new TypeReference<List<FareRule>>() {});
    }

    private static void print(Object o) throws IOException {
        System.out.println(JSON.writeValueAsString(o));
    }

    private static String option(String[] args, String name) {
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals(name)) {
                return args[i + 1];
            }
        }
        return null;
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isBlank() ? fallback : v;
    }
}
