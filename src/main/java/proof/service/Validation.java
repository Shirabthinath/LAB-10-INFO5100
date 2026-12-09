package proof.service;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Input checks shared by the services. Every method throws a BusinessRuleException with a message
 * the person can act on, so a screen only has to show the message. No database is involved,
 * so all of this is covered by plain unit tests.
 */
public final class Validation {

    public static final BigDecimal MAX_MONEY = new BigDecimal("1000000");

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_]{4,30}$");
    private static final Pattern LINK = Pattern.compile("^https?://[^\\s/$.?#][^\\s]*$", Pattern.CASE_INSENSITIVE);

    private Validation() {
        // utility class, no instances
    }

    /** Trims the text; null becomes the empty string. */
    public static String clean(String text) {
        return text == null ? "" : text.trim();
    }

    /** Checks the trimmed length and returns the trimmed text. */
    public static String text(String value, String label, int min, int max) {
        String v = clean(value);
        if (v.isEmpty() && min > 0) {
            throw new BusinessRuleException(label + " is required.");
        }
        if (v.length() < min || v.length() > max) {
            throw new BusinessRuleException(label + " must be between " + min + " and " + max + " characters.");
        }
        return v;
    }

    public static String fullName(String value) {
        return text(value, "Full name", 2, 100);
    }

    public static String email(String value) {
        String v = text(value, "Email", 1, 120);
        if (!EMAIL.matcher(v).matches()) {
            throw new BusinessRuleException("Please enter a valid email address, for example name@example.com.");
        }
        return v;
    }

    public static String username(String value) {
        String v = clean(value);
        if (v.isEmpty()) {
            throw new BusinessRuleException("Username is required.");
        }
        if (!USERNAME.matcher(v).matches()) {
            throw new BusinessRuleException("Username must be 4 to 30 characters: letters, numbers and underscores only.");
        }
        return v;
    }

    /**
     * @param confirm the "confirm password" field, or null when there is no such field (admin dialog)
     */
    public static void password(String password, String confirm) {
        if (password == null || password.length() < 8) {
            throw new BusinessRuleException("Password must be at least 8 characters.");
        }
        if (password.length() > 100) {
            throw new BusinessRuleException("Password must be 100 characters or fewer.");
        }
        boolean letter = false;
        boolean digit = false;
        for (char c : password.toCharArray()) {
            letter |= Character.isLetter(c);
            digit |= Character.isDigit(c);
        }
        if (!letter || !digit) {
            throw new BusinessRuleException("Password must include at least one letter and one number.");
        }
        if (confirm != null && !password.equals(confirm)) {
            throw new BusinessRuleException("The two passwords do not match.");
        }
    }

    /** Reads an amount of money such as "1200", "1,200.50" or "$600". Must be above 0, with at most 2 decimals. */
    public static BigDecimal money(String text, String label) {
        String v = clean(text).replace("$", "").replace(",", "");
        if (v.isEmpty()) {
            throw new BusinessRuleException(label + " is required.");
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(v);
        } catch (NumberFormatException e) {
            throw new BusinessRuleException(label + " must be a number, for example 1200.00.");
        }
        if (amount.signum() <= 0) {
            throw new BusinessRuleException(label + " must be more than 0.");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new BusinessRuleException(label + " can have at most 2 decimal places.");
        }
        if (amount.compareTo(MAX_MONEY) > 0) {
            throw new BusinessRuleException(label + " cannot be more than 1,000,000.");
        }
        return amount.setScale(2);
    }

    /** A pitch must link to a deck or prototype on the web. */
    public static String link(String value) {
        String v = clean(value);
        if (v.isEmpty()) {
            throw new BusinessRuleException("Please add a link to your deck or prototype.");
        }
        if (v.length() > 255 || !LINK.matcher(v).matches()) {
            throw new BusinessRuleException("The link must start with http:// or https:// and be 255 characters or fewer.");
        }
        return v;
    }

    public static int rating(int value) {
        if (value < 1 || value > 5) {
            throw new BusinessRuleException("The rating must be from 1 to 5.");
        }
        return value;
    }
}
