package com.jjlu.ripple;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MondayTests {
    private static AfterHours.Reel run(int delay,String... day){
        var steps=new ArrayList<>(List.of(day));
        steps.add("shift");
        for(int i=0;i<delay+1;i++) steps.add("wait");
        steps.add("depart");
        return Monday.replay(steps).reel();
    }
    @Test void defaultMorningAndFirstDrive(){
        assertEquals("room",Monday.replay(List.of()).place());
        var first=Monday.replay(List.of("shift","depart")).reel();
        assertEquals(run(0),first);
        assertEquals(1300,first.depart());
        assertTrue(first.caught());
        assertFalse(first.boarded());
        assertTrue(first.encounter());
        assertEquals("meeting",first.shelter());
    }
    @Test void minuteByMinute(){
        for(int i=0;i<=5;i++){
            var r=run(i);
            assertEquals(1315+i,r.platform());
            assertEquals(i>=2,r.boarded());
            assertEquals(i<2,r.encounter());
            assertEquals(i<2,r.caught());
        }
    }
    @Test void realAlternatives(){
        var help=run(0,"go-flower","rack");
        assertTrue(help.boarded() && help.caught() && !help.encounter());
        assertEquals("alone",help.shelter());
        assertEquals(1299,run(0,"go-print","tool","go-flower","repair").arrival());
        assertEquals(1302,run(0).arrival());
    }
    @Test void passageMustBeShared(){
        assertFalse(run(2,"go-metro","passage").caught());
        var told=Monday.replay(List.of("go-metro","passage","shift","tell","wait","wait","wait","depart")).reel();
        assertTrue(told.boarded() && told.caught());
        assertEquals(1315,told.platform());
    }
    @Test void exposureCannotBeUsedTwice(){
        var portrait=run(0,"go-flower","invite","go-studio","portrait");
        assertFalse(portrait.encounter());
        assertEquals("portrait",portrait.print());
        assertEquals("waiting",portrait.shelter());
        assertEquals("stop",run(2,"go-flower","invite","go-studio","portrait").shelter());
    }
    @Test void musicianAffectsPrinterButNotTransport(){
        assertFalse(run(2).printVisit());
        assertTrue(run(2,"go-park","song","go-print","late").printVisit());
        assertFalse(run(0,"go-park","song","go-print","late").printVisit());
    }
    @Test void locationsAndClockAreEnforced(){
        for(var steps:List.of(List.of("depart"),List.of("go-flower","repair"),List.of("go-flower","invite","go-studio","skip-1100","portrait"),
              List.of("go-print","tool","tool"),List.of("shift","tell"),List.of("shift","depart","wait"),
              List.of("shift","wait","wait","wait","wait","wait","wait","wait"))){
            assertThrows(IllegalArgumentException.class,()->Monday.replay(steps),steps.toString());
        }
    }
    @Test void worldIsStableAndResidentsMove(){
        var all=Neighborhood.localsAt(460,Set.of());
        assertEquals(20,all.size());
        assertNotEquals(all,Neighborhood.localsAt(1210,Set.of()));
        var steps=List.of("go-metro","passage","go-flower","sign","rack","shift","tell","depart");
        var a=Monday.replay(steps);
        run(5);
        assertEquals(a,Monday.replay(steps));
        assertTrue(a.options().isEmpty());
    }
    @Test void httpContract() throws Exception {
        var api=MockMvcBuilders.standaloneSetup(new ChapterController()).build();
        String url="/api/chapter/last-bus";
        api.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{\"actions\":[\"shift\",\"depart\"]}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.reel.shelter").value("meeting"));
        api.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{\"actions\":[\"depart\"]}"))
            .andExpect(status().isBadRequest());
    }
}
