package farerules.dedup;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Rough timings for both strategies against a generated collection. Not a rigorous
 * benchmark (single run after one warm-up, local server), but enough to see the shape.
 * Runs only with the "bench" profile, against database farerules_bench.
 */
@Component
@Profile("bench")
class Bench implements ApplicationRunner {

    private static final String[] PORTS = {
        "SYD", "MEL", "BNE", "PER", "ADL", "CBR", "OOL", "HBA", "CNS", "DRW", "TSV", "LST",
        "AKL", "CHC", "WLG", "ZQN", "NAN", "DPS", "HNL", "LAX", "SIN", "HKG", "NRT", "DOH"};
    private static final String[] CABINS = {"Y", "W", "J"};
    private static final String[] CHANNELS = {"WEB", "GDS", "APP", "CC"};
    private static final String[] POS = {"AU", "NZ", "US", "GB", "SG"};

    private final FareRuleRepository repo;
    private final DuplicateChecker query;
    private final AggregationChecker aggregate;
    private final DuplicateAudit audit;

    Bench(FareRuleRepository repo, DuplicateChecker query, AggregationChecker aggregate, DuplicateAudit audit) {
        this.repo = repo;
        this.query = query;
        this.aggregate = aggregate;
        this.audit = audit;
    }

    @Override
    public void run(ApplicationArguments args) {
        var db = repo.template().getDb();
        if (!db.getName().equals("farerules_bench")) {
            throw new IllegalStateException("bench drops its database; refusing to run on " + db.getName());
        }
        db.drop();
        repo.ensureIndexes();

        int markets = 50_000; // 24*23 routes x 3 cabins x 4 channels x 5 POS = 33,120 max
        List<FareRule> existing = generate(markets, 4, 0);
        for (int i = 0; i < existing.size(); i += 10_000) {
            repo.insertAll(existing.subList(i, Math.min(i + 10_000, existing.size())));
        }
        System.out.printf("Existing ACTIVE rules: %,d%n%n", db.getCollection(FareRuleRepository.RULES).countDocuments());

        // Single-row checks
        Random rnd = new Random(7);
        query.checkOne(existing.get(0), null);
        long t0 = System.nanoTime();
        int n = 2_000;
        for (int i = 0; i < n; i++) {
            query.checkOne(existing.get(rnd.nextInt(existing.size())), null);
        }
        System.out.printf("checkOne: %.3f ms per rule (avg of %,d)%n%n", (System.nanoTime() - t0) / 1e6 / n, n);

        System.out.printf("%10s  %12s  %12s  %10s%n", "batch", "query (ms)", "aggregate (ms)", "rejected");
        for (int size : new int[] {100, 1_000, 10_000, 50_000, 100_000}) {
            List<FareRule> batch = incoming(existing, size, rnd);
            query.checkBatch(batch);      // warm-up
            aggregate.checkBatch(batch);
            CheckReport q = query.checkBatch(batch);
            CheckReport a = aggregate.checkBatch(batch);
            System.out.printf("%,10d  %12d  %14d  %,10d%s%n", size, q.elapsedMillis(), a.elapsedMillis(),
                    q.rejectedCount(), q.rejectedCount() == a.rejectedCount() ? "" : "  (strategies disagree: "
                            + a.rejectedCount() + ")");
        }
        long a0 = System.nanoTime();
        int found = audit.run().size();
        System.out.printf("%naudit of whole collection: %d ms, %d duplicates%n", (System.nanoTime() - a0) / 1_000_000, found);
        db.drop();
    }

    /** Roughly 20% duplicates of existing rules, 5% in-batch overlaps, the rest new periods. */
    private static List<FareRule> incoming(List<FareRule> existing, int size, Random rnd) {
        List<FareRule> out = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            FareRule base = existing.get(rnd.nextInt(existing.size()));
            int roll = rnd.nextInt(100);
            LocalDate from;
            if (roll < 20) {
                from = base.effectiveFrom().plusDays(rnd.nextInt(30));
            } else if (roll < 25 && !out.isEmpty()) {
                FareRule prev = out.get(rnd.nextInt(out.size()));
                out.add(copy(prev, "IN-" + i, prev.effectiveFrom().plusDays(1)));
                continue;
            } else {
                from = LocalDate.of(2030 + rnd.nextInt(20), 1, 1).plusDays(rnd.nextInt(300));
            }
            out.add(copy(base, "IN-" + i, from));
        }
        return out;
    }

    private static FareRule copy(FareRule r, String ruleId, LocalDate from) {
        return new FareRule(null, ruleId, r.carrier(), r.origin(), r.destination(), r.cabin(),
                r.pointOfSale(), r.channel(), r.currency(), r.conversionRate(), from, from.plusDays(20),
                FareRule.ACTIVE);
    }

    /** periodsPerMarket consecutive quarters for each market. */
    private static List<FareRule> generate(int markets, int periodsPerMarket, int seed) {
        List<FareRule> out = new ArrayList<>();
        Random rnd = new Random(seed);
        int id = 0;
        outer:
        for (String o : PORTS) {
            for (String d : PORTS) {
                if (o.equals(d)) continue;
                for (String cabin : CABINS) {
                    for (String ch : CHANNELS) {
                        for (String pos : POS) {
                            if (out.size() / periodsPerMarket >= markets) break outer;
                            LocalDate from = LocalDate.of(2026, 1, 1);
                            for (int p = 0; p < periodsPerMarket; p++) {
                                LocalDate to = from.plusMonths(3).minusDays(1);
                                out.add(new FareRule(null, "B-" + (++id), "VA", o, d, cabin, pos, ch, "AUD",
                                        BigDecimal.valueOf(800 + rnd.nextInt(600), 3), from, to, FareRule.ACTIVE));
                                from = to.plusDays(1);
                            }
                        }
                    }
                }
            }
        }
        return out;
    }
}
