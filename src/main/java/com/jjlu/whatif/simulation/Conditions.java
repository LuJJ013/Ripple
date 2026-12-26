package com.jjlu.whatif.simulation;

import static com.jjlu.whatif.simulation.LifeEngine.Action.*;

/** 用户为本次情景选定的约束，不根据年龄或职业猜测家庭、收入或闲暇时间。 */
public record Conditions(Integer weeklyHours, Boolean allowCosts, Boolean allowContacts,
                         Background background, Preference preference) {
    public enum Background { LOOKING, TALKING, OFFER, BEGINNER, PRACTISED, EXPERIENCED }
    public enum Preference { SECURITY, EXPLORE, BALANCE }

    public Conditions(Integer weeklyHours, Boolean allowCosts, Boolean allowContacts) {
        this(weeklyHours, allowCosts, allowContacts, null, null);
    }

    boolean job() {
        return background == Background.LOOKING || background == Background.TALKING || background == Background.OFFER;
    }

    String jobStep() {
        return switch (background) {
            case LOOKING -> "对照一条岗位要求，整理一份能说明能力的材料";
            case TALKING -> "针对正在沟通的岗位，准备三个需要核实的问题";
            case OFFER -> "把录用条件和原来的安排放在一起，逐项核算通勤与可用时间";
            default -> throw new IllegalStateException("not a job scenario");
        };
    }

    String firstStep() {
        if (background == null) return "先从一件能在一小时内做完的事开始";
        return switch (background) {
            case LOOKING -> "你先翻看公开招聘信息，记下一个值得核实的岗位要求";
            case TALKING -> "你把下一次沟通最想问清的事写了下来，还没有把它当成录用承诺";
            case OFFER -> "你重新读了一遍手上的录用条件，把没写清楚的地方圈了出来";
            case BEGINNER -> "你从最基础的小练习开始，记下哪里最费力";
            case PRACTISED -> "你重新做了一次最熟悉的练习，找出值得改进的环节";
            case EXPERIENCED -> "你跳过入门步骤，挑了一件以前不太有把握的事试手";
        };
    }

    public Conditions {
        if (weeklyHours == null || weeklyHours < 1 || weeklyHours > 40 ||
                allowCosts == null || allowContacts == null) {
            throw new IllegalArgumentException("invalid conditions");
        }
    }

    boolean limited() {
        return weeklyHours < 4 || !allowCosts;
    }

    LifeEngine.Decision constrain(LifeEngine.Decision proposal) {
        var action = proposal.action();
        if (action == MEET && !allowContacts) {
            return new LifeEngine.Decision(PRACTICE, 0, "这段时间不拓展社交，自己安排练习。");
        }
        if ((action == ACCEPT || action == DECLINE) && limited()) {
            return new LifeEngine.Decision(PRACTICE, 0, weeklyHours < 4
                    ? "这次机会每周需要 4 小时，超过可用时间，改为短练习。"
                    : "这次机会需要额外支出，按原计划改用免费资源。");
        }
        return proposal;
    }
}
