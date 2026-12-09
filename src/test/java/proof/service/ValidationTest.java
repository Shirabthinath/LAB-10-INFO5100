package proof.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.math.BigDecimal;
import org.junit.Test;

/** Plain unit tests: no database is needed for any of these rules. */
public class ValidationTest {

    private static void assertRejected(Runnable action, String messagePart) {
        try {
            action.run();
            fail("Expected a BusinessRuleException containing: " + messagePart);
        } catch (BusinessRuleException e) {
            if (!e.getMessage().contains(messagePart)) {
                fail("Message was '" + e.getMessage() + "' but should contain '" + messagePart + "'");
            }
        }
    }

    @Test
    public void moneyAcceptsCommonWaysToWriteAnAmount() {
        assertEquals(new BigDecimal("1200.00"), Validation.money("1200", "Budget"));
        assertEquals(new BigDecimal("1200.50"), Validation.money("$1,200.5", "Budget"));
        assertEquals(new BigDecimal("0.01"), Validation.money(" 0.01 ", "Budget"));
        assertEquals(new BigDecimal("1000000.00"), Validation.money("1000000", "Budget"));
    }

    @Test
    public void moneyRejectsBadAmounts() {
        assertRejected(() -> Validation.money("", "Budget"), "Budget is required");
        assertRejected(() -> Validation.money(null, "Budget"), "Budget is required");
        assertRejected(() -> Validation.money("abc", "Budget"), "must be a number");
        assertRejected(() -> Validation.money("0", "Budget"), "more than 0");
        assertRejected(() -> Validation.money("-5", "Budget"), "more than 0");
        assertRejected(() -> Validation.money("10.005", "Budget"), "2 decimal places");
        assertRejected(() -> Validation.money("1000000.01", "Budget"), "1,000,000");
    }

    @Test
    public void passwordNeedsLengthLetterAndNumber() {
        Validation.password("Proof@123", "Proof@123");
        Validation.password("abcdefg1", null);
        assertRejected(() -> Validation.password("short1", null), "at least 8");
        assertRejected(() -> Validation.password("onlyletters", null), "letter and one number");
        assertRejected(() -> Validation.password("12345678", null), "letter and one number");
        assertRejected(() -> Validation.password("Proof@123", "Proof@124"), "do not match");
        assertRejected(() -> Validation.password(null, null), "at least 8");
    }

    @Test
    public void usernameRules() {
        assertEquals("student_ava", Validation.username("  student_ava "));
        assertRejected(() -> Validation.username(""), "required");
        assertRejected(() -> Validation.username("abc"), "4 to 30");
        assertRejected(() -> Validation.username("has space"), "4 to 30");
        assertRejected(() -> Validation.username("semi;colon"), "4 to 30");
        assertRejected(() -> Validation.username("' OR '1'='1"), "4 to 30");
    }

    @Test
    public void emailRules() {
        assertEquals("ava.chen@campus.edu", Validation.email(" ava.chen@campus.edu "));
        assertRejected(() -> Validation.email("no-at-sign.edu"), "valid email");
        assertRejected(() -> Validation.email("a@b"), "valid email");
        assertRejected(() -> Validation.email("two words@campus.edu"), "valid email");
        assertRejected(() -> Validation.email(""), "required");
    }

    @Test
    public void linkMustBeAWebAddress() {
        assertEquals("https://example.com/demo", Validation.link(" https://example.com/demo "));
        assertEquals("http://example.com", Validation.link("http://example.com"));
        assertRejected(() -> Validation.link(""), "add a link");
        assertRejected(() -> Validation.link("example.com/demo"), "http://");
        assertRejected(() -> Validation.link("javascript:alert(1)"), "http://");
        assertRejected(() -> Validation.link("https://has space.com"), "http://");
    }

    @Test
    public void textLengthIsChecked() {
        assertEquals("Hello", Validation.text("  Hello  ", "Title", 3, 10));
        assertRejected(() -> Validation.text("ab", "Title", 3, 10), "between 3 and 10");
        assertRejected(() -> Validation.text("12345678901", "Title", 3, 10), "between 3 and 10");
        assertRejected(() -> Validation.text("   ", "Title", 3, 10), "Title is required");
        assertEquals("", Validation.text(null, "Comment", 0, 255));
    }

    @Test
    public void ratingIsOneToFive() {
        for (int r = 1; r <= 5; r++) {
            assertEquals(r, Validation.rating(r));
        }
        assertRejected(() -> Validation.rating(0), "1 to 5");
        assertRejected(() -> Validation.rating(6), "1 to 5");
    }
}
