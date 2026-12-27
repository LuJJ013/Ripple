package com.jjlu.whatif;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PathApiTests {
    private final String origin = """
            {"age":"","present":"在外地","wish":"想回老家","question":""}
            """;
    private final String request = """
            {"journey":{"origin":%s,"start":"2026-12","seed":1,"through":12,"years":1},"plan":{
            "scenario":"MOVE","conditions":{"weeklyHours":2,"allowCosts":false,"allowContacts":false},
            "answers":{},"changes":{},"hours":{}},"manual":true}
            """.formatted(origin);
    private final String prefix = "/api/simulation/v4/";
    private final org.springframework.test.web.servlet.MockMvc mvc =
            MockMvcBuilders.standaloneSetup(new SimulationController()).build();

    @Test void returnsARecommendationAndAcceptsExplicitChoice() throws Exception {
        mvc.perform(post(prefix+"scenarios").contentType("application/json").content(origin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.suggested").value("MOVE"));
        mvc.perform(post(prefix+"play").contentType("application/json").content(request.replace("MOVE","MUSIC")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.events.length()").value(1))
                .andExpect(jsonPath("$.pending.month").value(2))
                .andExpect(jsonPath("$.pending.options[0].id").value("DO"));
    }

    @Test void returnsPairedDistribution() throws Exception {
        String current = request.replace("\"through\":12","\"through\":2").replace("\"answers\":{}","\"answers\":{\"2\":\"DO\"}");
        String body = "{\"base\":" + current + ",\"alternative\":\"PLAN\"}";
        mvc.perform(post(prefix+"outlook").contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.count").value(128))
                .andExpect(jsonPath("$.difference.same").isNumber())
                .andExpect(jsonPath("$.examples[0].alternative.hours").isNumber());
        mvc.perform(post(prefix+"outlook").contentType("application/json").content(body.replace("PLAN","DO")))
                .andExpect(status().isBadRequest());
    }

    @Test void rejectsInvalidOrPrematureEntries() throws Exception {
        for (var invalid : new String[] {
                request.replace("MOVE","UNKNOWN"), request.replace("\"hours\":{}", "\"hours\":{\"2\":41}"),
                request.replace("\"changes\":{}", "\"changes\":{\"4\":123}"),
                request.replace("\"answers\":{}", "\"answers\":{\"1\":\"DO\"}"),
                request.replace("\"hours\":{}", "\"hours\":{\"2\":null}"),
                request.replace("\"through\":12","\"through\":13")
        }) mvc.perform(post(prefix+"play").contentType("application/json").content(invalid))
                .andExpect(status().isBadRequest());
    }
}
