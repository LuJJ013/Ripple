package com.jjlu.whatif.simulation;

import java.time.YearMonth;
import java.util.*;

import static com.jjlu.whatif.simulation.Conditions.Preference.*;
import static com.jjlu.whatif.simulation.PathEngine.Weather.*;

/**
 * v4 的一次运行只依赖输入。环境按月份独立取样，选择改变的是人的状态，
 * 因而改掉过去的一次决定不会顺带重抽后面的外部条件。
 */
public final class PathEngine {
    public record Plan(Scenario scenario, Conditions conditions, Map<Integer, String> answers,
                       Map<Integer, Long> changes, Map<Integer, Integer> hours, Directions directions, LifeConfig life) {
        public Plan(Scenario scenario, Conditions conditions, Map<Integer,String> answers,
                    Map<Integer,Long> changes, Map<Integer,Integer> hours, Directions directions) {
            this(scenario,conditions,answers,changes,hours,directions,null);
        }
        public Plan(Scenario scenario, Conditions conditions, Map<Integer,String> answers,
                    Map<Integer,Long> changes, Map<Integer,Integer> hours) {
            this(scenario,conditions,answers,changes,hours,null);
        }
        public Plan {
            if (scenario == null || conditions == null || answers == null || changes == null || hours == null)
                throw new IllegalArgumentException("incomplete plan");
            if (life!=null && life.trial() && directions==null)
                throw new IllegalArgumentException("trial needs two routes");
            answers = Map.copyOf(answers);
            changes = Map.copyOf(changes);
            hours = Map.copyOf(hours);
        }

        void validate(int through, int years) {
            if (years < 1 || years > Simulation.MAX_YEARS || through < 1 || through > years * 12)
                throw new IllegalArgumentException("invalid horizon");
            for (var log : List.of(answers, changes, hours)) {
                if (log.keySet().stream().anyMatch(m -> m < 2 || m > through))
                    throw new IllegalArgumentException("entry outside history");
            }
            if (hours.values().stream().anyMatch(h -> h < 1 || h > 40))
                throw new IllegalArgumentException("invalid time");
        }
    }

    public record State(int energy, int preparation, int hoursSpent, int restMonths, int completed,
                        int setbacks, int costs, int meetings, int weeklyHours, String target, String direction, Living.Detail life) {}
    public record Option(String id, String label, String tradeoff) {}
    public record Decision(int month, String context, String prompt, List<Option> options) {}
    public record Moment(int month, YearMonth date, String action, String title, String context,
                         String text, String reason, int causeMonth, State after,
                         Decision decision, String selected, boolean automatic) {}
    public record Result(List<Moment> events, int horizon, Decision pending, Map<Integer, String> answers) {}

    enum Weather {
        BUSY("临时事务占用了部分空闲时间", -2),
        CLEAR("这段时间的安排比平常顺畅", 1),
        NORMAL("日程大致照常", 0),
        SHIFT("原有安排临时变动，需要重新适应", -1);

        final String text;
        final int bonus;
        Weather(String text, int bonus) { this.text = text; this.bonus = bonus; }
    }

    record Month(Weather weather, int difficulty, int variant) {
        static Month draw(long seed, int month) {
            var rng = new SplittableRandom(seed + month * 0x9E3779B97F4A7C15L);
            int n = rng.nextInt(100);
            var weather = n < 18 ? BUSY : n < 32 ? SHIFT : n < 54 ? CLEAR : NORMAL;
            return new Month(weather, rng.nextInt(3, 12), rng.nextInt(100));
        }
    }

    public Result play(Simulation.Journey journey, Plan plan, int through, int years, boolean manual) {
        plan.validate(through, years);
        var run = new Run(journey, plan);
        var events = new ArrayList<Moment>(through);
        var answers = new TreeMap<Integer, String>();
        for (int m = 1; m <= through; m++) {
            var decision = run.begin(m);
            String answer = plan.answers().get(m);
            if (decision != null) {
                if (answer == null && manual) {
                    if (!answers.equals(plan.answers()) || plan.changes().keySet().stream().anyMatch(k -> k > decision.month())
                            || plan.hours().keySet().stream().anyMatch(k -> k > decision.month()))
                        throw new IllegalArgumentException("future entry");
                    return new Result(List.copyOf(events), years * 12, decision, Map.copyOf(answers));
                }
                if (answer == null) answer = "AUTO";
                answers.put(m, answer);
            } else if (answer != null) throw new IllegalArgumentException("unexpected answer");
            events.add(run.finish(decision, answer, events));
        }
        return new Result(List.copyOf(events), years * 12, null, Map.copyOf(answers));
    }

    private static final class Run {
        private final Simulation.Journey journey;
        private final Plan plan;
        private final Scenario scene;
        // 未写入 life 的旧档沿用原来的 v4 结算。
        private final Living living;
        private final Conditions rules;
        private long seed;
        private int weekly, energy = 6, preparation, spent, rested, completed, setbacks, costs, meetings;
        private int month, available, nextChoice = 2, lastDecision, lastResult, routine, lastRest;
        private Month draw;
        private boolean waiting, lastFailed;
        private Directions.Route direction;
        private final Map<Directions.Route,Integer> progress = new HashMap<>();
        private String action, title, text, reason;
        private int cause;

        Run(Simulation.Journey journey, Plan plan) {
            this.journey = journey;
            this.plan = plan;
            this.scene = plan.scenario();
            this.rules = plan.conditions();
            this.seed = journey.seed();
            this.weekly = rules.weeklyHours();
            living=plan.life()==null?null:new Living(plan,journey.origin());
            if(living!=null) {
                if(living.arc()!=null) preparation=living.arc().initialPreparation();
                return;
            }
            if (plan.directions()!=null) return;
            var bg = rules.background();
            if (scene == Scenario.WORK && rules.job())
                preparation = bg == Conditions.Background.OFFER ? 4 : bg == Conditions.Background.TALKING ? 2 : 0;
            else if (scene != Scenario.WORK)
                preparation = bg == Conditions.Background.EXPERIENCED ? 4 : bg == Conditions.Background.PRACTISED ? 2 : 0;
        }

        Decision begin(int m) {
            month = m;
            seed = plan.changes().getOrDefault(m, seed);
            weekly = plan.hours().getOrDefault(m, weekly);
            draw = Month.draw(seed, m);
            int weeks=draw.weather==BUSY?2:draw.weather==SHIFT?3:4;
            available=living==null?weekly*weeks:living.begin(weekly,weeks);
            // 首次选路在第 2 月。试行两个月后可以提前复议，此前尚未开放检验。
            boolean reviewTrial = living!=null && plan.life().trial() && m==4;
            if (waiting || (!reviewTrial && m < nextChoice) || m % 12 == 11 || m % 12 == 0 || energy < 2) return null;

            if (plan.directions()!=null && (direction==null || m%12==1 || reviewTrial)) {
                var a=plan.directions().a();
                var b=plan.directions().b();
                return new Decision(m,draw.weather.text,
                        direction==null ? "这段时间，你想先走哪条路？" :
                                (reviewTrial?"两个月的试行期到了，要继续「":"新的一年，要继续「")+direction.name()+"」，还是换个方向？" +
                                        (living==null?"换条路要重新准备，之前做过的事还在。":"以后再回来，可以接着上次的进度往下走。"),
                        List.of(new Option("A",a.name(),a.tradeoff()),new Option("B",b.name(),b.tradeoff())));
            }
            if(living!=null && (available==0 || m>2 && !living.arc().canAttempt(m))) return null;
            var options = new ArrayList<Option>();
            String prompt;
            if (m == 2) {
                prompt = "第一段空闲，想先弄清什么？";
                String direct = scene == Scenario.WORK && rules.job() ? rules.jobStep() :
                        living==null ? scene.direct : living.arc().direct();
                options.add(new Option("DO", direct, "多花点时间，亲手试试哪里最难"));
                options.add(new Option("PLAN", living==null ? scene.plan : living.arc().plan(), "先摸清情况，给今天留点空闲"));
            } else {
                if (preparation < 3 && m < nextChoice + 2) return null;
                prompt = (lastFailed
                        ? "上次没能完成，这次要重试吗？" : "到了可以检验进展的时候。") + " 目标是「" + target() + "」。";
                if(living!=null) prompt=living.arc().window(m)+" 这次想检验「"+target()+"」吗？";
                options.add(new Option("TRY", living==null?"按现有条件试一次":living.arc().opportunity(), "就用手头的准备，下个月听消息"));
                if (rules.allowCosts() && weekly >= 4 && available >= 8 && costs < 2 * ((m - 1) / 12 + 1))
                    options.add(new Option("TOOLS", "使用额外的工具或资料", "要动用额外预算，这次还是有可能不顺利"));
                if (rules.allowContacts())
                    options.add(new Option("PAIR", meetings > 0 ? "和模拟同伴再试一次" : "在模拟交流中结识一位同伴，一起试",
                            "额外的交流占用时间，能获得一次反馈"));
                options.add(new Option("WAIT", "先补短板，晚一点再试", "这次先放一放，等下一个机会"));
            }
            options.add(new Option("REST", "留给生活，先歇一歇", "这个月先不安排这件事"));
            return new Decision(m, draw.weather.text, prompt, List.copyOf(options));
        }

        private String target() {
            if(living!=null && living.arc()!=null){
                var primary=living.arc().goal();
                if(direction==null) return primary;
                int n=progress.getOrDefault(direction,0);
                return n<direction.goals().size()?primary+" · "+direction.goals().get(n):primary;
            }
            if (direction!=null) return direction.target(progress.getOrDefault(direction,0));
            return plan.directions()==null ? scene.target(completed) : "选一个方向先试一段时间";
        }

        private String task(int index) {
            if(living!=null && living.arc()!=null && (direction==null || index%2==1 ||
                    progress.getOrDefault(direction,0)>=3)) return living.arc().task(index);
            var tasks=direction==null ? scene.routines : direction.tasks();
            return tasks.get(index % tasks.size());
        }

        private String automatic(Decision decision) {
            if (has(decision,"A")) {
                if (direction!=null) {
                    boolean stayA=direction.equals(plan.directions().a());
                    if(living!=null && living.changeRoute()) stayA=!stayA;
                    return stayA?"A":"B";
                }
                var a=plan.directions().a();
                var b=plan.directions().b();
                boolean light=rules.preference()==SECURITY || rules.preference()==BALANCE;
                return a.focused()!=b.focused() && a.focused()==light ? "B" : "A";
            }
            if (month == 2) return rules.preference() == SECURITY || rules.preference() == BALANCE ? "PLAN" : "DO";
            boolean balance = rules.preference() == BALANCE;
            if(living!=null && living.strained() && energy<=3 && month-lastRest>=4) return "REST";
            if (balance && (energy <= 2 || draw.weather == BUSY) && month - lastRest >= 4) return "REST";
            int threshold = rules.preference() == EXPLORE ? 3 : rules.preference() == SECURITY ? 8 : 5;
            if (preparation < threshold && preparation < 9) return "WAIT";
            if (has(decision, "PAIR") && draw.variant < 22) return "PAIR";
            if (has(decision, "TOOLS") && rules.preference() == EXPLORE && draw.variant >= 75) return "TOOLS";
            return "TRY";
        }

        private boolean has(Decision decision, String answer) {
            return decision.options().stream().anyMatch(option -> option.id().equals(answer));
        }

        Moment finish(Decision decision, String answer, List<Moment> history) {
            int beforeEnergy=energy;
            boolean auto = "AUTO".equals(answer);
            String selected = auto ? automatic(decision) : answer;
            if (decision != null) {
                if (!has(decision, selected)) throw new IllegalArgumentException("invalid option");
                choose(decision, selected);
            } else if (month == 1) {
                String start = plan.directions()!=null ? "你把「"+plan.directions().a().name()+"」和「"+plan.directions().b().name()+"」的普通一天写在一起"
                        : scene == Scenario.WORK && rules.job() ? rules.firstStep() :
                        "你决定" + (living==null ? scene.opening : living.arc().opening());
                work(1, 1, 1);
                String focus = journey.origin().focus();
                if (focus.codePointCount(0,focus.length()) > 44)
                    focus = focus.substring(0,focus.offsetByCodePoints(0,44)) + "…";
                record("BEGIN", "落下第一笔", "你写下「" + focus + "」。" + start + "。", "本次按每周 " + weekly + " 小时起步，先做一个小尝试。", 0);
            } else if (waiting) result();
            else if (month % 12 == 0) review(history);
            else if(living!=null && available==0) {
                rest(true);
                record("BLOCKED","这月没有可用时段","通勤、陪伴或想保留的空闲时间占满了日程。本月计划暂停。",
                        "可以在下个月开始前调整每周可用时间。",lastDecision);
            }
            else if (energy < 2 || (energy == 2 && rules.preference() == BALANCE)) {
                rest(false);
            } else if (draw.weather == BUSY && draw.variant < 38 && lastRest != month - 1) {
                rested++;
                lastRest = month;
                energy = Math.min(6, energy + 1);
                record("INTERRUPTED", "计划让了路", "几次零散的空档都被临时事务打断。你把没做完的那一步标在下个月的日历上。",
                        "这一月没有投入计划，保留了原有的准备。", 0);
            } else {
                boolean light=direction!=null && !direction.focused();
                int h = Math.min(available, light ? 4 : 10);
                int gain = h >= 8 ? 2 : 1;
                work(living==null?h:light?4:10, gain, light && routine%2==0 ? 0 : 1);
                String task = task(routine++ + completed);
                String intro = draw.weather == BUSY ? "你只留下一小段时间，" : draw.weather == CLEAR
                        ? "难得有连贯的空档，你" : draw.weather == SHIFT ? "你换了个时段，" : "你";
                record("ROUTINE", "日常的一步", intro + task + "。",
                        living==null?"这个月用了 " + h + " 小时。正在准备的是「" + target() + "」。":
                                living.arc().nextWindow(Math.max(month+1,nextChoice),direction!=null)+" 正在准备「"+target()+"」。",
                        living!=null && living.arc().memoryMonth()>0?living.arc().memoryMonth():lastDecision);
            }
            String context = draw.weather.text;
            if (plan.hours().containsKey(month)) context += " · 可用时间改为每周 " + weekly + " 小时";
            var detail=living==null?null:living.close(month,action,beforeEnergy);
            if(detail!=null){
                if(available==0 && (month==1 || action.equals("DIRECTION"))) {
                    text=month==1?"你先记下了想尝试的方向。":"你确定了「"+direction.name()+"」这个方向。";
                    reason="本月没有剩余时段，未实际投入。";
                }
                if(detail.usedHours()>0) reason+=" 本月投入 "+detail.usedHours()+" 小时。";
                if(action.equals("DIRECTION") && auto && title.equals("换个方向"))
                    reason+=" 此前方向出现连续受阻或资源压力，人物尝试了另一条路。";
            }
            var state = new State(energy, preparation, spent, rested, completed, setbacks, costs, meetings,
                    weekly, target(), direction==null ? null : direction.name(),detail);
            return new Moment(month, journey.start().plusMonths(month), action, title, context, text, reason, cause,
                    state, decision, selected, auto);
        }

        private void work(int hours, int gain, int fatigue) {
            if(living!=null){
                int used=living.allocate(hours,direction!=null && !direction.focused());
                if(used==0) return;
                spent+=used;
                preparation=Math.min(10,preparation+living.gain(gain));
                energy=Math.max(0,energy-fatigue);
                return;
            }
            spent += Math.min(available, hours);
            preparation = Math.min(10, preparation + gain);
            energy -= fatigue;
        }

        private void choose(Decision d, String id) {
            String label = d.options().stream().filter(o -> o.id().equals(id)).findFirst().orElseThrow().label();
            nextChoice = month + 3;
            switch (id) {
                case "A", "B" -> {
                    var next=id.equals("A")?plan.directions().a():plan.directions().b();
                    boolean changed=direction!=null && !direction.equals(next);
                    if(changed) {
                        preparation=0;
                        lastFailed=false;
                        routine=0;
                    }
                    String transition=changed?"这条路以前完成的阶段仍然保留，准备度从头积累。":"";
                    if(living!=null){
                        int side=id.equals("A")?0:1;
                        if(changed) transition=living.visited(side)
                                ?"重新走上这条路，之前的进展仍然保留。":"第一次尝试这条路，原方向的进展已保留。";
                        int foundation=living.activate(side,month);
                        if(changed || direction==null) {
                            preparation=foundation;
                            lastResult=living.arc().memoryMonth();
                        }
                    }
                    int previous=lastDecision;
                    direction=next;
                    work(next.focused()?12:3, next.focused() && available>=8?3:1, next.focused()?2:1);
                    record("DIRECTION", changed ? "换个方向" : "确定方向",
                            "你选择「"+next.name()+"」，先"+task(routine++)+"。这段时间想做到的是「"+target()+"」。",
                            transition+next.tradeoff()+"。",previous==0?1:previous);
                }
                case "DO" -> {
                    work(12, available >= 8 ? 4 : 2, 2);
                    record("DO", "动手试了", "你选择" + label + "。", "先用一次实际尝试换取经验，给后面的检验做准备。", 1);
                }
                case "PLAN" -> {
                    work(2, 1, 0);
                    record("PLAN", "先看清条件", "你选择" + label + "。", "花的时间少一些，本月没有消耗精力。", 1);
                }
                case "REST" -> rest(true);
                case "WAIT" -> {
                    work(6, 2, 1);
                    record("WAIT", "再准备一阵", "你暂时搁下「" + target() + "」，先" +
                            task(routine++) + "。", "再过一段时间才会有下一次检验机会。", lastResult);
                }
                case "TRY", "PAIR", "TOOLS" -> {
                    if (id.equals("PAIR")) meetings++;
                    if (id.equals("TOOLS")) costs++;
                    waiting = true;
                    work(id.equals("PAIR") ? 16 : 10, id.equals("TOOLS") ? 2 : id.equals("PAIR") ? 1 : 0, 2);
                    record("ATTEMPT", "定下检验时间", "你选择" + label + "。这次要检验的是「" + target() + "」。",
                            "已经投入时间和精力。下个月的日程与任务难度也会影响结果。", lastResult);
                }
                default -> throw new IllegalArgumentException("unknown choice");
            }
            lastDecision = month;
        }

        private void rest(boolean voluntary) {
            energy = Math.min(6, energy + 4);
            lastRest = month;
            rested++;
            record("REST", voluntary ? "留一点空白" : "让日子慢下来",
                    voluntary ? "这次你没有再往日历里加任务。原本留给计划的时间，拿来好好歇了一阵。"
                            : "几段排得很紧的日子过后，你把计划暂时放到一旁，让生活慢下来。",
                    voluntary ? "你主动空出这个月，下一次尝试会晚一些。" : "精力已降到休息线，这个月自动放慢了脚步。", voluntary ? 0 : month - 1);
        }

        private void result() {
            waiting = false;
            if(living!=null){
                var arc=living.arc();
                int bonus=living.experience(),penalty=living.stressPenalty();
                int difficulty=arc.difficulty(draw.difficulty);
                lastFailed=preparation+draw.weather.bonus+bonus-penalty<difficulty;
                String detail="准备 "+preparation+"，日程修正 "+draw.weather.bonus+
                        "，经验加成 "+bonus+"，压力扣减 "+penalty+"，本次难度 "+difficulty+"。";
                String outcome=living.result(!lastFailed,month);
                if(lastFailed){
                    setbacks++;
                    preparation=Math.min(10,preparation+1);
                    record("SETBACK","还有一步之遥",outcome,detail,lastDecision);
                }else{
                    completed++;
                    if(direction!=null) progress.merge(direction,1,Integer::sum);
                    preparation=Math.min(4,preparation/3+1);
                    record("SUCCESS","完成了一步",outcome,detail,lastDecision);
                }
                energy=Math.min(6,energy+1);
                lastResult=month;
                return;
            }
            int effort = preparation + draw.weather.bonus;
            lastFailed = effort < draw.difficulty;
            String goal = target();
            String detail = "检验时的准备度 " + preparation + "，日程修正 " + (draw.weather.bonus >= 0 ? "+" : "")
                    + draw.weather.bonus + "，本次难度 " + draw.difficulty + "。";
            if (!lastFailed) {
                completed++;
                if(direction!=null) progress.merge(direction,1,Integer::sum);
                preparation = Math.min(3, preparation / 3);
                record("SUCCESS", "完成了一步", "这次做到了「" + goal + "」。接下来可以试试「" + target() + "」。",
                        detail + "进入下一步时保留一部分经验。", lastDecision);
            } else {
                setbacks++;
                preparation = Math.min(10, preparation + 1);
                record("SETBACK", "还有一步之遥", "这回没能做到「" + goal + "」。" +
                        (draw.weather == BUSY ? "临时事务挤掉了最后一段时间" : draw.difficulty > 9 && direction==null ? scene.obstacle
                                : "真正试过才发现，最难的环节还需要更多准备") + "。",
                        detail + "经验会延续到下一次尝试。", lastDecision);
            }
            energy = Math.min(6, energy + 1);
            lastResult = month;
        }

        private void review(List<Moment> history) {
            // 只回看本年度已发生的事。没等到结果时，翻回一个普通的日子。
            var year = history.subList(month - 12, month - 1);
            var memory = year.stream().filter(e -> e.action().equals("SUCCESS") || e.action().equals("SETBACK"))
                    .reduce((earlier, later) -> later)
                    .orElseGet(() -> year.stream().filter(e -> e.action().equals("ROUTINE"))
                            .findFirst().orElse(year.get(year.size() - 1)));
            String question = journey.origin().question();
            String revisit = question.isBlank() ? "" : "还记得最初的问题吗？「" + question + "」";
            energy = Math.min(6, energy + 2);
            record("REVIEW", "第 " + month / 12 + " 年回望",
                    "翻到第 " + memory.month() + " 个月的记录，里面写着「" + memory.text() + "」",
                    revisit + "接下来想试试「" + target() + "」。", memory.month());
        }

        private void record(String action, String title, String text, String reason, int cause) {
            this.action = action;
            this.title = title;
            this.text = text;
            this.reason = reason;
            this.cause = cause;
        }
    }
}
