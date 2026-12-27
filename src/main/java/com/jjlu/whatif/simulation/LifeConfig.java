package com.jjlu.whatif.simulation;

// 空值表示未知。只在收支和起始余额都齐全时计算月末余额。
public record LifeConfig(Scenario a, Scenario b, Integer savings, Integer income, Integer expenses,
                         Integer commute, Boolean family, Integer reserveHours, Integer extraA, Integer extraB,
                         boolean trial) {
    public LifeConfig(Scenario a, Scenario b, Integer savings, Integer income, Integer expenses,
                      Integer commute, Boolean family, Integer reserveHours, Integer extraA, Integer extraB) {
        this(a,b,savings,income,expenses,commute,family,reserveHours,extraA,extraB,false);
    }

    LifeConfig withTrial() {
        return new LifeConfig(a,b,savings,income,expenses,commute,family,reserveHours,extraA,extraB,true);
    }

    public LifeConfig {
        if (a == null || b == null) throw new IllegalArgumentException("scenario required");
        for (Integer amount : new Integer[]{savings,income,expenses,extraA,extraB}) check(amount,10_000_000);
        check(commute,40);
        check(reserveHours,40);
    }

    private static void check(Integer value,int max) {
        if (value!=null && (value<0 || value>max)) throw new IllegalArgumentException("outside simulation range");
    }

    static int n(Integer optional) { return optional==null?0:optional; }
}
