package com.jjlu.whatif.simulation;

import java.time.YearMonth;
import java.util.List;
import java.util.Random;

/** 只依赖 JDK。每次从起点重放到目标月份，不读系统时间，不持有用户状态。 */
public final class Simulation {
    public static final int DEFAULT_YEARS = 5;
    public static final int MAX_YEARS = 10;

    public record Journey(Origin origin, YearMonth start, long seed) {}
    public record State(int energy, int progress, int lastActionMonth, boolean waitingForReply) {
        static State initial() { return new State(3, 0, 0, false); }
    }
    public enum Action { BEGIN, PRACTICE, ASK, REPLY, DELAY, REST, MILESTONE, REFLECT }
    public record Event(int month, YearMonth date, Action action, int causeMonth, String text, State after) {}
    public record Timeline(List<Event> events, int horizon) {}

    public Timeline replay(Journey journey, int through) {
        return replay(journey, through, DEFAULT_YEARS);
    }

    public Timeline replay(Journey journey, int through, int years) {
        return simulate(journey, through, years, Track.forOrigin(journey.origin()), false);
    }

    public Timeline legacy(Journey journey, int through, int years) {
        return simulate(journey, through, years, Track.legacy(journey.origin()), true);
    }

    private Timeline simulate(Journey journey, int through, int years, Track track, boolean legacy) {
        if (years < 1 || years > MAX_YEARS || through < 1 || through > years * 12) throw new IllegalArgumentException("month");
        var events = new java.util.ArrayList<Event>();
        var state = State.initial();
        var habits = new Habits(journey.origin());

        for (int month = 1; month <= through; month++) {
            // 每个月独立取样，后续增加某一月的决策不会消耗未来月份的随机数。
            int chance = new Random(journey.seed() ^ (month * 0x9E3779B97F4A7C15L)).nextInt(100);
            Action action = choose(state, month, chance, legacy ? 52 : habits.askThreshold());
            var next = apply(state, month, action);
            int cause = switch (action) {
                case BEGIN, DELAY -> 0;
                case REPLY, REST -> month - 1;
                default -> state.lastActionMonth();
            };
            events.add(new Event(month, journey.start().plusMonths(month), action, cause,
                    track.describe(action, journey.origin(), state, month), next));
            habits.remember(action);
            state = next;
        }
        return new Timeline(List.copyOf(events), years * 12);
    }

    private Action choose(State state, int month, int chance, int askThreshold) {
        if (month == 1) return Action.BEGIN;
        if (state.waitingForReply()) return Action.REPLY;
        if (state.energy() == 0) return Action.REST;
        if (state.progress() == 3) return Action.MILESTONE;
        if (state.progress() == 6) return Action.REFLECT;
        if (chance < 20 && state.lastActionMonth() == month - 1) return Action.DELAY;
        // 年末不发起跨年的请求。延长观察窗口时不改变已经发生的事件。
        if (chance < askThreshold && month % 12 != 0) return Action.ASK;
        return Action.PRACTICE;
    }

    private State apply(State s, int month, Action action) {
        return switch (action) {
            case REST -> new State(3, s.progress(), s.lastActionMonth(), false);
            case DELAY -> new State(Math.max(0, s.energy() - 1), s.progress(), s.lastActionMonth(), false);
            case ASK -> new State(s.energy() - 1, s.progress(), month, true);
            case REPLY -> new State(s.energy(), s.progress() + 1, month, false);
            default -> new State(s.energy() - 1, s.progress() + 1, month, false);
        };
    }
}
