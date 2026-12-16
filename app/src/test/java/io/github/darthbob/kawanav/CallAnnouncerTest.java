package io.github.darthbob.kawanav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CallAnnouncerTest {
    @Test
    public void saysTheNameButNotABareNumber() {
        assertEquals("Call from Asha", CallAnnouncer.phrase(" Asha "));
        assertEquals("Call from an unsaved number", CallAnnouncer.phrase("+91 98765 43210"));
        assertEquals("Incoming call", CallAnnouncer.phrase(null));
    }

    @Test
    public void onlyIncomingCalls() {
        assertTrue(CallAnnouncer.isIncoming(1, false));
        assertTrue(CallAnnouncer.isIncoming(0, true));
        assertFalse(CallAnnouncer.isIncoming(0, false));
        assertFalse(CallAnnouncer.isIncoming(2, true));
    }
}
