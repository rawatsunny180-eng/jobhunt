package com.jobhunt.source;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SourceTextTest {

    @Test
    void cleansEscapedHtml() {
        assertEquals("Java & SQL\nSpring", HtmlText.clean("&lt;p&gt;Java &amp;amp; SQL&lt;/p&gt;&lt;p&gt;&amp;nbsp;Spring&lt;/p&gt;"));
    }

    @Test
    void bothCityNamesMatch() {
        assertTrue(Locations.matches("Bangalore, Karnataka", "Bengaluru"));
        assertFalse(Locations.matches("Pune", "Bengaluru"));
        assertFalse(Locations.matches(null, "Bengaluru"));
    }
}
