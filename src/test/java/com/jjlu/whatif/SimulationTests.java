package com.jjlu.whatif;

import com.jjlu.whatif.simulation.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.YearMonth;
import java.util.HashSet;

import static com.jjlu.whatif.simulation.Simulation.Action.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SimulationTests {
    private final Simulation engine = new Simulation();
    private final Origin origin = new Origin("21", "大三", "想做开源项目", "考研还是工作？");
    private final YearMonth start = YearMonth.of(2026, 12);

    @Test void deterministicAndConsistentAcrossSeeds() {
        var paths = new HashSet<Object>();
        for (int seed = 0; seed < 500; seed++) {
            var journey = new Simulation.Journey(origin, start, seed);
            var events = engine.replay(journey, 12).events();
            paths.add(events.stream().map(Simulation.Event::action).toList());
            for (int i = 0; i < events.size(); i++) {
                var event = events.get(i);
                assertEquals(events.subList(0, i + 1), engine.replay(journey, i + 1).events());
                assertEquals(start.plusMonths(i + 1), event.date());
                assertTrue(event.causeMonth() >= 0 && event.causeMonth() < event.month());
                assertTrue(event.after().energy() >= 0 && event.after().energy() <= 3);
                assertEquals(i > 0 && events.get(i - 1).action() == ASK, event.action() == REPLY);
                if (i > 0 && events.get(i - 1).after().energy() == 0 && event.action() != REPLY) {
                    assertEquals(REST, event.action());
                }
            }
            assertFalse(events.get(11).after().waitingForReply());
        }
        assertTrue(paths.size() > 1);
    }

    @Test void differentProfiles() {
        assertTrue(engine.replay(new Simulation.Journey(origin, start, 0), 1)
                .events().get(0).text().contains("仓库"));
        var music = new Origin("", "退休", "学钢琴", "");
        assertTrue(engine.replay(new Simulation.Journey(music, start, 0), 1)
                .events().get(0).text().contains("旋律"));
    }

    @Test void endpointChecksBoundsAndDates() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new SimulationController()).build();
        String payload = """
                {"origin":{"age":"","present":"上学","wish":"","question":""},
                 "seed":1,"start":"2026-12","through":%d}
                """;
        String url = "/api/simulation/v1/replay";
        mvc.perform(post(url).contentType("application/json").content(payload.formatted(1)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.events[0].month").value(1))
                .andExpect(jsonPath("$.horizon").value(60));
        var template = payload.replace("\"seed\":1", "\"years\":%d,\"seed\":1");
        for (int years : new int[]{0, 11, 1}) {
            mvc.perform(post(url).contentType("application/json").content(template.formatted(years, 13)))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post(url).contentType("application/json").content(template.formatted(10, 120)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.events.length()").value(120));
        for (int month : new int[]{0, 61}) {
            mvc.perform(post(url).contentType("application/json").content(payload.formatted(month)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test void lengthDoesNotChangePastEvents() {
        for (int seed = 0; seed < 50; seed++) {
            var journey = new Simulation.Journey(origin, start, seed);
            var decade = engine.replay(journey, 120, 10).events();
            for (int years = 1; years <= 10; years++) {
                int months = years * 12;
                var result = engine.replay(journey, months, years);
                assertEquals(months, result.horizon());
                assertEquals(decade.subList(0, months), result.events());
                var last = result.events().get(months - 1);
                assertEquals(start.plusYears(years), last.date());
                assertFalse(last.after().waitingForReply());
            }
        }
    }
}
