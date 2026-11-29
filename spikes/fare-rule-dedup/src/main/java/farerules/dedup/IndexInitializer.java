package farerules.dedup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * On startup: backfill {@code ruleKey} (data loaded with mongoimport has none), then create
 * the indexes. The order matters: the unique index is on ruleKey. If stored data already has
 * two ACTIVE rules with the same market and start date the unique index cannot be built;
 * startup then fails with a message pointing at the audit endpoint.
 */
@Component
@ConditionalOnProperty(name = "farerules.setup-on-startup", havingValue = "true", matchIfMissing = true)
class IndexInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(IndexInitializer.class);

    private final FareRuleRepository repo;

    IndexInitializer(FareRuleRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run(ApplicationArguments args) {
        long n = repo.backfillRuleKeys();
        log.info("ruleKey set on {} documents", n);
        try {
            repo.ensureIndexes();
        } catch (RuntimeException e) {
            throw new IllegalStateException("Index build failed. ACTIVE rules with the same market and "
                    + "start date already exist. Start with farerules.setup-on-startup=false, call "
                    + "GET /api/fare-rules/audit, fix those rules and restart.", e);
        }
        log.info("Indexes ready");
    }
}
