package com.jjlu.whatif.simulation;

import java.util.List;
import static com.jjlu.whatif.simulation.LifeEngine.Action.*;

public record ChoicePoint(int month, String kind, String prompt, List<Option> options) {
    public record Option(String id, String label) {}

    static ChoicePoint offer(int month, LifeEngine.Decision decision, String challenge) {
        var action = decision.action();
        if (month == 2 || action == MEET) {
            return new ChoicePoint(month, "MEET",
                    "你看见一场与自己计划有关的公开交流活动。有人在找一起尝试的伙伴，你想怎么做？",
                    List.of(new Option("MEET","去聊聊，认识这位同伴"),
                            new Option("SKIP","这次不参加，先自己试"),
                            new Option("SOLO","这条时间线保持独行")));
        }
        if (action == ACCEPT || action == DECLINE) {
            return new ChoicePoint(month,"CHALLENGE","有机会" + challenge + "。要为这次尝试留出时间吗？",
                    List.of(new Option("ACCEPT","接下挑战，投入 2 点预算和 2 点精力"),
                            new Option("DECLINE","暂时婉拒，自己练习")));
        }
        if (action == TOGETHER) {
            return new ChoicePoint(month,"TEAM","之前认识的同伴想和你一起尝试。这次要一起做吗？",
                    List.of(new Option("TOGETHER","一起做，增进信任"),
                            new Option("SKIP","这次独立完成")));
        }
        return null;
    }

    LifeEngine.Decision resolve(String answer, LifeEngine.Decision original) {
        if ("AUTO".equals(answer)) {
            // 第 2 个月是固定的交流机会，人物可能更愿意独自练习。
            if (month == 2 && original.action() != MEET)
                return new LifeEngine.Decision(PRACTICE, 0, "人物选择先自己试，没有建立新的关系。");
            return original;
        }
        if (options.stream().noneMatch(option -> option.id().equals(answer)))
            throw new IllegalArgumentException("unavailable choice");
        return switch (answer) {
            case "MEET" -> new LifeEngine.Decision(MEET, 0, "你选择参加模拟交流活动，在这里认识了这位虚构同伴。");
            case "SOLO" -> new LifeEngine.Decision(PRACTICE, 0, "你选择保持独行，本条时间线不会新增同伴。");
            case "SKIP" -> new LifeEngine.Decision(PRACTICE, 0, "你选择这次先独立尝试。");
            case "TOGETHER" -> new LifeEngine.Decision(TOGETHER, original.cause(), "你选择和已有的同伴合作。");
            case "ACCEPT" -> new LifeEngine.Decision(ACCEPT, 0, "你决定承担投入，下个月揭晓结果。");
            case "DECLINE" -> new LifeEngine.Decision(DECLINE, 0, "你选择婉拒这次挑战，保留预算。");
            default -> throw new IllegalArgumentException("unknown answer");
        };
    }
}
