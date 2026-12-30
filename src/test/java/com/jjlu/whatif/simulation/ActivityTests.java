package com.jjlu.whatif.simulation;

import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static com.jjlu.whatif.simulation.Scenario.*;
import static org.junit.jupiter.api.Assertions.*;

class ActivityTests {
    private static final Conditions RULES = new Conditions(6, false, false);
    private static final LifeConfig LIFE = new LifeConfig(GENERAL, GENERAL, null, null, null, null, null, null, null, null);

    private Origin origin(String wish) { return new Origin("", "", wish, ""); }

    private PathEngine.Result run(String wish, Directions routes, Map<Integer,String> answers, int months) {
        var journey = new Simulation.Journey(origin(wish), YearMonth.of(2026, 12), 42);
        var plan = new PathEngine.Plan(GENERAL, RULES, answers, Map.of(), Map.of(), routes, LIFE);
        return new PathEngine().play(journey, plan, months, 10, false);
    }

    @Test void interestsReferToRealActionsAtEveryStage() {
        var topics = Map.of("学习画画", Activity.PAINT, "去跑步", Activity.RUN, "重新学吉他", Activity.GUITAR, "写小说", Activity.WRITE,
                "留在原来的地方", Activity.NEARBY, "开一家咖啡馆", Activity.CAFE, "想休息", Activity.PAUSE);
        topics.forEach((wish,topic)->{
            assertEquals(GENERAL, suggest(origin(wish)));
            var initial = run(wish, null, Map.of(2, "DO"), 2);
            assertTrue(initial.events().get(0).text().contains(topic.opening));
            assertTrue(initial.events().get(1).text().contains(topic.direct));
            assertEquals(topic.plan, initial.events().get(1).decision().options().get(1).label());
            var arc = new Arc(GENERAL, RULES, 1, wish);
            assertEquals(4, topic.chapters.size());
            int month = 3;
            for (var chapter : topic.chapters) {
                assertEquals(chapter.goal(), arc.goal());
                assertEquals(chapter.attempt(), arc.opportunity());
                assertTrue(arc.settle(false, month++).contains(chapter.setback()));
                assertEquals(chapter.name(), arc.phase());
                assertTrue(arc.settle(true, month++).contains(chapter.success()));
            }
        });
    }

    @Test void theActiveDirectionOwnsItsSubjectAndProgress() {
        var choices = Directions.suggest(GENERAL, origin(""));
        var routes = new Directions(
                new Directions.Route("去跑步", choices.a().pace(), choices.a().tasks(), choices.a().goals()),
                new Directions.Route("学画画", choices.b().pace(), choices.b().tasks(), choices.b().goals()));
        var wishes = "学画画，还是去跑步？";
        var first = run(wishes, routes, Map.of(2,"A"), 12);
        var other = run(wishes, routes, Map.of(2,"B"), 12);
        assertEquals("迈出第一步", first.events().get(1).after().life().phase());
        assertEquals("第一张小画", other.events().get(1).after().life().phase());
        assertTrue(first.events().stream().anyMatch(e->e.text().contains("跑道") || e.text().contains("弯道")));
        assertTrue(other.events().stream().anyMatch(e->e.text().contains("叶") || e.text().contains("颜色")));
        var switched = run(wishes, routes, Map.of(2,"A",13,"B"), 24);
        assertEquals(first.events(), switched.events().subList(0,12));
        assertEquals("第一张小画", switched.events().get(12).after().life().phase());
        assertEquals(switched, run(wishes, routes, switched.answers(), 24));
    }

    @Test void replayTimingAndResourcesRemainCompatibleAcrossTenYears() {
        var plain = run("试件新鲜事", null, Map.of(), 120);
        for (String wish : List.of("想画画", "去跑步", "学吉他", "写作", "留下来", "开一家咖啡馆", "休整")) {
            var replay = run(wish, null, plain.answers(), 120);
            assertEquals(plain.answers(), replay.answers());
            for (int i = 0; i < 120; i++) {
                var a=plain.events().get(i);
                var b=replay.events().get(i);
                assertEquals(a.action(), b.action());
                assertEquals(a.selected(), b.selected());
                assertEquals(a.after().hoursSpent(), b.after().hoursSpent());
                assertEquals(a.after().energy(), b.after().energy());
                assertEquals(a.after().preparation(), b.after().preparation());
                assertEquals(a.after().life().stress(), b.after().life().stress());
            }
        }
    }

    @Test void avoidsGuessingARejectedOrAmbiguousSubject() {
        for (String subject : List.of("我不想画画", "学画还是写作", "吉他或者跑步", "跑步，写作", "没想好"))
            assertNull(Activity.identify(subject));
        assertEquals(Activity.WRITE,Activity.identify("不再练吉他，想写小说"));
        assertEquals(STUDY,suggest(origin("我想参加美术高考")));
        assertEquals(MOVE,suggest(origin("搬去海边")));
        assertEquals(PROJECT,suggest(origin("我想做一个跑步软件项目")));
        assertEquals("备考与报名", new Arc(STUDY,RULES,1,"学画画").phase());
    }
}
