package com.jjlu.whatif.simulation;

import java.util.EnumMap;

/** 将已经结算的事件写成文字。每条时间线独立计数，不消耗决策随机数。 */
final class LifeStory {
    private final Origin origin;
    private final String subject;
    private final String challenge;
    private final EnumMap<LifeEngine.Action,Integer> counts = new EnumMap<>(LifeEngine.Action.class);

    LifeStory(Origin origin) {
        this.origin = origin;
        String wish = origin.wish().isBlank() ? origin.question() : origin.wish();
        String shortWish = wish.codePointCount(0, wish.length()) > 30
                ? wish.substring(0, wish.offsetByCodePoints(0, 30)) + "…" : wish;
        subject = shortWish.isBlank() ? "最初的计划" : "「" + shortWish + "」";
        challenge = switch (Track.forOrigin(origin)) {
            case MUSIC -> "在小型交流会上弹一段自己练过的曲子";
            case PROJECT -> "把可运行的版本交给一位陌生人试用";
            case CAREER -> "用一周时间完成一份新方向的试做任务";
            case LEARNING, STUDY -> "在限定时间内独立完成一次测验";
            case GENERAL -> "在月底之前把计划里最难的那一步实际试一遍";
        };
    }

    String challenge() { return challenge; }

    String tell(LifeEngine.Action action, LifeState before, LifeState after, int month, Conditions conditions) {
        int count = counts.merge(action, 1, Integer::sum);
        if (conditions != null) {
            if (action == LifeEngine.Action.BEGIN)
                return "你写下「" + before.goal() + "」。按每周可用 " + conditions.weeklyHours()
                        + " 小时的安排，" + conditions.firstStep() + "。";
            if (month == 2 && conditions.job() && action == LifeEngine.Action.PRACTICE)
                return "你抽出一段时间，" + conditions.jobStep() + "。";
            if (action == LifeEngine.Action.MEET)
                return "在一场关于" + subject + "的公开交流活动中，你和另一位参与者聊了起来。散场时，你们决定保持联系。";
            if (action == LifeEngine.Action.REST && before.energy() >= 2)
                return "你没有往日程里再塞一件事，给自己留了一段不用赶进度的时间。";
            if (action == LifeEngine.Action.DECLINE)
                return "你评估了这次机会：" + challenge + "。最后决定暂时不接，把时间留给自己。";
        }
        return switch (action) {
            case BEGIN -> "你写下「" + before.goal() + "」。给未来的第一件事很小，先腾出一个下午，看看自己愿意从哪里开始。";
            case PRACTICE -> switch (count % 4) {
                case 1 -> "你把" + subject + "拆成几步，只挑了一步，关掉手机，自己试了一遍。";
                case 2 -> "上回卡住的地方，你换了个顺序再试。笔记边上多了几行更正。";
                case 3 -> "你翻到年初给自己定的方向：「" + before.goal() + "」。这个周末只做了和它有关的事。";
                default -> "你没翻笔记，从头走了一遍熟悉的步骤。最后，还有一处需要回头查。";
            };
            case MEET -> "一次聊到" + subject + "的交流中，有人说自己也在试。散场前，你们互留了联系方式。";
            case TOGETHER -> count == 1 ? "你翻出上次留下的联系方式。两个人约了个时间，把各自卡住的地方摊开来聊。"
                    : "这是你和同伴第 " + count + " 次一起尝试。这次你们互换了分工，各自从对方的角度做了一遍。";
            case FAMILY -> "你把日历上的一段时间留给家人。算上这次，你已经为这件事调整了 " + count + " 次安排。";
            case REST -> count % 2 == 0 ? "这次你提前把周末空了出来。等精力恢复，再回去处理那些没做完的事。"
                    : "原本排得很满的一周，被你划去了一半。搁下计划后，你有了几天不用赶进度的日子。";
            case SAVE -> "手里只剩 " + before.budget() + " 点预算。你暂停额外开支，把接下来能用的预算攒到了 " + after.budget() + " 点。";
            case ACCEPT -> "一个机会摆在你面前：" + challenge + "。你拿出 2 点预算，答应下个月交出结果。";
            case DECLINE -> "你有机会" + challenge + "。想了想，你决定先在自己熟悉的地方练一遍，暂时不接下来。";
            case SUCCESS -> "上个月答应的事做到了。这是你第 " + after.milestones() + " 次完成挑战。你把这次最有用的经验留在了笔记里。";
            case SETBACK -> "约定的日子到了，你没能完成上个月答应的事。你记下最费劲的环节，暂时放慢了脚步。";
            case REVIEW -> "第 " + month / 12 + " 年结束了。你重新读到" +
                    (origin.question().isBlank() ? subject : "「" + origin.question() + "」") +
                    "，想起这一路上完成的 " + after.milestones() + " 次挑战。下一阶段，你决定" + after.goal() + "。";
        };
    }
}
