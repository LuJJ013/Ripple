package com.jjlu.whatif.simulation;

import java.time.YearMonth;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.jjlu.whatif.simulation.Scenario.*;
import static com.jjlu.whatif.simulation.PathEngine.*;

class ResourceOutlookTests {
    private final Origin origin = new Origin("","","考研还是找工作","考研还是找工作？");
    private final Simulation.Journey start = new Simulation.Journey(origin,YearMonth.of(2026,12),42L);
    private final Directions routes = Directions.suggest(STUDY,origin);
    private final Conditions rules = new Conditions(6,false,false);
    private final LifeConfig config = new LifeConfig(STUDY,WORK,2000,3000,2300,1,true,1,500,100);
    private final Outlook outlook = new Outlook();

    private Plan plan(String choice, LifeConfig life) {
        return new Plan(STUDY,rules,Map.of(2,choice),Map.of(),Map.of(),routes,life);
    }

    @Test void switchesUseTheSameWeatherAndCountOnlyTheComparedInterval(){
        var report = outlook.compare(start,plan("A",config),2,3,"B");
        var reverse = outlook.compare(start,plan("B",config),2,3,"A");
        assertEquals(report.original(),reverse.alternative());
        assertEquals(report.availableTime().more(),reverse.availableTime().fewer());
        assertEquals(128,report.availableTime().more()+report.availableTime().same()+report.availableTime().fewer());
        assertEquals(128,report.alternative().life().phases().values().stream().mapToInt(i->i).sum());
        assertEquals(report.original().life().family(),report.alternative().life().family());
        assertNotEquals(report.original().life().balance(),report.alternative().life().balance());
        for (var pair:report.examples()) {
            var p = new Plan(STUDY,rules,Map.of(2,"A"),Map.of(3,pair.seed()),Map.of(),routes,config);
            var history = new PathEngine().play(start,p,36,3,false).events();
            var before = history.get(0).after().life();
            var after = history.get(35).after().life();
            var sample = pair.original().life();
            assertEquals(after.totalSpare()-before.totalSpare(),sample.spare());
            assertEquals(after.totalFamily()-before.totalFamily(),sample.family());
            assertEquals(after.highStressMonths()-before.highStressMonths(),sample.highStress());
            assertEquals(after.balance(),sample.balance());
            assertTrue(sample.phase().endsWith(after.phase()));
        }
    }

    @Test void trialSpendsTwoMonthsOnTheFirstChoiceAndReplaysTheSwitch() {
        for (String first : new String[]{"A","B","AUTO"}) {
            String next=first.equals("B")?"A":"B";
            var report=outlook.compare(start,plan(first,config),2,1,next);
            assertNotNull(report.trial());
            assertEquals(128,report.trial().life().phases().values().stream().mapToInt(i->i).sum());
            long a=first.equals("B")?600:200;
            assertEquals(2000+700+2*a+9*(800-a),report.trial().life().balance().median());
            for (var pair:report.examples()) {
                var seeds=Map.of(3,pair.seed());
                var p=new Plan(STUDY,rules,Map.of(2,first,4,next),seeds,Map.of(),routes,config.withTrial());
                var base=new Plan(STUDY,rules,Map.of(2,first),seeds,Map.of(),routes,config);
                var engine=new PathEngine();
                var history=engine.play(start,p,12,1,false);
                var events=history.events();
                assertEquals(engine.play(start,base,3,1,false).events(),events.subList(0,3));
                assertEquals(next,events.get(3).selected());
                assertTrue(events.get(3).reason().contains("第一次尝试"));
                assertTrue(events.stream().filter(e->e.action().equals("ROUTINE")).noneMatch(e->e.reason().contains("本月可以")));
                assertEquals(0,events.get(3).after().life().memoryMonth());
                assertEquals(pair.trial().hours(),events.get(11).after().hoursSpent()-events.get(0).after().hoursSpent());
                assertEquals(pair.trial().life().balance(),events.get(11).after().life().balance());
                var saved=new Plan(STUDY,rules,history.answers(),seeds,Map.of(),routes,config.withTrial());
                assertEquals(history,engine.play(start,saved,12,1,true));
                assertNull(outlook.compare(start,p,4,1,events.get(1).selected()).trial());
            }
        }
        assertNull(outlook.compare(start,plan("A",null),2,1,"B").trial());
        assertThrows(IllegalArgumentException.class,()->new Plan(STUDY,rules,Map.of(),Map.of(),Map.of(),null,config.withTrial()));
    }

    @Test void moneyIsOptionalAndLongRangesDoNotOverflow() {
        var partial = new LifeConfig(STUDY,WORK,null,0,0,null,false,null,null,null);
        var report = outlook.compare(start,plan("A",partial),2,1,"B");
        assertNull(report.original().life().balance());
        assertNull(report.examples().get(0).alternative().life().balance());
        var debt = new LifeConfig(STUDY,WORK,0,0,10000000,null,false,null,10000000,10000000);
        var ten = outlook.compare(start,plan("B",debt),2,10,"A");
        assertEquals(-2390000000L,ten.original().life().balance().min());
        assertEquals(-2390000000.0,ten.alternative().life().balance().median());
        assertNull(outlook.compare(start,plan("A",null),2,1,"B").availableTime());
    }
}
