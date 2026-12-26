package com.jjlu.whatif.simulation;

import java.util.List;

/** 场景文案不参与状态计算。规则仅用于虚构体验，不表示现实概率。 */
enum Track {
    PROJECT("你新建了一个空仓库，先写下这个项目究竟想帮谁。", "你把演示链接发给一个不写代码的朋友，请对方自己试一次。",
            "朋友在第一步就卡住了。你跟着那张截图，重新走了一遍流程。",
            "第一次有人没看说明就用完了整个流程。你记下了对方在最后一页停留的时间。",
            List.of("你删掉了计划里一半的功能，终于跑通了最小的例子。", "你用一个周末，把反复出错的地方写成了测试。",
                    "你给空白的首页放上了一个可以照着做的例子。", "你在旧电脑上重新安装了一遍，补上遗漏的步骤。")),
    MUSIC("你找了一段喜欢的旋律，慢慢试着弹出开头。", "你把一段练习录音发给懂乐器的朋友。",
            "对方发来一段慢速示范。你第一次听清自己总是抢拍的地方。",
            "你终于能把那一小段从头弹到尾，录音键亮着，手也没停下来。",
            List.of("你放慢节拍，把最难的一小节拆开练。", "你关掉伴奏，试着凭记忆弹了一遍。",
                    "你用两个晚上专门练习左右手衔接。", "你把两次录音放在一起听，圈出仍会卡住的地方。")),
    STUDY("你从两条可能的路里，各找了一份真实的日程表。", "你给一位已经走过这段路的人发去消息，问起普通的一天。",
            "回复里写了许多琐事，其中一项是你从没考虑过的时间成本。",
            "你按其中一种日程试过了一周，发现最难坚持的部分和原先想的不一样。",
            List.of("你挑了一个上午，体验了一次限时练习。", "你打开几份招聘要求，试着独立完成里面的一项任务。",
                    "你算了算通勤和准备材料各要花多久。", "你把两条路各自要放弃的东西写在纸上。")),
    LEARNING("你找了一道能检验自己水平的小题，先试了一次。", "你把最卡的一步写成问题，发给也在学的人。",
            "对方发来另一种解法。你把两种做法并排写在纸上。",
            "隔了一周重新试，你第一次没看提示就完成了整个练习。",
            List.of("你把最难理解的部分拆成三小段。", "你试着给别人讲了一遍，才发现中间漏了一个步骤。",
                    "你收起参考资料，从空白的一页开始复盘。", "你换了一个难度相近的练习，看看自己能不能举一反三。")),
    CAREER("你找了几份感兴趣的工作说明，先记下和当前生活最不一样的一点。", "你约了一位做过这类工作的人聊聊。",
            "对方发来一周的安排。你才发现，最花时间的工作没有写在岗位说明里。",
            "你抽空做了一份小样，第一次看到自己在新方向上能交付什么。",
            List.of("你把过去做过的事情重新整理，圈出能沿用的经验。", "你单独试了一项新工作里的日常任务。",
                    "你给自己算了一笔时间账，把学习和原有安排放到同一张日历上。", "你重新翻看那些岗位，删去几个并不适合的方向。")),
    GENERAL("你把这件事拆成很小的一步，在日历上给它留了一个下午。", "你写信问一位老朋友，换作对方会从哪里开始。",
            "回信里只有一个问题。你读完，给原来的计划加上了一个期限。",
            "你第一次把设想完整地试了一遍，还留下一本写满细节的小册子。",
            List.of("你暂时关掉了手机，用一个晚上试了试最容易做到的部分。", "你翻出最早的笔记，划掉了一条已经不合适的假设。",
                    "你换了一个时间段试，发现早上的一小时更容易留给自己。", "你删掉计划中最费时的环节，重新试了一次。"));

    private final String begin, ask, reply, milestone;
    private final List<String> practice;

    Track(String begin, String ask, String reply, String milestone, List<String> practice) {
        this.begin = begin;
        this.ask = ask;
        this.reply = reply;
        this.milestone = milestone;
        this.practice = practice;
    }

    // 旧存档的匹配规则必须保持不变。
    static Track legacy(Origin origin) {
        String focus = origin.wish() + origin.question() + origin.present();
        if (focus.matches("(?s).*(钢琴|弹琴|键盘乐器).*")) return MUSIC;
        if (focus.matches("(?s).*(开源|编程|软件项目|程序开发).*")) return PROJECT;
        if (focus.matches("(?s).*(考研|读研|读书|大学|大[一二三四]|毕业).*")) return STUDY;
        return GENERAL;
    }

    static Track forOrigin(Origin origin) {
        // 仅匹配当前目标。既往经历、职业和年龄都不代表将来的意愿。
        String focus = origin.wish().isBlank() ? origin.question() : origin.wish();
        if (focus.matches("(?s).*(不想|不再|放弃|讨厌|拒绝|不打算|不愿).*")) return GENERAL;
        if (focus.matches("(?s).*(钢琴|弹琴|键盘乐器).*")) return MUSIC;
        if (focus.matches("(?s).*(开源|编程|软件项目|程序开发).*")) return PROJECT;
        if (focus.matches("(?s).*(转行|转岗|换工作|换个工作|换行业|重返职场|跳槽).*")) return CAREER;
        if (focus.matches("(?s).*(学习|考试|高考|中考|考研|升学|选科|读研|读书|补习|备考|数学|英语).*")) return LEARNING;
        return GENERAL;
    }

    String describe(Simulation.Action action, Origin origin, Simulation.State before, int month) {
        return switch (action) {
            case BEGIN -> "你在日记的第一页写下「" + origin.focus() + "」。" + begin;
            case ASK -> before.progress() < 3 ? ask : "你把这段时间的新发现整理好，发出去征求反馈。";
            case REPLY -> before.progress() < 3 ? reply : "等了几周，对方给出一个相反的看法。你决定再验证一次。";
            case PRACTICE -> practice.get((before.progress() - 1) % practice.size());
            case DELAY -> month % 2 == 0 ? "临时多出来的琐事挤满了日程。原本留给自己的两天也搭了进去。"
                    : "几次没能按计划开始，你把这页日历翻了过去。";
            case REST -> "连续几个月的忙碌让你有点撑不住。你暂时放下计划，给自己留了几个空白的周末。";
            case MILESTONE -> milestone;
            case REFLECT -> origin.question().isBlank() ? "回头读起初的计划，你决定只保留最在意的那一件事。"
                    : "你再次读到「" + origin.question() + "」。这次，你在旁边添了几行亲身试过的感受。";
        };
    }
}
