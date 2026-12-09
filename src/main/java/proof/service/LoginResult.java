package proof.service;

import proof.model.User;

/** What the login screen gets back: either a user to open a work area for, or a message to show. */
public class LoginResult {

    private final User user;      // null when the login failed
    private final String message; // error text on failure, optional notice on success

    private LoginResult(User user, String message) {
        this.user = user;
        this.message = message;
    }

    public static LoginResult success(User user, String notice) {
        return new LoginResult(user, notice);
    }

    public static LoginResult failure(String message) {
        return new LoginResult(null, message);
    }

    public boolean isSuccess() {
        return user != null;
    }

    public User getUser() {
        return user;
    }

    /** Failure reason, or an optional notice (may be empty) after a successful login. */
    public String getMessage() {
        return message;
    }
}
