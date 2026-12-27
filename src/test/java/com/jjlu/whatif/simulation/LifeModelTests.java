package com.jjlu.whatif.simulation;

import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.Map;

import static com.jjlu.whatif.simulation.Conditions.Background.*;
import static com.jjlu.whatif.simulation.PathEngine.*;
import static com.jjlu.whatif.simulation.Scenario.*;
import static org.junit.jupiter.api.Assertions.*;

class LifeModelTests {
    private final PathEngine engine = new PathEngine();
    private final Origin origin = new Origin("", "", "", "考研还是找工作？");
    private final Simulation.Journey start = new Simulation.Journey(origin, YearMonth.of(2026, 12), 42);
    private final Conditions rules = new Conditions(6, false, false);
    private final LifeConfig blank = new LifeConfig(STUDY, WORK, null, null, null, null, null, null, null, null);
    private final Directions routes = equallyFocused();

    private Directions equallyFocused() {
        var suggested = Directions.suggest(STUDY, origin);
        var b = suggested.b();
        return new Directions(suggested.a(), new Directions.Route(b.name(), suggested.a().pace(), b.tasks(), b.goals()));
    }

    private Plan plan(Conditions conditions, Map<Integer, String> answers, LifeConfig life) {
        return new Plan(STUDY, conditions, answers, Map.of(), Map.of(), routes, life);
    }

    @Test void differentPathsChangeResultsEvenWithTheSamePaceAndWeather() {
        int different = 0;
        for (int seed = 0; seed < 128; seed++) {
            var journey = new Simulation.Journey(origin, start.start(), seed);
            var a = engine.play(journey, plan(rules, Map.of(2,"A",13,"A",25,"A"), blank), 36, 3, false);
            var b = engine.play(journey, plan(rules, Map.of(2,"B",13,"B",25,"B"), blank), 36, 3, false);
            assertEquals(a.events().stream().map(Moment::context).toList(), b.events().stream().map(Moment::context).toList());
            assertEquals(a.events().get(1).after().hoursSpent(), b.events().get(1).after().hoursSpent());
            assertEquals(STUDY, a.events().get(1).after().life().scene());
            assertEquals(WORK, b.events().get(1).after().life().scene());
            if (a.events().get(35).after().completed() != b.events().get(35).after().completed()) different++;
        }
        assertTrue(different > 0, "同一节奏下，方向不能只改变文案");
    }

    @Test void timeAndJobBackgroundHaveIndependentEffects() {
        var looking = new Conditions(6, false, false, LOOKING, null);
        var offer = new Conditions(6, false, false, OFFER, null);
        var moreTime = new Conditions(40, false, false, LOOKING, null);
        var job = Map.of(2, "B");
        var first = engine.play(start, plan(looking, job, blank), 2, 1, true).events().get(1).after();
        var accepted = engine.play(start, plan(offer, job, blank), 2, 1, true).events().get(1).after();
        var longer = engine.play(start, plan(moreTime, job, blank), 2, 1, true).events().get(1).after();
        assertNotEquals(first.life().phase(), accepted.life().phase());
        assertTrue(accepted.preparation() > first.preparation());
        assertEquals(first.hoursSpent(), accepted.hoursSpent());
        assertTrue(longer.life().usedHours() > first.life().usedHours());
        assertTrue(longer.life().skill() > first.life().skill());
        var study = Map.of(2, "A");
        assertEquals(engine.play(start, plan(looking, study, blank), 2, 1, true),
                engine.play(start, plan(offer, study, blank), 2, 1, true));
    }

    @Test void switchingKeepsSharedBalancesButEachRouteHasItsOwnMemory() {
        var config = new LifeConfig(STUDY, WORK, 500, 2000, 1500, 1, true, 1, 100, 250);
        var run = engine.play(start, plan(rules, Map.of(2,"A",13,"B",25,"A"), config), 36, 3, false);
        var events = run.events();
        var initial = events.get(0).after().life();
        assertNull(initial.scene());
        assertEquals(1000L, initial.balance());
        var first = events.get(11).after().life();
        assertEquals(1000L + 11*400, first.balance());
        assertTrue(first.memoryMonth() > 0);
        var other = events.get(12).after().life();
        assertEquals(WORK, other.scene());
        assertEquals(0, other.memoryMonth());
        assertEquals("", other.memory());
        var returned = events.get(24).after().life();
        assertEquals(STUDY, returned.scene());
        assertEquals(first.memory(), returned.memory());
        assertEquals(first.memoryMonth(), returned.memoryMonth());
        assertEquals(first.phase(), returned.phase());
        assertTrue(returned.skill() >= first.skill());
        assertEquals(first.balance() + 12*250 + 400, returned.balance());
        assertEquals(run, engine.play(start, plan(rules, run.answers(), config), 36, 3, true));
    }

    @Test void noTimeMeansNoProgressUntilTheScheduleChanges() {
        var config = new LifeConfig(STUDY, WORK, null, null, null, 6, true, 1, null, null);
        var answers = Map.of(2,"B");
        var blocked = engine.play(start, plan(rules, answers, config), 12, 1, true);
        assertNull(blocked.pending());
        var end = blocked.events().get(11).after();
        assertEquals(0, end.hoursSpent());
        assertEquals(0, end.completed());
        assertEquals(0, end.life().skill());
        assertTrue(end.life().shortage() > 0);
        var changed = new Plan(STUDY, rules, answers, Map.of(), Map.of(4,12), routes, config);
        var resumed = engine.play(start, changed, 12, 1, false);
        assertEquals(blocked.events().subList(0,3), resumed.events().subList(0,3));
        assertTrue(resumed.events().get(11).after().hoursSpent() > 0);
        int family = 0, spare = 0, spent = 0;
        for (var event : resumed.events()) {
            var state = event.after();
            var life = state.life();
            int weeks = life.commuteHours() / 6;
            assertTrue(weeks >= 2 && weeks <= 4);
            assertEquals(weeks * state.weeklyHours(),
                    life.commuteHours() + life.familyHours() + life.spareHours() + life.usedHours());
            if (event.month() >= 4) {
                assertEquals(weeks, life.familyHours());
                assertTrue(life.spareHours() >= weeks);
                assertEquals(0, life.shortage());
            }
            assertEquals(family += life.familyHours(), life.totalFamily());
            assertEquals(spare += life.spareHours(), life.totalSpare());
            assertEquals(spent += life.usedHours(), state.hoursSpent());
        }
    }

    @Test void longRunsTrackPressureAndNegativeBalancesWithoutOverflow() {
        var config = new LifeConfig(STUDY, WORK, 0, 0, 10_000_000, 0, false, 0, 10_000_000, 0);
        var plan = new Plan(STUDY, new Conditions(16,false,false), Map.of(), Map.of(), Map.of(), null, config);
        var run = engine.play(start, plan, 120, 10, false);
        int high = 0, stress = 0;
        boolean recovered = false;
        for (var event : run.events()) {
            var life = event.after().life();
            assertEquals(-20_000_000L * event.month(), life.balance());
            assertTrue(life.stress() >= 0 && life.stress() <= 100);
            if (life.stress() >= 60) high++;
            assertEquals(high, life.highStressMonths());
            if (event.action().equals("REST") && life.stress() < stress) recovered = true;
            stress = life.stress();
        }
        assertTrue(high > 0);
        assertTrue(recovered);
    }

    @Test void incompleteInputsDoNotInventMoneyOrRelationshipsAndLegacyPlansRemainOptedOut() {
        var old = engine.play(start, plan(rules, Map.of(), null), 12, 1, false);
        assertTrue(old.events().stream().allMatch(m -> m.after().life() == null));
        for (int missing = 0; missing < 3; missing++) {
            var budget = new Integer[]{1000, 2000, 3000};
            budget[missing] = null;
            var config = new LifeConfig(STUDY, WORK, budget[0], budget[1], budget[2], null, null, null, null, null);
            var run = engine.play(start, plan(rules, Map.of(), config), 36, 3, false);
            for (var event : run.events()) {
                var state = event.after();
                assertNull(state.life().balance());
                assertEquals(0, state.life().totalFamily());
                assertEquals(0, state.meetings());
                assertEquals(0, state.costs());
                if (event.decision() != null)
                    assertTrue(event.decision().options().stream().noneMatch(o -> o.id().equals("PAIR") || o.id().equals("TOOLS")));
            }
        }
        assertThrows(IllegalArgumentException.class, () -> new LifeConfig(STUDY,WORK,-1,0,0,0,true,0,0,0));
        assertThrows(IllegalArgumentException.class, () -> new LifeConfig(STUDY,WORK,0,0,0,0,true,41,0,0));
    }
}
