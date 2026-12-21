package com.jobhunt.agent;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.jobhunt.dto.CandidateProfile;
import com.jobhunt.model.*;
import com.jobhunt.service.*;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

// Plays a scripted Gemini against the real loop and the real tools.
class JobAgentTest {

    private final ObjectMapper json = new ObjectMapper();
    private final GeminiClient gemini = mock(GeminiClient.class);
    private final JobSearchService search = mock(JobSearchService.class);
    private final DevProfileClient devProfile = mock(DevProfileClient.class);
    private final RunStore store = mock(RunStore.class);
    private final SearchRun run = new SearchRun();
    private JobAgent agent;

    @BeforeEach
    void setUp() {
        run.setId(1L);
        run.setUserId(7L);
        run.setRole("Java developer");
        run.setLocation("Bengaluru");
        run.setMaxYears(1);
        Job job = new Job();
        job.setId(10L);
        job.setTitle("Java Developer");
        job.setCompany("Acme");
        job.setDescription("Java and Docker");
        when(store.knownJobIds(7L)).thenReturn(Set.of());
        when(search.search(any(), any(), anyInt())).thenReturn(new JobSearchService.Result(List.of(job), List.of()));
        when(devProfile.candidate("Bearer x", true)).thenReturn(profile(List.of("Java")));
        agent = new JobAgent(gemini, search, devProfile, store, json, 5);
    }

    @Test
    void searchesReadsSavesAndFinishes() throws Exception {
        when(gemini.generate(any())).thenReturn(
                call("search_jobs", "{\"query\":\"java\",\"location\":\"Bengaluru\"}"),
                call("read_jobs", "{\"job_ids\":[10]}"),
                call("save_matches", "{\"matches\":[{\"job_id\":10,\"matched_skills\":[\"Java\"],\"missing_skills\":[\"Docker\",\"java\"],"
                        + "\"min_years\":0,\"location_fit\":\"MATCH\",\"reason\":\"ok\"}]}"),
                call("finish", "{\"summary\":\"Done\"}"));

        agent.run(run, "Bearer x");

        // 1 of 2 skills = 30, fresher = 25, same city = 15. The repeated "java" is not counted as missing.
        verify(store).saveMatch(eq(run), any(), eq(new ScoreCalculator.Score(30, 25, 15)),
                eq(List.of("Java")), eq(List.of("Docker")), eq(0), isNull(), eq("ok")); // no level sent = null
        verify(store).finish(1L, "Done");
    }

    @Test
    void refusesToSaveAJobItNeverRead() throws Exception {
        when(gemini.generate(any())).thenReturn(
                call("save_matches", "{\"matches\":[{\"job_id\":999,\"matched_skills\":[],\"missing_skills\":[]}]}"),
                call("finish", "{\"summary\":\"Nothing\"}"));
        agent.run(run, "Bearer x");
        verify(store, never()).saveMatch(any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void sendsTheModelReplyBackUnchanged() throws Exception {
        JsonNode first = call("search_jobs", "{\"query\":\"java\",\"location\":\"Pune\"}");
        when(gemini.generate(any())).thenReturn(first, call("finish", "{\"summary\":\"x\"}"));
        agent.run(run, "Bearer x");
        ArgumentCaptor<ObjectNode> sent = ArgumentCaptor.forClass(ObjectNode.class);
        verify(gemini, times(2)).generate(sent.capture());
        assertEquals(first, sent.getValue().path("contents").get(1)); // thoughtSignature included
        assertEquals("sig", sent.getValue().at("/contents/1/parts/0/thoughtSignature").asText());
    }

    @Test
    void stopsAtTheStepLimit() throws Exception {
        when(gemini.generate(any())).thenReturn(call("search_jobs", "{\"query\":\"java\",\"location\":\"Pune\"}"));
        agent.run(run, "Bearer x");
        verify(gemini, times(5)).generate(any());
        verify(store).finish(eq(1L), contains("step limit"));
    }

    @Test
    void geminiProblemFailsTheRunWithAClearMessage() {
        when(gemini.generate(any())).thenThrow(new AgentException("limit used up"));
        agent.run(run, "Bearer x");
        verify(store).fail(1L, "limit used up");
    }

    @Test
    void emptyProfileStopsBeforeCallingGemini() {
        when(devProfile.candidate("Bearer x", true)).thenReturn(profile(List.of()));
        agent.run(run, "Bearer x");
        verifyNoInteractions(gemini);
        verify(store).fail(eq(1L), contains("DevProfile"));
    }

    private static CandidateProfile profile(List<String> skills) {
        return new CandidateProfile(null, null, null, skills, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    private JsonNode call(String name, String args) throws Exception {
        return json.readTree("{\"role\":\"model\",\"parts\":[{\"functionCall\":{\"name\":\"" + name + "\",\"args\":" + args
                + "},\"thoughtSignature\":\"sig\"}]}");
    }
}
