package proof.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

public class PasswordHasherTest {

    // The hash stored for every demo account in db/init/02_seed.sql
    private static final String DEMO_HASH =
            "aa69dfb71cfe83935df34b25dfca8f4a63cb492a9259f64fa5162e59e5ec4ff4";

    @Test
    public void demoPasswordMatchesTheSeededHash() {
        assertEquals(DEMO_HASH, PasswordHasher.sha256("Proof@123"));
    }

    @Test
    public void hashIs64HexCharacters() {
        assertEquals(64, PasswordHasher.sha256("anything").length());
    }

    @Test
    public void differentPasswordsGiveDifferentHashes() {
        assertNotEquals(PasswordHasher.sha256("Proof@123"), PasswordHasher.sha256("proof@123"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullPasswordIsRejected() {
        PasswordHasher.sha256(null);
    }
}
