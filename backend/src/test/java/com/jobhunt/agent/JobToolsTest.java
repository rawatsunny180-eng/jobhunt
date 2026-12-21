package com.jobhunt.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.MissingNode;
import com.fasterxml.jackson.databind.node.NullNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class JobToolsTest {

    private static final JsonNodeFactory node = JsonNodeFactory.instance;

    @Test
    void readsNumbers() {
        assertEquals(3, JobTools.years(node.numberNode(3)));
        assertEquals(0, JobTools.years(node.numberNode(0)));
        assertEquals(2, JobTools.years(node.numberNode(2.0))); // Gemini may send 2.0
    }

    @Test
    void readsTheFirstNumberInText() {
        assertEquals(3, JobTools.years(node.textNode("3")));
        assertEquals(5, JobTools.years(node.textNode("5+")));
        assertEquals(3, JobTools.years(node.textNode("3 years")));
        assertEquals(2, JobTools.years(node.textNode("2-5")));
    }

    @Test
    void minusOneMeansNotStated() {
        assertNull(JobTools.years(node.numberNode(-1)));
        assertNull(JobTools.years(node.textNode("-1")));
    }

    @Test
    void anythingElseGivesNull() {
        assertNull(JobTools.years(node.textNode("not stated")));
        assertNull(JobTools.years(node.textNode("")));
        assertNull(JobTools.years(node.textNode("99999999999"))); // too big for an int
        assertNull(JobTools.years(NullNode.getInstance()));
        assertNull(JobTools.years(MissingNode.getInstance())); // min_years left out
        assertNull(JobTools.years(node.booleanNode(true)));
    }

    @Test
    void dropsValuesThatAreNotSkills() {
        var list = node.arrayNode().add("None").add("Java").add("N/A").add("na").add("NIL")
                .add("-").add("").add("  none ").add("Spring Boot");
        assertEquals(List.of("Java", "Spring Boot"), JobTools.skills(list));
        assertEquals(List.of(), JobTools.skills(node.arrayNode().add("None")));
    }
}
