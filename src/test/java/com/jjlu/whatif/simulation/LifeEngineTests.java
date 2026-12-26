package com.jjlu.whatif.simulation;

import com.jjlu.whatif.SimulationController;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.YearMonth;
import java.util.HashSet;

import static com.jjlu.whatif.simulation.LifeEngine.Action.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LifeEngineTests {
    private final LifeEngine engine = new LifeEngine();
    private final Origin origin = new Origin("", "喜欢自己摸索", "想学钢琴", "");
    private Simulation.Journey journey(Origin o, int seed) {
        return new Simulation.Journey(o, YearMonth.of(2026,12), seed);
    }

    @Test void sameOfferDifferentMemories() {
        var common = LifeState.initial(origin);
        common = engine.apply(common, 1, BEGIN, false);
        common = engine.apply(common, 2, PRACTICE, false);
        common = engine.apply(common, 3, ACCEPT, false);
        var success = engine.apply(common, 4, SUCCESS, false);
        var setback = engine.apply(common, 4, SETBACK, false);
        var offer = new LifeEngine.Opportunity(80, 60);
        assertEquals(ACCEPT, engine.decide(success, 5, SUCCESS, offer, false).action());
        var declined = engine.decide(setback, 5, SETBACK, offer, false);
        assertEquals(DECLINE, declined.action());
        assertEquals(4, declined.cause());
        assertEquals(1, common.memories().size());
        // 仅移除受挫记忆，精力、预算、偏好、技能和机会全部保持不变。
        var without = new LifeState(setback.energy(), setback.budget(), setback.skill(),
                setback.initiative(), setback.openness(), setback.trust(), setback.familyTime(),
                setback.milestones(), setback.priority(), setback.goal(), setback.situation(), common.memories());
        var easier = new LifeEngine.Opportunity(80, 20);
        assertEquals(DECLINE, engine.decide(setback, 5, SETBACK, easier, false).action());
        assertEquals(ACCEPT, engine.decide(without, 5, SETBACK, easier, false).action());
    }

    @Test void replayRespectsConstraintsAndNeverLeavesPendingChallenge() {
        var actions = new HashSet<LifeEngine.Action>();
        for (int seed=0; seed<120; seed++) {
            var j = journey(origin,seed);
            var timeline = engine.replay(j,120,10);
            assertEquals(timeline.events().subList(0,12), engine.replay(j,12,1).events());
            for (var event : timeline.events()) {
                actions.add(event.action());
                var state = event.after();
                assertTrue(state.energy() >= 0 && state.energy() <= 6);
                assertTrue(state.budget() >= 0);
                assertTrue(event.causeMonth() >= 0 && event.causeMonth() < event.month());
                assertTrue(state.memories().stream().allMatch(m -> m.month() <= event.month()));
                if (event.month()%12 == 0) assertEquals(REVIEW, event.action());
                if (event.action()==ACCEPT) {
                    var result = timeline.events().get(event.month());
                    assertTrue(result.action()==SUCCESS || result.action()==SETBACK);
                    assertEquals(event.month(),result.causeMonth());
                }
                if (event.action()==TOGETHER) assertTrue(state.last(MEET)>0);
                assertNotEquals(FAMILY,event.action());
            }
        }
        assertEquals(LifeEngine.Action.values().length-1, actions.size());
    }

    @Test void familyTimeRequiresExpressedGoal() {
        assertNotEquals(LifeState.Priority.CONNECTION,
                LifeState.initial(new Origin("", "", "不想陪伴家人", "")).priority());
        var profile = new Origin("","我想多陪伴家人","学钢琴","");
        assertTrue(engine.replay(journey(profile,4),12,1).events().get(11).after().familyTime()>0);
    }

    @Test void apiReturnsReasonsAndRejectsInvalidMonth() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new SimulationController()).build();
        var request = """
                {"origin":{"age":"","present":"上学","wish":"想学钢琴","question":""},
                 "seed":23,"start":"2026-12","years":1,"through":%d}
                """;
        String path="/api/simulation/v3/replay";
        mvc.perform(post(path).contentType("application/json").content(request.formatted(12)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.events[11].action").value("REVIEW"))
                .andExpect(jsonPath("$.events[11].reason").isNotEmpty())
                .andExpect(jsonPath("$.events[11].after.memories").isArray());
        mvc.perform(post(path).contentType("application/json").content(request.formatted(13)))
                .andExpect(status().isBadRequest());
    }
}
