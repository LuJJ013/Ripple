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

    @Test void keepsAlternativesTogetherAndSeparatesTheNextFact() {
        var o=OriginController.local("我今年36岁，回家乡找工作，还是留在原地？每周能留出六小时。");
        assertEquals("回家乡找工作，还是留在原地？",o.question());
        assertEquals("每周能留出六小时",o.present());
        assertEquals("job",Interview.plan(o).questions().get(0).key());
        assertEquals(6,Interview.plan(o).statedHours());
        assertEquals(com.jjlu.whatif.simulation.Scenario.WORK,com.jjlu.whatif.simulation.Scenario.suggest(o));
        assertEquals("我还是个高中生",OriginController.local("我还是个高中生，想学编程").present());
        assertEquals("考研还是工作",OriginController.local("考研还是工作").question());
    }

    @Test void confirmsChineseHoursOnlyWhenUnambiguousAndInRange() {
        assertEquals(2,Interview.plan(OriginController.local("每周只有两个小时")).statedHours());
        assertEquals(15,Interview.plan(OriginController.local("每周约有时间，每周十五小时")).statedHours());
        assertEquals(40,Interview.plan(OriginController.local("一周最多四十小时")).statedHours());
        assertNull(Interview.plan(OriginController.local("每周四十一小时")).statedHours());
        assertNull(Interview.plan(OriginController.local("每周两小时，也可能每周四小时")).statedHours());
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
