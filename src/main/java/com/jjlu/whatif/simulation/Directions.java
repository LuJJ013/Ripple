package com.jjlu.whatif.simulation;

import java.util.List;
import java.util.stream.Stream;

/**
 * 开始前确认的两个方向。每边有一个投入方式和三个可以检验的阶段。
 * 只接收活动内容，不能从文字指定结算结果、人物关系或时间。
 */
public record Directions(Route a, Route b) {
    public enum Pace { FOCUSED, FLEXIBLE }

    public record Route(String name, Pace pace, List<String> tasks, List<String> goals) {
        public Route {
            if (!valid(name, 32) || pace == null || tasks == null || goals == null ||
                    tasks.size()!=3 || goals.size()!=3 ||
                    Stream.concat(tasks.stream(),goals.stream()).anyMatch(v->!valid(v,64)))
                throw new IllegalArgumentException("incomplete direction");
            name=name.strip();
            tasks=tasks.stream().map(String::strip).toList();
            goals=goals.stream().map(String::strip).toList();
        }

        private static boolean valid(String value,int length) {
            return value!=null && !value.isBlank() && value.length()<=length &&
                    value.chars().noneMatch(Character::isISOControl);
        }

        boolean focused() { return pace == Pace.FOCUSED; }
        String tradeoff() {
            return focused() ? "集中投入，准备更快，精力消耗也更快" : "分散投入，每月用时更少，留出更多空档";
        }

        String target(int stage) {
            if (stage < goals.size()) return goals.get(stage);
            String review = switch ((stage - goals.size()) % 4) {
                case 0 -> "在忙碌的一周里维持";
                case 1 -> "试着减少时间投入，仍然做到";
                case 2 -> "遇到日程变化后再次做到";
                default -> "隔一段时间重新检验";
            };
            return review + "「" + goals.get(2) + "」" + (stage>=7?"（第 "+(stage-3)+" 次复验）":"");
        }
    }

    public Directions {
        if (a==null || b==null || a.name().equals(b.name())) throw new IllegalArgumentException("need two directions");
    }

    private static Route focused(String name, String task1,String task2,String task3,String goal1,String goal2,String goal3) {
        return new Route(name, Pace.FOCUSED, List.of(task1,task2,task3), List.of(goal1,goal2,goal3));
    }
    private static Route flexible(String name,String task1,String task2,String task3,String goal1,String goal2,String goal3) {
        return new Route(name, Pace.FLEXIBLE,List.of(task1,task2,task3),List.of(goal1,goal2,goal3));
    }

    public static Directions suggest(Scenario scene, Origin origin) {
        String focus=origin.wish()+" "+origin.question();
        boolean home=focus.matches("(?s).*(回乡|老家|家乡).*");
        var work=focused(home?"回家乡找工作":"转向新的工作方向",
                home?"筛选家乡的岗位，标出通勤和作息":"挑一个新方向中常见的任务试做",
                "准备一份能说明经验的作品样本", "按新岗位作息试排一天的生活",
                "完成一轮岗位申请准备", "用模拟面试检验作品样本", "按新工作的时间表过完一周");
        var study=focused(focus.contains("考研")?"集中准备考研":"按考试节奏学习",
                "按限时要求完成一组题", "复盘错题，找出少掌握的知识点", "在固定时段闭卷自测",
                "完整复习一个单元", "做完一套限时模拟卷", "连续两周按备考日程完成练习");
        if ((scene==Scenario.WORK || scene==Scenario.STUDY) &&
                focus.matches("(?s).*(考研|读研|升学).*") && focus.matches("(?s).*(工作|就业|求职).*"))
            return new Directions(study,new Route(home?"回家乡找工作":"从求职开始",Pace.FLEXIBLE,
                    work.tasks(),work.goals()));
        return switch (scene) {
            case WORK -> new Directions(work,flexible(home?"留在原地，调整生活节奏":"暂不换方向，改善原有安排",
                    "记录一周里最影响休息的安排","合并可以一起做的零散事务","试着给晚间留出固定空档",
                    "整理出更省时的一周安排","稳定留住两个晚上","在不改变主要安排的情况下保留个人时间"));
            case STUDY -> new Directions(study,flexible("放慢进度，先补基础","只挑一个概念重新理解","给常见错误做分类","合上资料复述关键步骤",
                    "梳理出一张知识地图","把一道难题讲清楚","每周保留一次短自测"));
            case MOVE -> new Directions(focused("尝试在新地方生活","查一条普通工作日的出行路线","核对生活设施和每月开销","照新地点的时间表安排作息",
                    "做出一份可撤回的试住计划","在模拟日程里适应新的通勤","按新地方的节奏过完一周"),
                    flexible("留在原地，换一种过法","重新规划常走的一条路","找一个附近的公共活动空间","挪出一段可自由支配的周末时间",
                            "试出一个更轻松的日常路线","建立一个新的周末习惯","在原来的地方维持新的作息"));
            case MUSIC -> new Directions(focused("练成一首完整的曲子","拆开最难的乐句慢练","把前后两段连起来","给自己录一遍全曲",
                    "顺畅弹完第一段","连贯地合起双手","录下一遍完整演奏"),
                    flexible("把弹琴当成日常放松","挑一段喜欢的旋律摸索","换一种节奏随手弹几句","留十分钟自由练习",
                            "找到一段愿意反复弹的旋律","形成短时间练琴的习惯","忙的时候也能保留每周一次的练习"));
            case PROJECT -> new Directions(focused("先交付一个可用版本","做出一条完整流程","用空白数据测一遍","补上使用说明和演示",
                    "跑通核心流程","完成首个可发布版本","稳定维护一次版本升级"),
                    flexible("先做小实验，验证需求","写一个具体使用情景","删去不确定的需求","从不同角度试用原型",
                            "写清楚最值得解决的问题","验证一个低成本原型","沉淀出一套可以复用的最小方案"));
            case CARE -> new Directions(focused("固定一段完整的陪伴时间","调整一项冲突的安排","提前整理琐事","为临时变化留出缓冲",
                    "留出一整段不被打断的时间","保留一个固定的空闲日","连续两周守住完整的陪伴时间"),
                    flexible("把陪伴拆进日常","在每天的日程找一个短空档","留出一段没有屏幕的时间","安排一个替代时段",
                            "找到一天里适合陪伴的片刻","把零碎的时间利用起来","保持短而规律的陪伴节奏"));
            case GENERAL -> new Directions(focused("集中时间试一次","写清要做的第一件事","把最难的一步拆开","把几个步骤串起来",
                    "跑通最小的一步","做出一个可以检验的结果","独立完成一次完整尝试"),
                    flexible("维持原安排，做小范围尝试","找出最容易挪动的时段","试一个可以随时停止的办法","记录投入与感受",
                            "找到一个可坚持的小习惯","在不影响休息的情况下重复尝试","保留一个固定的个人时段"));
        };
    }
}
