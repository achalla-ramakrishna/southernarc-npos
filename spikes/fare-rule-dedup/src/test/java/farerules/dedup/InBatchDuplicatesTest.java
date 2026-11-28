package farerules.dedup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class InBatchDuplicatesTest {

    static FareRule rule(String id, String origin, String from, String to) {
        return new FareRule(null, id, "VA", origin, "MEL", "Y", "AU", "WEB", "AUD",
                new BigDecimal("1.05"), LocalDate.parse(from), LocalDate.parse(to), null);
    }

    static List<Finding> run(FareRule... rules) {
        List<Finding> invalid = new ArrayList<>();
        return InBatchDuplicates.find(DuplicateChecker.validRows(List.of(rules), invalid));
    }

    @Test
    void touchingPeriodsAreNotDuplicates() {
        assertTrue(run(rule("A", "SYD", "2026-01-01", "2026-06-30"),
                rule("B", "SYD", "2026-07-01", "2026-12-31")).isEmpty());
    }

    @Test
    void sharedLastDayIsADuplicate() {
        List<Finding> f = run(rule("A", "SYD", "2026-01-01", "2026-06-30"),
                rule("B", "SYD", "2026-06-30", "2026-12-31"));
        assertEquals(1, f.size());
        assertEquals("B", f.get(0).ruleId());
    }

    @Test
    void laterRowInFileIsReportedEvenIfItStartsEarlier() {
        List<Finding> f = run(rule("A", "SYD", "2026-03-01", "2026-06-30"),
                rule("B", "SYD", "2026-01-01", "2026-12-31"));
        assertEquals(1, f.size());
        assertEquals("B", f.get(0).ruleId());
        assertEquals("A", f.get(0).conflicts().get(0).ruleId());
    }

    @Test
    void overlapWithAnEarlierLongRuleIsFoundPastAShortOne() {
        // C does not overlap B, but does overlap A, which ends later than B.
        List<Finding> f = run(rule("A", "SYD", "2026-01-01", "2026-12-31"),
                rule("B", "SYD", "2026-02-01", "2026-02-28"),
                rule("C", "SYD", "2026-05-01", "2026-05-31"));
        assertEquals(List.of("B", "C"), f.stream().map(Finding::ruleId).sorted().toList());
    }

    @Test
    void differentMarketsNeverClash() {
        assertTrue(run(rule("A", "SYD", "2026-01-01", "2026-12-31"),
                rule("B", "BNE", "2026-01-01", "2026-12-31")).isEmpty());
    }

    @Test
    void keyIgnoresCaseAndSurroundingSpaces() {
        FareRule a = rule("A", "SYD", "2026-01-01", "2026-12-31");
        FareRule b = new FareRule(null, "B", " va", "syd ", "mel", "y", "au", " web ", "AUD",
                new BigDecimal("1.05"), a.effectiveFrom(), a.effectiveTo(), null);
        assertEquals(RuleKey.of(a), RuleKey.of(b));
        assertEquals(1, run(a, b).size());
    }

    @Test
    void blankOptionalFieldBecomesWildcard() {
        FareRule r = new FareRule(null, "A", "VA", "SYD", "MEL", "Y", null, " ", "AUD",
                BigDecimal.ONE, LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-02"), null);
        assertEquals("VA|SYD|MEL|Y|*|*", RuleKey.of(r));
    }
}
