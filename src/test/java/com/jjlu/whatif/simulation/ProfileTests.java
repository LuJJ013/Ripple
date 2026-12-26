package com.jjlu.whatif.simulation;

import org.junit.jupiter.api.Test;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

class ProfileTests {
    @Test void backgroundDoesNotAssignGoals() {
        for (String description : new String[]{"我毕业二十年了", "我在读大三", "我在高中教书", "我做过编程"}) {
            assertEquals(Track.GENERAL, Track.forOrigin(new Origin("", description, "", "")));
        }
        assertEquals(Track.CAREER, Track.forOrigin(new Origin("45","大学毕业二十年","我想转行","")));
        assertEquals(Track.LEARNING, Track.forOrigin(new Origin("16","高二","想备考","")));
        assertEquals(Track.GENERAL, Track.forOrigin(new Origin("","上班","不想再编程","")));
        assertEquals(Track.PROJECT, Track.forOrigin(new Origin("64","以前弹钢琴","想做开源项目","")));
    }

    @Test void sameGoalAndSeedGiveSameActionsRegardlessOfAge() {
        var engine = new Simulation();
        var start = YearMonth.of(2026, 12);
        var teen = new Origin("16", "高中生", "想学钢琴", "");
        var adult = new Origin("46", "工作二十年了", "想学钢琴", "");
        var unknown = new Origin("", "", "想学钢琴", "");
        var a = engine.replay(new Simulation.Journey(teen,start,9),60);
        for (var other : new Origin[]{adult, unknown}) {
            assertEquals(a,engine.replay(new Simulation.Journey(other,start,9),60));
        }
    }

    @Test void preferencesAndMemoryAreSeparateForEachPerson() {
        var solo = new Habits(new Origin("","喜欢自己摸索","",""));
        var social = new Habits(new Origin("","喜欢和人讨论","",""));
        int original = solo.askThreshold();
        assertTrue(original < social.askThreshold());
        solo.remember(Simulation.Action.REPLY);
        assertTrue(solo.askThreshold() > original);
        assertEquals(72,social.askThreshold());
    }

    @Test void legacyProfileKeepsItsOriginalStory() {
        var engine = new Simulation();
        var run = new Simulation.Journey(new Origin("45","毕业二十年","想转行",""),YearMonth.of(2026,12),8);
        assertTrue(engine.legacy(run,12,1).events().get(0).text().contains("日程表"));
        assertTrue(engine.replay(run,12,1).events().get(0).text().contains("工作说明"));
    }
}
