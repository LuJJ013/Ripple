package com.jjlu.whatif.simulation;

import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class OutlookTests {
    private final Simulation.Journey start = new Simulation.Journey(
            new Origin("","","想做开源项目","能坚持吗？"), YearMonth.of(2026,12), 131);
    private final Outlook outlook = new Outlook();
    private final Conditions rules = new Conditions(4,false,false);
    private final PathEngine.Plan plan = new PathEngine.Plan(Scenario.PROJECT,rules,Map.of(2,"DO"),Map.of(),Map.of());

    @Test void pairedReportsCanBeReversedWithoutChangingTheDraws() {
        var first = outlook.compare(start,plan,2,5,"REST");
        var other = new PathEngine.Plan(Scenario.PROJECT,rules,Map.of(2,"REST"),Map.of(),Map.of());
        var reverse = outlook.compare(start,other,2,5,"DO");
        assertEquals(first.original(),reverse.alternative());
        assertEquals(first.alternative(),reverse.original());
        int total = first.original().distribution().values().stream().mapToInt(i->i).sum();
        assertEquals(128,total);
        assertEquals(total, first.difference().more() + first.difference().same() + first.difference().fewer());
        assertEquals(first.difference().more(),reverse.difference().fewer());
        assertTrue(first.original().distribution().size() > 1);
        assertEquals(first,outlook.compare(start,plan,2,5,"REST"));
    }

    @Test void projectedPathsCanBeOpenedWithIdenticalCounts() {
        var report = outlook.compare(start,plan,2,10,"PLAN");
        assertEquals(3,report.examples().size());
        for (var pair: report.examples()) {
            for (var answer : new String[]{"DO","PLAN"}) {
                var branch=new PathEngine.Plan(Scenario.PROJECT,rules,Map.of(2,answer),Map.of(3,pair.seed()),Map.of());
                var events = new PathEngine().play(start,branch,120,10,false).events();
                var end=events.get(119).after();
                var expected=answer.equals("DO") ? pair.original() : pair.alternative();
                assertEquals(expected.hours(),end.hoursSpent()-events.get(0).after().hoursSpent());
                assertEquals(expected.stages(),end.completed());
                assertEquals(expected.setbacks(),end.setbacks());
                assertEquals(0,end.costs());
                assertEquals(0,end.meetings());
            }
        }
    }

    @Test void cannotChangePastOrInventAnswers() {
        assertThrows(IllegalArgumentException.class,()->outlook.compare(start,plan,2,1,"DO"));
        assertThrows(IllegalArgumentException.class,()->outlook.compare(start,plan,2,1,"TOOLS"));
        assertThrows(IllegalArgumentException.class,()->outlook.compare(start,plan,3,1,"REST"));
        assertThrows(IllegalArgumentException.class,()->outlook.compare(start,plan,12,1,null));
        assertThrows(IllegalArgumentException.class,()->outlook.compare(start,plan,8,1,null));
        var auto=new PathEngine().play(start,plan,11,1,false);
        var later=new PathEngine.Plan(Scenario.PROJECT,rules,auto.answers(),Map.of(),Map.of());
        var shortRun = outlook.compare(start,later,11,1,null);
        assertNull(shortRun.alternative());
        assertEquals(1, shortRun.examples().size());
        assertEquals(0,shortRun.original().stages().max());
    }
}
