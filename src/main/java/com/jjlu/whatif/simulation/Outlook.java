package com.jjlu.whatif.simulation;

import java.util.*;

import static com.jjlu.whatif.simulation.PathEngine.*;

/**
 * 对照实验：保持前缀不变，后缀使用同一组环境种子。分布来自模拟，
 * 与现实世界频率无关。样本只返回重放所需的种子和增量，不传整条故事。
 */
public final class Outlook {
    public static final int SIZE = 128;
    public record Range(int min, double median, int max) {}
    public record Resources(int spare, int family, int highStress, Long balance, String phase) {}
    public record Money(long min, double median, long max) {}
    public record LifeSummary(Range spare, Range family, Range highStress, Money balance,
                              Map<String,Integer> phases) {}
    public record Totals(int stages, int hours, int rests, int setbacks, int costs, int meetings, Resources life) {}
    public record Summary(Map<Integer,Integer> distribution, Range hours, Range rests, Range stages,
                          Range setbacks, Range costs, Range meetings, LifeSummary life) {}
    public record Pair(long seed, Totals original, Totals alternative, Totals trial) {}
    public record Difference(int fewer, int same, int more) {}
    public record Report(int at, int end, int count, Summary original, Summary alternative,
                         Difference difference, Difference availableTime, Summary trial, List<Pair> examples) {}

    private final PathEngine engine = new PathEngine();

    public Report compare(Simulation.Journey journey, Plan plan, int at, int years, String alternative) {
        var history = engine.play(journey, plan, at, years, true);
        if (history.pending() != null || at >= history.horizon())
            throw new IllegalArgumentException("need completed history and time remaining");
        var moment = history.events().get(at - 1);
        var other = alternative == null ? null : replace(plan, moment, alternative);
        var trial = other!=null && at==2 && plan.life()!=null && !plan.life().trial() && plan.directions()!=null
                ? trial(plan,alternative) : null;
        // 所有路径都从分岔月开始统计，包含决定本身付出的代价。
        var before = at == 1 ? new State(6,0,0,0,0,0,0,0,plan.conditions().weeklyHours(),"",null,null)
                : history.events().get(at - 2).after();
        var draws = new SplittableRandom(journey.seed() ^ (at * 0xD1B54A32D192ED03L));
        var samples = new ArrayList<Pair>(SIZE);
        int fewer = 0, more = 0, tighter = 0, freer = 0;
        // 起始种子与分岔月相同的档案共享同一批际遇，重试不会重新抽样。
        var used = new HashSet<Long>();
        while (samples.size() < SIZE) {
            long seed = Integer.toUnsignedLong(draws.nextInt());
            if (!used.add(seed)) continue;
            var a = extend(journey, plan, at, years, seed, before);
            var b = other == null ? null : extend(journey, other, at, years, seed, before);
            if (b != null && b.stages < a.stages) fewer++;
            if (b != null && b.stages > a.stages) more++;
            if (b != null && a.life != null) {
                if (b.life.spare < a.life.spare) tighter++;
                if (b.life.spare > a.life.spare) freer++;
            }
            var c = trial==null ? null : extend(journey, trial, at, years, seed, before);
            samples.add(new Pair(seed, a, b, c));
        }
        return new Report(at, history.horizon(), SIZE, summarize(samples.stream().map(Pair::original).toList()),
                other == null ? null : summarize(samples.stream().map(Pair::alternative).toList()),
                other == null ? null : new Difference(fewer, SIZE-fewer-more, more),
                other == null || plan.life()==null ? null : new Difference(tighter,SIZE-tighter-freer,freer),
                trial==null ? null : summarize(samples.stream().map(Pair::trial).toList()),
                representatives(samples));
    }

    // 保留第 2 月的决定及其真实代价，第 4 月改选，之后与另外两条路同样托管。
    private Plan trial(Plan plan, String alternative) {
        var answers = new HashMap<>(plan.answers());
        answers.put(4,alternative);
        return new Plan(plan.scenario(),plan.conditions(),answers,plan.changes(),plan.hours(),
                plan.directions(),plan.life().withTrial());
    }

    private Plan replace(Plan plan, Moment moment, String alternative) {
        if (moment.decision() == null || alternative.equals(moment.selected()) ||
                moment.decision().options().stream().noneMatch(o -> o.id().equals(alternative)))
            throw new IllegalArgumentException("not an alternative at this month");
        var answers = new HashMap<>(plan.answers());
        answers.put(moment.month(), alternative);
        return new Plan(plan.scenario(),plan.conditions(),answers,plan.changes(),plan.hours(),plan.directions(),plan.life());
    }

    private Totals extend(Simulation.Journey journey, Plan plan, int at, int years, long seed, State before) {
        var changes = new HashMap<>(plan.changes());
        changes.put(at+1,seed);
        var branch = new Plan(plan.scenario(),plan.conditions(),plan.answers(),changes,plan.hours(),plan.directions(),plan.life());
        var events = engine.play(journey,branch,years*12,years,false).events();
        var end = events.get(events.size()-1).after();
        var life = end.life();
        var from = before.life();
        // 统计分岔月至终点的时间与压力。余额是期末存量，不能当作这段期间的收入。
        Resources resources = life == null ? null : new Resources(
                life.totalSpare() - (from==null ? 0 : from.totalSpare()),
                life.totalFamily() - (from==null ? 0 : from.totalFamily()),
                life.highStressMonths() - (from==null ? 0 : from.highStressMonths()),
                life.balance(), (end.direction()==null ? "" : end.direction()+" · ")+life.phase());
        return new Totals(end.completed() - before.completed(),end.hoursSpent() - before.hoursSpent(),
                end.restMonths() - before.restMonths(), end.setbacks() - before.setbacks(),
                end.costs() - before.costs(), end.meetings() - before.meetings(), resources);
    }

    private static Summary summarize(List<Totals> samples) {
        var counts = new TreeMap<Integer,Integer>();
        for (var t : samples) counts.merge(t.stages, 1, Integer::sum);
        return new Summary(counts, range(samples, Totals::hours), range(samples, Totals::rests),
                range(samples, Totals::stages), range(samples, Totals::setbacks), range(samples, Totals::costs),
                range(samples, Totals::meetings), living(samples));
    }

    private static LifeSummary living(List<Totals> samples) {
        if(samples.get(0).life==null) return null;
        var phases = new TreeMap<String,Integer>();
        for (var t:samples) phases.merge(t.life.phase,1,Integer::sum);
        Money money=null;
        if(samples.get(0).life.balance!=null){
            long[] amounts=samples.stream().mapToLong(t->t.life.balance).sorted().toArray();
            money=new Money(amounts[0],(amounts[SIZE/2-1]+amounts[SIZE/2])/2.0,amounts[SIZE-1]);
        }
        return new LifeSummary(range(samples,t->t.life.spare),range(samples,t->t.life.family),
                range(samples,t->t.life.highStress),money,phases);
    }

    private static Range range(List<Totals> samples, java.util.function.ToIntFunction<Totals> metric) {
        int[] values = samples.stream().mapToInt(metric).sorted().toArray();
        return new Range(values[0], (values[values.length/2 - 1] + values[values.length/2]) / 2.0, values[values.length-1]);
    }

    // 只展示差异有代表性的实例。合并相同汇总，避免暗示一定有三个结局。
    private static List<Pair> representatives(List<Pair> samples) {
        var sorted = samples.stream().sorted(Comparator
                .comparingInt((Pair p) -> p.alternative == null ? p.original.stages :
                        p.original.life==null ? p.alternative.stages-p.original.stages :
                                p.alternative.life.spare-p.original.life.spare)
                .thenComparingInt(p -> p.original.hours)
                .thenComparingInt(p -> p.original.rests)
                .thenComparingInt(p -> p.original.setbacks)).toList();
        var examples = new ArrayList<Pair>();
        for (int index : new int[]{SIZE/2,0,SIZE-1}) {
            var p = sorted.get(index);
            if (examples.stream().noneMatch(e -> e.original.equals(p.original) && Objects.equals(e.alternative,p.alternative) && Objects.equals(e.trial,p.trial)))
                examples.add(p);
        }
        return List.copyOf(examples);
    }
}
