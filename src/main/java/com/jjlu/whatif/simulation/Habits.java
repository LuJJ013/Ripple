package com.jjlu.whatif.simulation;

/** 仅在一次重放内部存在。偏好来自自述，经历来自这个人的历史事件。 */
final class Habits {
    private final int base;
    private int replies;
    private int delays;

    Habits(Origin origin) {
        String description = origin.present() + "，" + origin.wish();
        boolean solo = description.matches("(?s).*(喜欢自己摸索|习惯独立完成|更愿意自己试).*");
        boolean social = description.matches("(?s).*(喜欢和人讨论|喜欢请教|喜欢团队合作).*");
        base = solo == social ? 52 : solo ? 32 : 72;
    }

    int askThreshold() {
        return Math.min(85, base + 3 * replies + 4 * delays);
    }

    void remember(Simulation.Action action) {
        switch (action) {
            case REPLY -> replies = Math.min(4, replies + 1);
            case DELAY -> delays = Math.min(3, delays + 1);
            case PRACTICE -> delays = Math.max(0, delays - 1);
            default -> { }
        }
    }
}
