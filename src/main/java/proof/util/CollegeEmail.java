package proof.util;

import java.util.regex.Pattern;

/**
 * Decides whether an email address looks like a college address, so a student can be verified
 * automatically at registration. Pure logic with no database, so it is easy to unit test.
 *
 * Accepted: the domain ends in ".edu" (northeastern.edu, student.northeastern.edu), or in
 * ".edu.xx" / ".ac.xx" with a two-letter country code (uni.edu.au, uni.ac.uk).
 * This proves the person controls a college mailbox, not that they are still enrolled;
 * Trust and Safety can take the verification away when someone reports an account.
 */
public final class CollegeEmail {

    private static final Pattern SHAPE =
            Pattern.compile("^[a-z0-9._%+-]+@([a-z0-9-]+\\.)+[a-z]{2,}$");

    private CollegeEmail() {
        // utility class, no instances
    }

    public static boolean isCollegeEmail(String email) {
        if (email == null) {
            return false;
        }
        String clean = email.trim().toLowerCase();
        if (!SHAPE.matcher(clean).matches()) {
            return false;
        }
        String[] labels = clean.substring(clean.indexOf('@') + 1).split("\\.");
        String last = labels[labels.length - 1];
        if (labels.length < 2) {
            return false;
        }
        if (last.equals("edu")) {
            return labels.length >= 2 && !labels[labels.length - 2].isEmpty();
        }
        String secondLast = labels[labels.length - 2];
        return last.length() == 2 && labels.length >= 3
                && (secondLast.equals("edu") || secondLast.equals("ac"));
    }
}
