package proof.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

/** The colour rules are plain logic, so they are tested without opening a window. */
public class ThemeTest {

    @Test
    public void everyWorkRequestStatusHasTheRightPillColour() {
        assertEquals(Theme.Kind.WARN, Theme.kindOfStatus("PENDING"));
        assertEquals(Theme.Kind.OK, Theme.kindOfStatus("APPROVED"));
        assertEquals(Theme.Kind.OK, Theme.kindOfStatus("COMPLETED"));
        assertEquals(Theme.Kind.ERR, Theme.kindOfStatus("REJECTED"));
        assertEquals(Theme.Kind.ACCENT, Theme.kindOfStatus("HIRED"));
        assertEquals(Theme.Kind.ACCENT, Theme.kindOfStatus("ACCEPTED"));
    }

    @Test
    public void statusLookupIgnoresCaseAndSpaces() {
        assertEquals(Theme.Kind.WARN, Theme.kindOfStatus("  pending "));
    }

    @Test
    public void unknownOrMissingStatusIsNeutralNotAnError() {
        assertEquals(Theme.Kind.NEUTRAL, Theme.kindOfStatus(null));
        assertEquals(Theme.Kind.NEUTRAL, Theme.kindOfStatus("SOMETHING_NEW"));
    }

    @Test
    public void everyKindHasDifferentTextAndBackgroundColours() {
        for (Theme.Kind kind : Theme.Kind.values()) {
            assertNotEquals(Theme.fg(kind), Theme.bg(kind));
        }
    }

    @Test
    public void alertEscapesHtmlSoMessagesCannotBreakTheLabel() {
        assertEquals("a &lt;b&gt; &amp; c", Theme.escape("a <b> & c"));
    }
}
