package com.jjlu.whatif.simulation;

import org.junit.jupiter.api.Test;
import java.time.YearMonth;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.jjlu.whatif.simulation.PathEngine.*;

class PathEngineTests {
    private final PathEngine engine = new PathEngine();
    private final Origin origin = new Origin("", "工作中", "想学钢琴", "");
    private final Conditions rules = new Conditions(4, false, false);
    private final Simulation.Journey journey = new Simulation.Journey(origin, YearMonth.of(2026,12),42);
    private Plan plan(Map<Integer,String> answers) {
        return new Plan(Scenario.MUSIC, rules, answers, Map.of(), Map.of());
    }

    @Test void chooseDoesNotSpendAheadAndCannotCreatePeople() {
        var start = engine.play(journey, plan(Map.of()), 12,1,true);
        assertEquals(1, start.events().size());
        assertEquals(2, start.pending().month());
        assertEquals("2027-01", start.events().get(0).date().toString());
        assertTrue(start.pending().options().get(0).label().contains("慢弹"));
        for (var id: List.of("TOOLS","PAIR","unknown"))
            assertThrows(IllegalArgumentException.class, () -> engine.play(journey,plan(Map.of(2,id)),12,1,false));
        var next = engine.play(journey, plan(Map.of(2,"DO")),12,1,true);
        assertNotNull(next.pending());
        assertTrue(next.pending().options().stream().noneMatch(o -> o.id().equals("PAIR") || o.id().equals("TOOLS")));
        assertEquals(start.events().get(0), next.events().get(0));
        var m = next.pending().month();
        assertThrows(IllegalArgumentException.class, () -> engine.play(journey,plan(Map.of(2,"DO",m,"PAIR")),12,1,true));
        assertThrows(IllegalArgumentException.class, () -> engine.play(journey,plan(Map.of(2,"DO",m,"TOOLS")),12,1,true));
    }

    @Test void changingAMindLeavesExternalConditionsAlone() {
        var a = engine.play(journey, plan(Map.of(2,"PLAN")), 60,5,false);
        var b = engine.play(journey, plan(Map.of(2,"DO")), 60,5,false);
        assertEquals(a.events().stream().map(Moment::context).toList(), b.events().stream().map(Moment::context).toList());
        assertNotEquals(a.events().get(1).after(), b.events().get(1).after());
        var c = engine.play(journey, new Plan(Scenario.MUSIC,rules,Map.of(2,"DO"),Map.of(13,56L),Map.of(14,1)),60,5,false);
        assertEquals(b.events().subList(0,12), c.events().subList(0,12));
        assertNotEquals(b.events().get(13).context(), c.events().get(13).context());
        assertEquals(1, c.events().get(59).after().weeklyHours());
    }

    @Test void allScenesReplayAcrossTenYears() {
        for (var scene : Scenario.values()) for (int seed=0; seed<40; seed++) {
            var conditions = new Conditions(1 + seed,seed%3==0,seed%4==0,null,Conditions.Preference.values()[seed%3]);
            var start = new Simulation.Journey(origin,journey.start(),seed);
            var play = engine.play(start,new Plan(scene, conditions, Map.of(), Map.of(), Map.of()),120,10,false);
            assertEquals(120, play.events().size());
            assertEquals(play, engine.play(start,new Plan(scene, conditions, play.answers(),Map.of(), Map.of()),120,10,true));
            int used = 0;
            for (var e: play.events()) {
                var s = e.after();
                assertTrue(s.energy() >= 0 && s.energy() <= 6);
                assertTrue(s.preparation() >= 0 && s.preparation() <= 10);
                assertTrue(e.causeMonth() < e.month());
                assertTrue(s.hoursSpent() - used <= s.weeklyHours() * 4);
                used = s.hoursSpent();
                if (!conditions.allowCosts() || conditions.weeklyHours()<4) assertEquals(0,s.costs());
                if (!conditions.allowContacts()) assertEquals(0,s.meetings());
                if (e.month()%12 == 0) {
                    assertEquals("REVIEW",e.action());
                    assertTrue(e.causeMonth() > e.month() - 12);
                    var memory = play.events().get(e.causeMonth() - 1);
                    assertTrue(e.text().contains(memory.text()));
                    assertFalse(e.text().contains("个阶段"));
                }
                if (e.action().equals("ATTEMPT")) assertEquals(e.month(),play.events().get(e.month()).causeMonth());
            }
        }
    }

    @Test void choicesHaveConsequencesEvenWithOneHourAndNoMoney() {
        var outcomes = new HashSet<String>();
        for (long seed=0;seed<100;seed++) {
            var restricted = new Conditions(1,false,false);
            var branch = new Plan(Scenario.STUDY,restricted,Map.of(2,"DO"),Map.of(3,seed),Map.of());
            var m = engine.play(journey,branch,12,1,true).pending().month();
            var decided = new Plan(Scenario.STUDY,restricted,Map.of(2,"DO",m,"TRY"),Map.of(3,seed),Map.of());
            outcomes.add(engine.play(journey,decided,m+1,1,true).events().get(m).action());
        }
        assertEquals(Set.of("SUCCESS","SETBACK"),outcomes);
    }

    @Test void noAgeOrJobGuessing() {
        assertEquals(Scenario.GENERAL, Scenario.suggest(new Origin("16","高中生","","")));
        assertEquals(Scenario.MOVE, Scenario.suggest(new Origin("45","工作","想回老家","")));
        assertEquals(Scenario.MOVE, Scenario.suggest(new Origin("","","换个城市生活","")));
        assertEquals(Scenario.MOVE, Scenario.suggest(new Origin("","","","换一座城市会怎么样？")));
        assertEquals(Scenario.WORK, Scenario.suggest(new Origin("60","","想回老家找工作","")));
        assertEquals(Scenario.GENERAL, Scenario.suggest(new Origin("","","不想考研","")));
        var p = new Plan(Scenario.WORK,new Conditions(3,false,false,Conditions.Background.OFFER,null),Map.of(),Map.of(),Map.of());
        assertTrue(engine.play(journey,p,2,1,true).pending().options().get(0).label().contains("录用条件"));
    }
}
