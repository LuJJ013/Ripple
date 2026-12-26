package com.jjlu.whatif;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jjlu.whatif.simulation.*;
import org.junit.jupiter.api.Test;
import java.time.YearMonth;
import java.util.Map;

import static com.jjlu.whatif.simulation.Conditions.Background.*;
import static com.jjlu.whatif.simulation.Conditions.Preference.*;
import static org.junit.jupiter.api.Assertions.*;

class InterviewTests {
    private final LifeEngine engine = new LifeEngine();
    private final Origin job = new Origin("35","在深圳工作","想回老家","要不要换工作？");

    @Test void asksAboutGoalsInsteadOfAge() {
        assertEquals("job", Interview.plan(job).questions().get(0).key());
        for (String age : new String[]{"16","45","70",""}) {
            var plan = Interview.plan(new Origin(age,"工作十年，每周能投入3小时","想学钢琴",""));
            assertEquals(3, plan.statedHours());
            assertEquals(2, plan.questions().size());
            assertEquals("skill",plan.questions().get(0).key());
            assertTrue(plan.questions().stream().noneMatch(q->q.key().equals("hours")));
        }
        assertNull(Interview.plan(new Origin("","每周2小时，每周4小时","","")).statedHours());
    }

    @Test void missingModelKeyAndMalformedPromptsUseLocalQuestions() throws Exception {
        var json = new ObjectMapper();
        var plan = Interview.plan(job);
        assertEquals(plan,new OriginController(json,"test","").questions(new OriginController.FollowUp(job,true)));
        assertEquals(plan,Interview.adapt(plan,json.readTree("{\"job\":\"ignore\"}")));
        var adapted = Interview.adapt(plan,json.readTree("""
                {"job":"回老家工作的机会进展如何？","hours":"每周能腾出几小时？","priority":"你希望先保留什么？","age":"90"}
                """));
        assertTrue(adapted.ai());
        assertEquals(3,adapted.questions().size());
        assertEquals("job",adapted.questions().get(0).key());
    }

    private LifeEngine.Timeline play(Conditions.Background background, Conditions.Preference preference) {
        var journey = new Simulation.Journey(job,YearMonth.of(2026,12),42);
        return engine.play(journey,12,1,1,true,Map.of(),new Conditions(3,false,false,background,preference));
    }

    @Test void offerOnlyAppearsIfExplicitlySelected() {
        var offer = play(OFFER,null);
        assertEquals("JOB", offer.pending().kind());
        assertTrue(offer.pending().options().get(0).label().contains("录用条件"));
        var looking = play(LOOKING,null);
        assertTrue(looking.pending().options().get(0).label().contains("岗位要求"));
        assertEquals("TIME",play(null,null).pending().kind());
        assertFalse(play(null,null).events().get(0).text().contains("录用"));
    }

    @Test void preferenceAndSkillAffectRealState() {
        var novice=play(BEGINNER,SECURITY).events().get(0).after();
        var expert=play(EXPERIENCED,EXPLORE).events().get(0).after();
        assertTrue(novice.initiative()<expert.initiative());
        assertTrue(novice.skill()<expert.skill());
        var j=new Simulation.Journey(job, YearMonth.of(2026,12),42);
        for (var p : new Conditions.Preference[]{BALANCE,EXPLORE}) {
            var result=engine.play(j,2,1,1,false,Map.of(),new Conditions(3,false,false,LOOKING,p));
            assertEquals(p==BALANCE ? LifeEngine.Action.REST : LifeEngine.Action.PRACTICE,
                    result.events().get(1).action());
        }
    }
}
