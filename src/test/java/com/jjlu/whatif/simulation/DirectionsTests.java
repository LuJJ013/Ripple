package com.jjlu.whatif.simulation;

import com.jjlu.whatif.OriginController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.time.YearMonth;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class DirectionsTests {
    final Origin origin=new Origin("","还在读书","","考研还是找工作？");
    final Simulation.Journey j=new Simulation.Journey(origin, YearMonth.of(2026,12),37);
    final Directions routes=Directions.suggest(Scenario.STUDY,origin);
    final PathEngine engine=new PathEngine();

    PathEngine.Plan plan(Map<Integer,String> answers) {
        return new PathEngine.Plan(Scenario.STUDY,new Conditions(4,false,false),answers,Map.of(),Map.of(),routes);
    }

    @Test void aChoiceChangesDailyActivitiesAcrossYears() {
        var school=engine.play(j,plan(Map.of(2,"A")),36,3,false);
        var job=engine.play(j,plan(Map.of(2,"B")),36,3,false);
        assertTrue(school.events().get(1).text().contains("考研"));
        assertTrue(job.events().get(1).text().contains("求职"));
        assertTrue(job.events().get(2).after().hoursSpent() < school.events().get(2).after().hoursSpent());
        assertNotEquals(job.events().get(2).after().target(), school.events().get(2).after().target());
        assertEquals("A",school.events().get(12).selected());
        assertEquals("B",job.events().get(12).selected());
        assertEquals(job,engine.play(j,plan(job.answers()),36,3,true));
        assertNotNull(new Outlook().compare(j,plan(Map.of(2,"A")),2,3,"B").difference());
    }

    @Test void canSwitchButNotSilentlyRewriteThePast() {
        var school=engine.play(j,plan(Map.of(2,"A")),12,2,false);
        var next=new HashMap<>(school.answers());
        next.put(13,"B");
        var job=engine.play(j,plan(next),24,2,false);
        assertEquals(school.events(),job.events().subList(0,12));
        assertEquals(routes.b().name(),job.events().get(12).after().direction());
        assertTrue(job.events().get(12).after().preparation()<=3);
        assertThrows(IllegalArgumentException.class,()->engine.play(j,plan(Map.of(2,"DO")),2,1,false));
    }

    @Test void allPresetsRoundTripAndOnlyExplicitAiUsesAModel() throws Exception {
        var mapper=new ObjectMapper();
        for(var s:Scenario.values()){
            var d=Directions.suggest(s,origin);
            assertEquals(d,mapper.readValue(mapper.writeValueAsString(d),Directions.class));
        }
        assertThrows(IllegalArgumentException.class,()->new Directions(routes.a(),routes.a()));
        assertThrows(IllegalArgumentException.class,()->new Directions.Route(" ",Directions.Pace.FOCUSED,List.of(),List.of()));
        var controller=new OriginController(mapper,"unset","");
        var unavailable=assertThrows(ResponseStatusException.class,()->controller.directions(
                new OriginController.Draft("想学琴","",Scenario.MUSIC)));
        assertEquals(503,unavailable.getStatusCode().value());
    }
}
