package com.jjlu.whatif.simulation;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Random;

import static com.jjlu.whatif.simulation.LifeEngine.Action.*;
import static com.jjlu.whatif.simulation.LifeState.Priority.*;

/** v3：每月的外部机会与个人选择分别处理，叙述层不改变结果。 */
public final class LifeEngine {
    public enum Action {
        BEGIN("开始尝试"), PRACTICE("独立练习"), MEET("结识同伴"), TOGETHER("共同尝试"),
        FAMILY("留时间给家人"), REST("休整"), SAVE("缩减开支"), SETBACK("计划受阻"),
        ACCEPT("接下挑战"), DECLINE("婉拒邀请"), SUCCESS("完成挑战"), REVIEW("调整方向");

        public final String title;
        Action(String title) { this.title = title; }
    }
    public record Event(int month, YearMonth date, Action action, String title, int causeMonth,
                        String reason, String text, LifeState after) {}
    public record Timeline(List<Event> events, int horizon, ChoicePoint pending, Map<Integer,String> answers) {}
    record Decision(Action action, int cause, String reason) {}
    record Opportunity(int encounter, int difficulty) {
        static Opportunity at(long seed, int month) {
            var random = new Random(seed ^ (month * 0x9E3779B97F4A7C15L));
            return new Opportunity(random.nextInt(100), random.nextInt(100));
        }
    }

    public Timeline replay(Simulation.Journey journey, int through, int years) {
        return play(journey, through, years, through + 1, false, Map.of());
    }

    public Timeline play(Simulation.Journey journey, int through, int years, int interactiveFrom,
                         boolean manual, Map<Integer,String> answers) {
        return play(journey, through, years, interactiveFrom, manual, answers, null);
    }

    public Timeline play(Simulation.Journey journey, int through, int years, int interactiveFrom,
                         boolean manual, Map<Integer,String> answers, Conditions conditions) {
        if (interactiveFrom < 1 || interactiveFrom > through + 1 || answers.size() > through)
            throw new IllegalArgumentException("invalid choice window");
        var resolved = new LinkedHashMap<Integer,String>();
        ChoicePoint pending = null;
        boolean solo = false;
        int nextMeeting = 2, nextOffer = 2;
        if (years < 1 || years > Simulation.MAX_YEARS || through < 1 || through > years * 12) {
            throw new IllegalArgumentException("month");
        }
        var events = new ArrayList<Event>();
        var state = LifeState.initial(journey.origin());
        boolean familyGoal = state.priority() == CONNECTION;
        if (interactiveFrom == 1) state = state.personalize(conditions);
        var story = new LifeStory(journey.origin());
        Action previous = null;
        for (int month = 1; month <= through; month++) {
            var opportunity = Opportunity.at(journey.seed(), month);
            var choice = decide(state, month, previous, opportunity, familyGoal);
            if (month >= interactiveFrom) {
                if (conditions != null && conditions.preference() == Conditions.Preference.BALANCE
                        && state.energy() == 2 && (choice.action() == PRACTICE || choice.action() == ACCEPT
                        || choice.action() == DECLINE || choice.action() == TOGETHER || choice.action() == MEET)) {
                    choice = new Decision(REST, month - 1, "你希望保留休息时间，这个月提前收一收。");
                }
                if (conditions != null && choice.action() == MEET && opportunity.encounter() >= state.openness()) {
                    choice = new Decision(PRACTICE, 0, "这段时间没有合适的交流机会，继续自己的安排。");
                }
                if (choice.action() == MEET && (solo || month < nextMeeting)) {
                    choice = new Decision(PRACTICE, 0, "按你的安排，这段时间继续独立尝试。");
                }
                if (month < nextOffer && (choice.action() == ACCEPT || choice.action() == DECLINE
                        || choice.action() == TOGETHER)) {
                    choice = new Decision(PRACTICE, 0, "这段时间先消化上次的经验，独自练习。");
                }
                var point = ChoicePoint.offer(month, choice, story.challenge(), conditions, nextOffer);
                if (conditions != null) choice = conditions.constrain(choice);
                if (point != null && point.kind().equals("JOB")) {
                    choice = conditions.preference() == Conditions.Preference.BALANCE
                            ? new Decision(REST, 1, "你更重视生活平衡，决定暂缓。")
                            : new Decision(PRACTICE, 1, "先核实已有信息，再决定是否改变现状。");
                }
                if (point != null) {
                    String answer = answers.get(month);
                    if (answer == null && manual) {
                        pending = point;
                        break;
                    }
                    if (answer == null) answer = "AUTO";
                    choice = point.resolve(answer, choice);
                    resolved.put(month, answer);
                    if (answer.equals("SOLO")) solo = true;
                    if (point.kind().equals("MEET")) nextMeeting = month + 12;
                    else nextOffer = month + 4;
                }
            }
            var next = apply(state, month, choice.action(), familyGoal);
            events.add(new Event(month, journey.start().plusMonths(month), choice.action(),
                    choice.action().title, choice.cause(), choice.reason(),
                    story.tell(choice.action(), state, next, month, month >= interactiveFrom ? conditions : null), next));
            previous = choice.action();
            state = next;
        }
        if (!resolved.entrySet().containsAll(answers.entrySet()))
            throw new IllegalArgumentException("answer without a matching choice");
        return new Timeline(List.copyOf(events), years * 12, pending, Map.copyOf(resolved));
    }

    Decision decide(LifeState s, int month, Action previous, Opportunity chance, boolean familyGoal) {
        if (month == 1) return new Decision(BEGIN, 0, "从你写下的目标出发，先试一次。");
        if (previous == ACCEPT) {
            int readiness = Math.min(90, 35 + s.skill() / 2 + s.trust() / 4);
            return new Decision(chance.difficulty() < readiness ? SUCCESS : SETBACK, month - 1,
                    "上月接下的挑战有了结果。熟练度与同伴支持会影响结果，也有偶然因素。");
        }
        if (month % 12 == 0) {
            int cause = Math.max(s.last(SUCCESS), s.last(SETBACK));
            return new Decision(REVIEW, cause, "又过了一年。根据可用精力、预算和最近的经历重新安排目标。");
        }
        if (s.energy() < 2) return new Decision(REST, month - 1, "剩余精力不足，先停下来恢复。");
        if (s.budget() < 2) return new Decision(SAVE, month - 1, "手头的模拟预算不足，先给下次尝试留出余量。");
        if (familyGoal && month - s.last(FAMILY) >= (s.priority() == CONNECTION ? 3 : 5)) {
            return new Decision(FAMILY, s.last(FAMILY), "起点里写了陪伴家人的心愿，这次把时间留给他们。");
        }
        int roll = chance.encounter();
        if (s.trust() == 0 && (roll < s.openness() || month == 6)) {
            return new Decision(MEET, 1, "在尝试的过程中，遇到一个也对这件事感兴趣的人。");
        }
        if (s.trust() > 0 && previous != TOGETHER && roll < s.openness() / 2 + (s.priority() == CONNECTION ? 10 : 0)) {
            return new Decision(TOGETHER, Math.max(s.last(MEET), s.last(TOGETHER)),
                    "曾经的交流让你愿意再和同伴试一回。");
        }
        // 留出次月处理结果，避免任何一个可选年度的最后一天悬而未决。
        if (roll >= 55 && month % 12 != 11 && previous != DECLINE && s.skill() >= 4) {
            int setback = s.last(SETBACK);
            boolean recent = setback > s.last(SUCCESS) && month - setback <= 4;
            int tolerance = s.initiative() + Math.min(20, s.skill() / 3) + s.trust() / 5
                    - (s.priority() == STABILITY ? 12 : 0) - (recent ? 30 : 0);
            int cause = recent ? setback : s.last(SUCCESS);
            if (chance.difficulty() / 2 + 15 > tolerance) {
                return new Decision(DECLINE, cause, recent ? "上次受挫还记得很清楚，你决定暂缓。"
                        : "这次要投入的时间和精力，超过了你愿意承担的范围。");
            }
            return new Decision(ACCEPT, cause, recent ? "虽然刚经历挫折，积累的经验仍让你愿意再试。"
                    : cause > 0 ? "上一次完成挑战的经验，让你愿意继续尝试。"
                    : "目前的精力和预算允许你试一次。");
        }
        return new Decision(PRACTICE, s.last(REVIEW), "还有精力，把计划缩小到一件能独立完成的事。");
    }

    LifeState apply(LifeState s, int month, Action action, boolean familyGoal) {
        int energy=s.energy(), budget=s.budget(), skill=s.skill(), initiative=s.initiative();
        int openness=s.openness(), trust=s.trust(), family=s.familyTime(), wins=s.milestones();
        var priority=s.priority();
        String goal=s.goal();
        var memories=new ArrayList<>(s.memories());
        switch (action) {
            case BEGIN, PRACTICE -> { energy--; skill+=2; }
            case MEET -> { energy--; trust=10; openness+=3; }
            case TOGETHER -> { energy--; trust+=7; openness+=2; skill+=3; }
            case FAMILY -> { family++; energy++; priority=CONNECTION; }
            case REST -> energy+=5;
            case SAVE -> { energy--; budget+=4; priority=STABILITY; }
            case ACCEPT -> { energy-=2; budget-=2; }
            case DECLINE -> { energy++; skill++; }
            case SUCCESS -> { wins++; skill+=4; initiative+=6; priority=GROWTH; }
            case SETBACK -> { initiative-=7; skill++; priority=STABILITY; }
            case REVIEW -> {
                boolean recovering = budget < 2 || energy < 2 || s.last(SETBACK) > s.last(SUCCESS);
                priority = recovering ? STABILITY : familyGoal || trust >= 60 ? CONNECTION : GROWTH;
                goal = switch (priority) {
                    case STABILITY -> "把计划缩小到能长期维持的程度";
                    case CONNECTION -> familyGoal ? "给家人留出固定的时间" : "和同伴一起完成下一步";
                    case GROWTH -> wins > 0 ? "尝试独立完成更难的一步" : "把练习变成一次实际尝试";
                };
            }
        }
        if (action == BEGIN || action == SUCCESS || action == SETBACK || action == MEET ||
                action == REVIEW || action == TOGETHER || action == FAMILY) {
            memories.add(new LifeState.Memory(month, action, action.title));
        }
        return new LifeState(Math.min(6, energy), budget, Math.min(100, skill),
                Math.max(20, Math.min(85, initiative)), Math.min(85, openness), Math.min(100, trust),
                family, wins, priority, goal, action.title, memories);
    }
}
