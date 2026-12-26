package com.jjlu.whatif.simulation;

import java.time.YearMonth;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.jjlu.whatif.simulation.LifeEngine.Action.*;

class ChoiceTests {
    final LifeEngine engine = new LifeEngine();
    final Simulation.Journey j = new Simulation.Journey(new Origin("", "", "学钢琴", ""),
            YearMonth.of(2026, 12), 42);

    @Test void neverCommitsAnUnansweredMeeting() {
        var start = engine.play(j, 12, 1, 1, true, Map.of());
        assertEquals(2, start.pending().month());
        assertEquals(1, start.events().size());
        assertEquals(0,start.events().get(0).after().trust());
        var yes = engine.play(j, 2, 1, 1, true, Map.of(2,"MEET"));
        assertEquals(MEET,yes.events().get(1).action());
        assertTrue(yes.events().get(1).after().trust()>0);
        var no = engine.play(j, 12, 1, 1, false, Map.of(2,"SKIP"));
        assertTrue(no.events().stream().allMatch(e->e.after().trust()==0));
    }

    @Test void soloAndAutomaticDecisionsSurviveReplay() {
        var auto = engine.play(j,120,10,1,false,Map.of(2,"SOLO"));
        assertNull(auto.pending());
        assertTrue(auto.events().stream().noneMatch(e->e.action()==MEET || e.action()==TOGETHER));
        assertEquals(auto,engine.play(j,120,10,1,true,auto.answers()));
        assertThrows(IllegalArgumentException.class,()->engine.play(j,2,1,1,true,Map.of(2,"ACCEPT")));
        assertThrows(IllegalArgumentException.class,()->engine.play(j,2,1,1,true,Map.of(1,"MEET")));
    }

    @Test void challengeIsNotChargedBeforeSelection() {
        var pause = engine.play(j,120,10,1,true,Map.of(2,"SOLO"));
        int m=pause.pending().month();
        assertEquals("CHALLENGE",pause.pending().kind());
        var yes = engine.play(j,m+1,10,1,true,Map.of(2,"SOLO",m,"ACCEPT"));
        var no = engine.play(j,m,10,1,true,Map.of(2,"SOLO",m,"DECLINE"));
        assertEquals(pause.events(),yes.events().subList(0,m-1));
        assertEquals(no.events().get(m-1).after().budget()-2,yes.events().get(m-1).after().budget());
        assertEquals(m,yes.events().get(m).causeMonth());
    }

    @Test void migratingDoesNotRewriteHistory() {
        var old = engine.replay(j,12,5);
        var next = engine.play(j,60,5,13,true,Map.of());
        assertEquals(old.events(),next.events().subList(0,12));
    }

    @Test void constraintsExcludeUnwantedCostsAndPeople() {
        for (int seed=0;seed<50;seed++) {
            var run=new Simulation.Journey(j.origin(),j.start(),seed);
            for (var c : new Conditions[]{new Conditions(1,true,false),new Conditions(8,false,false)}) {
                var result=engine.play(run,120,10,1,false,Map.of(),c);
                for (var event: result.events()) {
                    assertEquals(0,event.after().trust());
                    assertEquals(5,event.after().budget());
                    assertNotEquals(ACCEPT,event.action());
                }
                var prompt=engine.play(run,12,1,1,true,Map.of(),c).pending();
                assertEquals("TIME",prompt.kind());
                assertEquals(2,prompt.month());
                assertThrows(IllegalArgumentException.class,()->engine.play(run,2,1,1,true,Map.of(2,"MEET"),c));
            }
        }
    }

    @Test void sameSeedDifferentTimeCommitment() {
        var one=engine.play(j,12,1,1,false,Map.of(),new Conditions(1,true,false));
        var four=engine.play(j,12,1,1,false,Map.of(),new Conditions(4,true,false));
        assertFalse(one.events().stream().anyMatch(e->e.action()==ACCEPT));
        assertTrue(four.events().stream().anyMatch(e->e.action()==ACCEPT));
        assertThrows(IllegalArgumentException.class,()->new Conditions(0,true,false));
    }
}
