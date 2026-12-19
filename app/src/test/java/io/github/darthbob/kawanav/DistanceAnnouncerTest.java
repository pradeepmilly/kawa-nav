package io.github.darthbob.kawanav;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DistanceAnnouncerTest {
    @Test
    public void phrases() {
        assertEquals("12 kilometres to go", DistanceAnnouncer.phrase(12000));
        assertEquals("1 kilometre to go", DistanceAnnouncer.phrase(1000));
        assertEquals("800 metres to go", DistanceAnnouncer.phrase(780));
    }

    @Test
    public void tripLineGivesDistanceLeftNotMinutes() {
        assertEquals(5200, MapsParser.parseDistance("12 min · 5.2 km · 10:45 am"));
        assertEquals(-1, MapsParser.parseDistance("12 min · 10:45 PM"));
    }
}
