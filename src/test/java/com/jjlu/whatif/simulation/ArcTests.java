package com.jjlu.whatif.simulation;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static com.jjlu.whatif.simulation.Conditions.Background.*;
import static com.jjlu.whatif.simulation.Scenario.*;
import static org.junit.jupiter.api.Assertions.*;

class ArcTests {
    private final Conditions rules = new Conditions(6, false, false);

    private static Conditions background(Conditions.Background b) {
        return new Conditions(6, false, false, b, null);
    }

    @Test void confirmedExperienceAppliesToTheMatchingRoute() {
        var search = new Arc(WORK, background(LOOKING), 2);
        var interview = new Arc(WORK, background(TALKING), 2);
        var offer = new Arc(WORK, background(OFFER), 2);
        assertTrue(search.phase().contains("投递"));
        assertTrue(interview.opportunity().contains("面试"));
        assertTrue(offer.opportunity().contains("试岗"));
        assertTrue(offer.initialPreparation() > interview.initialPreparation());
        assertTrue(interview.initialPreparation() > search.initialPreparation());
        assertEquals(0, new Arc(STUDY, background(OFFER), 2).initialPreparation());
        assertEquals(0, new Arc(WORK, background(EXPERIENCED), 2).initialPreparation());
        assertTrue(new Arc(MUSIC, background(EXPERIENCED), 2).initialPreparation()
                > new Arc(MUSIC, background(BEGINNER), 2).initialPreparation());
    }

    @Test void anInterviewCanFallThroughAndTheNextApplicationKeepsFeedback() {
        var job = new Arc(WORK, rules, 2);
        assertEquals("", job.memory());
        assertTrue(job.canAttempt(5));
        assertTrue(job.settle(true, 6).contains("面试"));
        assertEquals(6, job.memoryMonth());
        assertTrue(job.phase().contains("面试"));
        int experience = job.experience();
        job.settle(false, 9);
        assertTrue(job.phase().contains("投递"));
        assertTrue(job.memory().contains("面试"));
        assertEquals(9, job.memoryMonth());
        assertTrue(job.experience() > experience);
        assertFalse(job.canAttempt(10));
        assertThrows(IllegalArgumentException.class, () -> job.settle(true, 9));
    }

    @Test void studyHasSeparateRegistrationExamAndInterviewWindows() {
        var study = new Arc(STUDY, rules, 2);
        assertFalse(study.canAttempt(3));
        assertTrue(study.canAttempt(5));
        assertTrue(study.nextWindow(5,true).contains("第 5 个月"));
        assertTrue(study.window(5).contains("报名"));
        assertFalse(study.canAttempt(8));
        assertTrue(study.window(8).contains("第 16 个月"));
        assertEquals(0, study.memoryMonth()); // 查阅将来窗口不会改变状态
        study.settle(true, 6);
        assertTrue(study.canAttempt(8));
        assertTrue(study.opportunity().contains("考试"));
        study.settle(true, 9);
        assertTrue(study.phase().contains("复试"));
        assertTrue(study.canAttempt(14));
        study.settle(false, 15);
        assertTrue(study.phase().contains("报名"));
        assertFalse(study.canAttempt(16));
        assertTrue(study.canAttempt(17));
    }

    @Test void sameExternalConditionsLeadToDifferentDecisionsAndProgress() {
        var study = new Arc(STUDY, rules, 2);
        var work = new Arc(WORK, rules, 2);
        assertNotEquals(study.difficulty(7), work.difficulty(7));
        assertFalse(study.canAttempt(8));
        assertTrue(work.canAttempt(8));
        study.settle(true, 6);
        work.settle(true, 6);
        assertNotEquals(study.phase(), work.phase());
        var previousMemory = study.memory();
        work.settle(true, 9);
        work.settle(true, 11);
        assertEquals(6, study.memoryMonth());
        assertEquals(previousMemory, study.memory());
        assertTrue(study.phase().contains("考试"));
        assertTrue(work.phase().contains("岗位"));
    }

    @Test void everySceneCanContinueForTenYearsWithoutRevertingToTheOpening() {
        Set<String> firstGoals = new HashSet<>();
        for (Scenario scene : Scenario.values()) {
            var arc = new Arc(scene, rules, 2);
            assertTrue(firstGoals.add(arc.goal()));
            Set<String> phases = new HashSet<>();
            int count = 0;
            for (int m = 5; m <= 120; m++) {
                assertFalse(arc.window(m).isBlank());
                assertFalse(arc.task(m).isBlank());
                if (m % 12 == 0 || m % 12 == 11) assertFalse(arc.canAttempt(m));
                if (!arc.canAttempt(m)) continue;
                phases.add(arc.phase());
                assertTrue(arc.difficulty(3) >= 3 && arc.difficulty(11) <= 11);
                assertFalse(arc.settle(true, m + 1).isBlank());
                count++;
                assertTrue(arc.experience() >= 0 && arc.experience() <= 3);
                assertEquals(m + 1, arc.memoryMonth());
                m += 2;
            }
            assertTrue(phases.size() >= 4 && count > 10, scene.name());
            assertFalse(firstGoals.contains(arc.goal()));
        }
    }
}
