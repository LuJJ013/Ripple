package com.jjlu.whatif.simulation;

import static com.jjlu.whatif.simulation.LifeEngine.Action.*;

/** 用户为本次情景选定的约束，不根据年龄或职业猜测家庭、收入或闲暇时间。 */
public record Conditions(Integer weeklyHours, Boolean allowCosts, Boolean allowContacts) {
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
