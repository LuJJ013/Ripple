package com.jjlu.whatif.simulation;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

import static com.jjlu.whatif.simulation.Conditions.Background.*;
import static com.jjlu.whatif.simulation.Scenario.*;

/**
 * 每条方向独立保留进度。只在结果落定时改变状态，不读取系统时间，也不再抽随机数。
 * 所有开放时段、难度、经验值都是虚构规则，不代表实际报名政策或招聘数据。
 */
final class Arc {
    private record Stage(String name, String goal, String attempt, String practice, String check,
                         String success, String setback, int adjustment, int months) {}

    private static final List<Stage> JOB = List.of(
            new Stage("求职投递", "获得一次面试机会", "按一条具体要求投递申请",
                    "从旧经历里找一条能说明能力的证据", "比对岗位要求，删掉简历里无关的段落",
                    "这份申请通过了模拟初筛，接下来需要准备面试", "这次申请没有进入面试，保留了能复用的申请材料", -1, 2),
            new Stage("面试与反馈", "拿到可供比较的模拟录用条件", "带着工作样本参加模拟面试",
                    "用两分钟讲清工作样本的取舍", "为岗位最不熟悉的任务准备一次演示",
                    "面试有了积极反馈，一份模拟录用条件摆在眼前，还可以决定是否试岗",
                    "这一轮面试没有进入录用环节，带着面试记录重新筛选岗位", 2, 1),
            new Stage("录用与试岗", "检验新岗位的工作节奏", "核对录用条件，按岗位日程试岗",
                    "把通勤和工作时间排进同一张日历", "查一遍录用条件里仍不明确的部分",
                    "试岗期间的日程基本能维持，接下来进入模拟入职阶段",
                    "试岗暴露出作息冲突，这轮机会先放下，下次投递前先检查日程", 0, 1),
            new Stage("岗位适应", "独立完成一项岗位职责", "按工作要求交付一项完整任务",
                    "把交付标准改写成自查清单", "找出一天里耗时最长的环节",
                    "你在模拟岗位上第一次独立交付，日常职责逐渐稳定", "交付仍需要返工，先把范围缩到一件能独立完成的事", 1, 2),
            new Stage("职责拓展", "接手一项更复杂的任务", "给新任务定出范围和交付时间",
                    "把旧任务中能复用的步骤整理成模板", "估算新任务会挤掉哪些原有安排",
                    "你试着承担了更复杂的任务，开始接触另一类问题", "新任务和原有职责打架，先保留原有工作量", 2, 3),
            new Stage("独立负责", "把一轮工作交付做得更稳定", "独立安排一次从计划到复盘的交付",
                    "对照预估和实际工时找出偏差", "给临时变化留出返工余量",
                    "你把这轮交付做成了可以复用的流程，空出时间探索下一项职责", "流程还经不起临时变更，需要调整分工和时限", 1, 3));

    private static final List<Stage> EXAM = List.of(
            new Stage("备考与报名", "在本轮模拟报名期完成准备", "核对条件并提交模拟报名材料",
                    "按复习进度做一轮基础题", "对照报名清单核实还差的材料",
                    "这次模拟报名完成，接下来要准备限时考试", "这一轮材料没准备齐，先保留复习笔记，等待新的报名窗口", -2, 2),
            new Stage("限时考试", "通过本轮模拟初试", "参加本轮模拟考试",
                    "按限时要求做一组题并标记失分处", "合上资料复述还不熟悉的解法",
                    "模拟初试达到了进入下一轮的要求，复试准备提上日程", "模拟初试没有达到要求，带着错题记录重新备考", 2, 2),
            new Stage("复试准备", "通过模拟复试", "完成一轮模拟复试和答辩",
                    "用几分钟说清自己的学习方向", "把最难解释的问题拆成几个例子",
                    "这条模拟路径走过了复试，接下来进入新的学习阶段", "这一轮复试没通过，保留答辩练习，重新选择下一轮准备节奏", 1, 2),
            new Stage("进阶学习", "把基础知识用在独立课题里", "提交一次课题方案",
                    "为课题整理一组相互矛盾的例子", "核对自己的假设是否有依据",
                    "课题的范围清楚了，可以开始动手验证", "课题范围太大，还需要收窄问题", 0, 3),
            new Stage("课题实践", "完成一次独立验证", "用实际样本检验课题里的假设",
                    "检查一项可能影响结果的条件", "换一组样本重新走一遍验证步骤",
                    "你记下了可复现的过程，开始整理成果", "验证过程没有留下足够的记录，需要再试一轮", 1, 3),
            new Stage("成果应用", "把这轮成果转成可复用的方法", "独立展示这轮成果并回答质疑",
                    "把复杂结果换成日常例子", "列出结论还没有覆盖的情况",
                    "成果已经能独立展示，新的问题可以接着研究", "仍有一处推理解释不清，回到验证步骤", 2, 2));

    private static final List<Stage> PIANO = List.of(
            new Stage("乐句入门", "顺畅弹完一个乐句", "慢速连续弹完一小段",
                    "把两手交接处拆成单独的练习", "标出换指后最容易抢拍的位置",
                    "这段乐句连起来了，可以尝试双手配合", "换指时又停了一拍，先把这里练稳", -2, 1),
            new Stage("双手配合", "把几段乐句接起来", "按固定节奏合起双手",
                    "轮流突出左手和右手的节奏", "从乐句中间开始练习衔接",
                    "双手终于能稳定配合，你开始准备一次完整录音", "左右手仍会互相带乱，下一次先降速", 0, 2),
            new Stage("完整演奏", "留下完整的演奏录音", "不间断地录一次完整演奏",
                    "脱离伴奏试弹困难段落", "听一遍练习录音找出中途的停顿",
                    "这次录音从头到尾都没有中断，接下来看看能保留多久", "后半段出现断点，下一轮专门检查乐句衔接", 2, 2),
            new Stage("曲目保留", "隔一段时间仍能完整弹奏", "合上谱子重新弹一遍",
                    "从曲尾倒着检查记忆断点", "隔几天再回忆最难的几小节",
                    "这首曲子留在了手上，可以开始下一首了", "有几段旋律记不清了，回到录音里找线索", 1, 3));

    private static final List<Stage> RELEASE = List.of(
            new Stage("原型验证", "用一个例子跑通主要流程", "从空白输入走到第一个可用结果",
                    "把最想解决的问题写成一个用例", "删去一项不影响主要流程的功能",
                    "最小原型跑通了，下一步要验证能否复现", "例子只能走到一半，先解决中断的那一步", -1, 1),
            new Stage("发布准备", "完成可复现的版本", "在干净环境里照着说明试用",
                    "检查安装过程依赖了哪些本机设置", "用一份空白数据验证默认设置",
                    "版本可以独立运行了，接下来要考虑升级和维护", "换个环境就缺了一步，准备补上安装说明", 1, 2),
            new Stage("版本维护", "升级后仍可使用原有内容", "带着旧版样例试一次升级",
                    "把旧版本遇到的问题写成测试", "对照更新前后的结果找差异",
                    "这轮升级保住了旧数据，可以验证新场景", "升级打断了旧流程，这个版本先退回发布准备", 2, 3),
            new Stage("扩展场景", "支持一个新的使用场景", "用陌生的输入验证新功能",
                    "给一个边界条件补上检查", "估算新增功能带来的维护时间",
                    "新场景跑通了，可以把改动整理进下一版", "新功能增加了维护负担，先缩小改动范围", 1, 2));

    private static final List<Stage> LOCATION = List.of(
            new Stage("地点筛选", "找到可行的日常路线", "把通勤和生活设施放进一天里试算",
                    "按公开时刻表核对末班车", "估一估一次采购的往返时间",
                    "路线能排进一天，接下来要检查成本", "换乘时间不够，准备换条路线试算", 0, 2),
            new Stage("生活开销", "列出一份可维持的开支计划", "检查交通、住宿和临时开销能否同时容纳",
                    "把一次性成本和月度开支分开", "给突发支出预留余量",
                    "这份模拟清单留出了周转余量，可以试排一周", "几笔零散开销加在一起太高，需要重选候选地点", 1, 2),
            new Stage("模拟试住", "让新的作息维持一周", "按新地点的日程过一个普通星期",
                    "把晚归时的备用路线列出来", "把做饭和洗衣补进时间表",
                    "这一周的安排可以维持，接下来观察能否长期适应", "琐事挤掉了休息时间，重新检查路线和生活半径", 2, 3),
            new Stage("长期适应", "日程变化时仍能留下休息时间", "用临时变动检验备用方案",
                    "为较忙的一周重排晚间日程", "核对出行变化会增加多少时间",
                    "备用安排在模拟里起了作用，下一季还要复核开销", "原来的备用计划失效，需要重新试排生活节奏", 0, 4));

    private static final List<Stage> TIME = List.of(
            new Stage("留出时间", "保留一个不被打断的空档", "把一件可以延期的事移开",
                    "把晚间的琐事提前合并处理", "试着关掉一段时间的提醒",
                    "这段时间保住了，可以开始寻找固定时段", "临时安排占了这个空档，先选另一个时段", -2, 1),
            new Stage("规律陪伴", "让同一时段连续两周可用", "按固定日程兑现这段陪伴时间",
                    "为容易被临时挪用的空档加上提醒", "提前处理一件可能冲突的安排",
                    "陪伴逐渐有了固定时段，接下来考虑临时冲突", "第二周没能留住时间，先从短一点的安排开始", 0, 2),
            new Stage("安排冲突", "在忙碌时仍能保留陪伴", "用备用时段接住一次临时变动",
                    "把长时间安排拆成两段", "在日历上给临时变化留一条退路",
                    "备用时段接住了变化，下次还要兼顾自己的休息", "两个时段都被占了，需要重新找固定空档", 2, 2),
            new Stage("持续陪伴", "同时留住陪伴和个人休息", "核对一整月的作息能否坚持",
                    "清点最近被压缩的个人时间", "给空闲日留一段不安排任务的时间",
                    "这轮安排兼顾了两边，接下来继续跟着日程调整", "休息被压得太少了，下一轮先减少承诺", 1, 3));

    private static final List<Stage> PLAN = List.of(
            new Stage("小步试做", "独立试完最小的一步", "从头到尾做一次最小尝试",
                    "把最耗时的部分拆开", "给第一次尝试设一个停止条件",
                    "最小的一步落了地，接下来要试着重复", "这一步还不够小，需要再拆一次", -1, 1),
            new Stage("重复验证", "找到一个可以重复的做法", "换一个时段再做一遍",
                    "写下最容易漏掉的步骤", "寻找不需要额外准备的做法",
                    "换个时段仍然做得到，可以把步骤连起来", "换个时段就走不通，先检查前提", 0, 2),
            new Stage("完整尝试", "独立完成一次完整计划", "把几步连起来实际做一遍",
                    "对照第一次记录找出遗漏", "把意外中断后的恢复步骤写下来",
                    "这次完整走了一遍，接下来衡量能否长期维持", "最后一步超出预期，需要再留些余量", 1, 2),
            new Stage("长期维持", "让计划融入普通生活", "用较少的空闲时间再检验一次",
                    "对照笔记划掉一个不合实际的前提", "给最费力的一步找一个替代办法",
                    "这件事成了日常的一部分，可以尝试换一种条件", "当空闲时间变少，这个办法还要再调整", 2, 3));

    private final Scenario scene;
    private final List<Stage> stages;
    private final Activity activity;
    private final int firstMonth, initialPreparation;
    private int stage, lastMonth, wins, cycles;
    private boolean recovering;
    private String memory = "";

    Arc(Scenario scene, Conditions conditions, int firstMonth) {
        this(scene, conditions, firstMonth, "");
    }

    Arc(Scenario scene, Conditions conditions, int firstMonth, String subject) {
        if (firstMonth < 1) throw new IllegalArgumentException("first month");
        this.scene = Objects.requireNonNull(scene);
        activity = scene == GENERAL ? Activity.identify(subject) : null;
        this.firstMonth = firstMonth;
        stages = switch (scene) {
            case WORK -> JOB;
            case STUDY -> EXAM;
            case PROJECT -> RELEASE;
            case MUSIC -> PIANO;
            case MOVE -> LOCATION;
            case CARE -> TIME;
            case GENERAL -> activity == null ? PLAN : stagesFor(activity);
        };
        var bg = conditions.background();
        if (scene == WORK) {
            stage = bg == OFFER ? 2 : bg == TALKING ? 1 : 0;
            initialPreparation = stage * 2;
        } else {
            initialPreparation = bg == EXPERIENCED ? 4 : bg == PRACTISED ? 2 : 0;
        }
    }

    // Keep the timing and difficulty of every saved v4 decision, including 128-run replays.
    private static List<Stage> stagesFor(Activity activity) {
        return IntStream.range(0, PLAN.size()).mapToObj(i -> {
            var words = activity.chapters.get(i);
            var rule = PLAN.get(i);
            return new Stage(words.name(), words.goal(), words.attempt(), words.practice(), words.check(),
                    words.success(), words.setback(), rule.adjustment, rule.months);
        }).toList();
    }

    String opening() { return activity == null ? scene.opening : activity.opening; }
    String direct() { return activity == null ? scene.direct : activity.direct; }
    String plan() { return activity == null ? scene.plan : activity.plan; }
    int initialPreparation() { return initialPreparation; }
    private Stage current() { return stages.get(stage); }
    String phase() { return current().name; }
    String goal() {
        if (cycles == 0) return current().goal;
        String focus = switch (scene) {
            case WORK -> "新职责";
            case STUDY -> "新课题";
            case PROJECT -> "下一版";
            case MUSIC -> "新曲目";
            case MOVE -> "新一季的生活安排";
            case CARE -> "调整后的陪伴日程";
            case GENERAL -> "新一轮计划";
        };
        return focus + " · " + current().goal;
    }
    String opportunity() { return current().attempt; }

    String task(int index) {
        Stage step = current();
        return switch (Math.floorMod(index + wins + cycles, 4)) {
            case 0 -> step.practice;
            case 1 -> step.check;
            case 2 -> "趁着一段空档，" + step.practice;
            default -> (recovering ? "根据上次受阻的记录，" : "换个时段，") + step.check;
        };
    }

    /** 机会从实际选择这一方向起算。模拟报名和初试各有年度窗口，岗位投递分批开放。 */
    boolean canAttempt(int month) {
        int base = lastMonth == 0 ? firstMonth : lastMonth;
        if (month < base + current().months || month % 12 == 11 || month % 12 == 0) return false;
        int elapsed = month - firstMonth;
        if (scene == STUDY) {
            int period = elapsed % 12;
            if (stage == 0) return period >= 2 && period <= 5;
            if (stage == 1) return period >= 6 && period <= 9;
        }
        return scene != WORK || stage != 0 || elapsed % 3 != 1;
    }

    String window(int month) {
        if (canAttempt(month)) return "本月可以" + opportunity() + "。";
        return nextWindow(month+1,false);
    }

    String nextWindow(int earliest, boolean annualChoice) {
        int next = Math.max(earliest, firstMonth);
        // 年度选路月与考核不能同时出现。
        while (!canAttempt(next) || (annualChoice && next%12==1)) next++;
        return "按模拟日程，下一次「" + phase() + "」机会最早在第 " + next + " 个月。";
    }

    int difficulty(int raw) {
        // 完整经历上一轮后，再试新曲目、新职责等会遇到更复杂的要求。
        return Math.max(3, Math.min(11, raw + current().adjustment + Math.min(2, cycles)));
    }

    int memoryMonth() { return lastMonth; }
    String memory() { return memory; }
    int experience() { return Math.min(3, (wins + 1) / 2 + (recovering ? 1 : 0)); }

    /** month 为收到结果的月份。失利后的复盘给下一次检验一次额外经验。 */
    String settle(boolean success, int month) {
        if (month <= Math.max(firstMonth, lastMonth)) throw new IllegalArgumentException("out of order result");
        Stage before = current();
        lastMonth = month;
        recovering = !success;
        if (success) {
            wins++;
            stage++;
            if (stage == stages.size()) {
                cycles++;
                // 完成交付后复用原有成果，不要求重新投简历、报名或重做第一版。
                stage = switch (scene) {
                    case WORK -> 4;
                    case STUDY -> 3;
                    case PROJECT, MOVE, CARE, GENERAL -> 1;
                    case MUSIC -> 0;
                };
            }
        } else {
            stage = switch (scene) {
                case WORK -> stage == 1 || stage == 2 ? 0 : stage;
                case STUDY -> stage == 1 || stage == 2 ? 0 : stage == 5 ? 4 : stage;
                case MOVE -> stage == 1 || stage == 2 ? 0 : stage == 3 ? 2 : stage;
                case PROJECT, CARE -> stage == 2 ? 1 : stage;
                default -> stage;
            };
        }
        String result = success ? before.success : before.setback;
        memory = "第 " + month + " 个月「" + before.name + "」" + (success ? "达成" : "受阻")
                + "，" + (before == current() ? "下一轮可以沿用复盘记录" : "接下来转入「" + phase() + "」")
                + "。这条路的经历贡献 " + experience() + " 点经验。";
        return result + "。";
    }
}
