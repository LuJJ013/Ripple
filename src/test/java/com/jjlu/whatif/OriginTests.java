package com.jjlu.whatif;

import com.jjlu.whatif.simulation.Origin;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"DEEPSEEK_API_KEY=", "whatif.open.browser=false"})
@AutoConfigureMockMvc
class OriginTests {
    @Autowired MockMvc mvc;

    @Test void splitsOnlyExplicitFacts() throws Exception {
        mvc.perform(post("/api/origin").contentType("application/json")
                        .content("{\"text\":\"我今年21岁，大三，想做开源项目，考研还是工作？\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.age").value("21"))
                .andExpect(jsonPath("$.present").value("大三"))
                .andExpect(jsonPath("$.wish").value("想做开源项目"))
                .andExpect(jsonPath("$.question").value("考研还是工作？"));
    }

    @Test void leavesUnknownsBlank() {
        assertEquals(new Origin("", "我妹妹今年18岁", "", ""),
                OriginController.local("我妹妹今年18岁"));
    }

    @Test void rejectsInvalidText() throws Exception {
        for (var text : new String[]{"  ", "a".repeat(601)}) {
            mvc.perform(post("/api/origin").contentType("application/json")
                    .content("{\"text\":\""+text+"\"}")).andExpect(status().isBadRequest());
        }
    }

    @Test void remoteRequiresConfiguration() throws Exception {
        mvc.perform(post("/api/origin").contentType("application/json")
                .content("{\"text\":\"我在上学\",\"ai\":true}")).andExpect(status().isServiceUnavailable());
    }
}
