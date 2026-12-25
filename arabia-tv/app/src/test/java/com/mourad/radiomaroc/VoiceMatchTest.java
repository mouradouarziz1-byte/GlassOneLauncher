package com.mourad.radiomaroc;
import org.junit.Test;
import static org.junit.Assert.*;

public class VoiceMatchTest {
    private static String match(String query){Station station=StationRepository.voiceMatch(query);return station==null?null:station.id;}
    @Test public void spokenRequestsFindTheStation() {
        assertEquals("hit_radio",match("hit radio"));
        assertEquals("hit_radio",match("metti Hit Radio"));
        assertEquals("radio_mars",match("Radio Mars"));
        assertEquals("medina",match("medina"));
        assertEquals("medradio",match("med radio"));
        assertEquals("yabiladi_amazigh",match("yabiladi azawan amazigh"));
        assertEquals("quran_maher",match("quran maher"));
        assertEquals("medina",match("meknes"));
    }
    @Test public void unknownRequestsDoNotPlayARandomStation() {
        assertNull(match("BBC World Service"));assertNull(match("radio"));assertNull(match("  "));
    }
    @Test public void lowDataStreamsAreReallyDifferent() {
        for(Station station:StationRepository.all())assertNotEquals(station.id,station.primaryUrl,station.lowDataUrl);
    }
}
