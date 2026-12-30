package com.jjlu.whatif.simulation;

import java.util.List;
import java.util.Locale;

/** 情景只提供可尝试的活动和检验标准。结果与次序由每次运行的状态决定。 */
public enum Scenario {
    WORK("工作与转行", "用岗位信息和试做任务检验新方向，不默认辞职或获得录用。", "找一份感兴趣的岗位说明，标出最不熟悉的日常任务",
            "按岗位要求做一份最小的工作样本", "先划出不能接受的通勤和作息范围",
            List.of("从旧经历里梳理出一份能说明能力的材料", "独立完成一项新岗位的日常任务", "在限时模拟中讲清自己的工作样本", "按新岗位的作息试过一周", "完成一份去留对照清单"),
            List.of("把岗位说明中的一句笼统要求换成具体任务", "核算一周里通勤会占用的时间", "给工作样本补上过程和结果", "换一份招聘说明，检查哪些要求可以通用", "录下一遍模拟回答，删去说不清楚的部分"),
            "岗位要求变了，准备的材料没覆盖最关键的一项", "用一个普通工作日检验新方向是否合适"),
    MUSIC("钢琴练习", "从拆分小节到完整录音，注意能否长期坚持。", "选一小段喜欢的旋律，留下一份起点录音",
            "直接慢弹最难的两小节", "先标记换指和容易抢拍的位置",
            List.of("不间断地弹完一小段", "双手合起来弹完一页", "不看谱弹完熟悉的片段", "录下一遍完整的演奏", "隔一周仍能弹完整首曲子"),
            List.of("只练左右手交接的那两拍", "把速度降下来，找出抢拍的位置", "回听上次的录音，挑一个地方重弹", "试着从乐句中间开始，不靠从头弹的惯性", "合上谱子哼一遍，再对照音高"),
            "换到下一段时节拍断了，录音没能一气呵成", "用同样的练法试弹另一段旋律"),
    PROJECT("作品与开源", "从一个最小例子出发，逐步验证作品能否被使用和维护。", "写下这个作品要帮人完成的第一件小事",
            "先做一个能跑通的最小例子", "先写出一个具体使用场景和验收步骤",
            List.of("跑通最小例子", "不看笔记完整走一遍主要流程", "在干净的环境里复现安装过程", "把说明和演示整理成可发布的版本", "验证一次升级后仍能正常使用"),
            List.of("删去暂时用不上的功能，留下能跑通的部分", "用一份空白数据走一遍流程", "把反复遇到的问题写成检查步骤", "从头读安装说明，补上漏掉的前置条件", "把一个含糊的报错改成具体提示"),
            "换了运行环境，原本顺利的步骤卡住了", "让一个新场景从头到尾跑通"),
    STUDY("学习与备考", "用练习、回忆和模拟检验进展，不推定学校或考试结果。", "挑一道没做过的题，记下独立完成到哪一步",
            "限时做一组基础练习", "先找出必须补上的前置知识",
            List.of("不看提示独立解开一道题", "隔一周还能说清关键步骤", "把方法用在一道变式题上", "在约定时间内完成一次自测", "从空白页重新整理出一份知识提纲"),
            List.of("给一道错题补上出错的原因", "合上资料，从记忆里还原关键步骤", "换个问法重新做昨天的题", "用自己的话解释最陌生的概念", "把限时练习拆成两段，记录卡住的位置"),
            "题目稍微换了问法，熟悉的解法就接不上了", "换一组新内容做一次独立自测"),
    MOVE("换个地方生活", "从公开信息、时间与费用入手试算，不默认已经搬家。", "把理想地点的一天画成一条具体路线",
            "按新地点的作息试过一个普通日子", "先列出不能放弃的生活条件",
            List.of("画出一条可行的日常路线", "核对一份包含隐性开销的月度清单", "按当地通勤时间排出一周日程", "为临时变化留出可行的备用安排", "写下一份可以撤回的试住计划"),
            List.of("用公开时刻表查一次末班车", "在地图上标出步行能到的生活设施", "在日程里加入采购和洗衣的时间", "把一次性开销和每月开销分开", "对照两处地点，删去不适合的一处"),
            "按新的时刻表试算，原先的换乘间隔不够用了", "重新核对一个候选地点的普通工作日"),
    CARE("陪伴与生活", "留意生活节奏和可兑现的陪伴时间，不推断对方的态度。", "在一周日历里圈出可以留给陪伴的时间",
            "把一件可推迟的事移开，试留一段完整的时间", "先找出最容易和陪伴冲突的安排",
            List.of("腾出一段不被打断的时间", "把陪伴排进一个普通周末", "忙碌的一周也能保留约定的时间", "给临时变化准备一个替代时段", "连续两周留出固定的空档"),
            List.of("提前处理一件会占用晚间的琐事", "把过长的安排拆成几段短时间", "在日历里关掉一段时间的提醒", "把最容易被挪用的空档单独标出来", "留一个备用时段，避免计划落空"),
            "临时安排把原本完整的时间切碎了", "在新的日程里留住固定的陪伴时段"),
    GENERAL("自定计划", "围绕自己的问题做小范围尝试，保留改变想法的余地。", "写下一个能在一小时内试过的小步骤",
            "把想法缩小，今天就试一次", "先写下哪些结果会让自己改变主意",
            List.of("独立试完最小的一步", "找到一个能重复的办法", "在忙碌的日子里也能坚持一次", "把几步串起来完成一次完整尝试", "复核这件事是否值得继续投入"),
            List.of("把最费时的一步拆成两段", "关掉干扰，在固定时段试一次", "对照笔记，划掉一个不合实际的预期", "换一种顺序，重新试过最难的环节", "在日历里给计划留下一个备用时段"),
            "最后一步比想象中费时，没能在约定的时间内完成", "在不同条件下重新试一次完整流程");

    public record Info(Scenario id, String name, String description) {}

    final String name, description, opening, direct, plan, obstacle, repeat;
    final List<String> goals, routines;

    Scenario(String name, String description, String opening, String direct, String plan,
             List<String> goals, List<String> routines, String obstacle, String repeat) {
        this.name = name;
        this.description = description;
        this.opening = opening;
        this.direct = direct;
        this.plan = plan;
        this.goals = goals;
        this.routines = routines;
        this.obstacle = obstacle;
        this.repeat = repeat;
    }

    public Info info() { return new Info(this, name, description); }

    public static Scenario suggest(Origin origin) {
        String focus = (origin.wish().isBlank() ? origin.question() : origin.wish()).toLowerCase(Locale.ROOT);
        if (focus.matches("(?s).*(不想|不再|放弃|讨厌|拒绝|不打算|不愿).*")) return GENERAL;
        if (focus.matches("(?s).*(钢琴|弹琴|键盘乐器).*")) return MUSIC;
        if (focus.matches("(?s).*(开源|编程|软件项目|程序开发|做项目|做网站).*")) return PROJECT;
        if (focus.matches("(?s).*(求职|找工作|换工作|换份工作|换个工作|转行|应聘|辞职|跳槽|换岗|转岗|换行业|回(?:老家|家乡|乡)工作|职场|面试|入职|录用|就业|offer).*")) return WORK;
        if (focus.matches("(?s).*(搬家|搬到|搬去|换(?:一?[个座])?城市|回老家|回乡|定居|旅居|试住|住一年|换个地方).*")) return MOVE;
        if (focus.matches("(?s).*(陪伴|陪|照顾)(家人|父母|孩子|爸妈|老人).*")) return CARE;
        if (focus.matches("(?s).*(考试|高考|中考|考研|升学|选科|读研|补习|备考).*")) return STUDY;
        if (Activity.identify(focus)!=null) return GENERAL;
        if (focus.matches("(?s).*(学习|读书|数学|英语).*")) return STUDY;
        return GENERAL;
    }

    String target(int completed) {
        if (completed < goals.size()) return goals.get(completed);
        return repeat + "（第 " + (completed - goals.size() + 1) + " 轮）";
    }
}
