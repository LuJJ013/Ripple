package com.jjlu.whatif.simulation;

import java.util.List;
import java.util.Arrays;

/** 每月结算后的独立快照。预算是虚构的可支配点数，不代表玩家的真实收入。 */
public record LifeState(int energy, int budget, int skill, int initiative, int openness,
                        int trust, int familyTime, int milestones, Priority priority,
                        String goal, String situation, List<Memory> memories) {
    public enum Priority { GROWTH, STABILITY, CONNECTION }
    public record Memory(int month, LifeEngine.Action action, String title) {}

    public LifeState {
        memories = List.copyOf(memories);
    }

    static LifeState initial(Origin origin) {
        String traits = origin.present() + "，" + origin.wish();
        int openness = new Habits(origin).askThreshold() - 2;
        boolean careful = traits.matches("(?s).*(求稳|稳妥|谨慎|不喜欢冒险).*");
        boolean daring = traits.matches("(?s).*(喜欢冒险|愿意尝试|敢于尝试).*");
        boolean family = Arrays.stream(traits.split("[，,。；;！!\\n]"))
                .filter(part -> !part.matches(".*(不想|拒绝|不愿|不打算|不再|不用).*"))
                .anyMatch(part -> part.matches(".*(陪伴|陪|照顾)(家人|父母|孩子).*"));
        Priority priority = family ? Priority.CONNECTION : careful ? Priority.STABILITY : Priority.GROWTH;
        String goal = origin.wish().isBlank() ? origin.question() : origin.wish();
        if (goal.isBlank()) goal = "找到一件自己愿意长期投入的事";
        return new LifeState(6, 5, 0, careful == daring ? 50 : careful ? 30 : 70,
                openness, 0, 0, 0, priority, goal, "准备尝试", List.of());
    }

    LifeState personalize(Conditions c) {
        if (c == null || (c.background() == null && c.preference() == null)) return this;
        int experience = c.background() == Conditions.Background.EXPERIENCED ? 18
                : c.background() == Conditions.Background.PRACTISED ? 6 : skill;
        int drive = c.preference() == null ? initiative : switch (c.preference()) {
            case SECURITY -> 30;
            case EXPLORE -> 70;
            case BALANCE -> 45;
        };
        Priority focus = c.preference() == null ? priority
                : c.preference() == Conditions.Preference.EXPLORE ? Priority.GROWTH : Priority.STABILITY;
        return new LifeState(energy,budget,experience,drive,openness,trust,familyTime,milestones,
                focus,goal,situation,memories);
    }

    int last(LifeEngine.Action action) {
        for (int i = memories.size() - 1; i >= 0; i--) {
            if (memories.get(i).action() == action) return memories.get(i).month();
        }
        return 0;
    }
}
