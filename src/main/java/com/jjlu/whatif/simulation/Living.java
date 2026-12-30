package com.jjlu.whatif.simulation;

import static com.jjlu.whatif.simulation.LifeConfig.n;

/** 每次重放单独核算。金额来自已确认的假设，游戏里的工具点不换算成人民币。 */
public final class Living {
    public record Detail(Scenario scene,String phase,String memory,int memoryMonth,int skill,int stress,
                  Long balance,int familyHours,int spareHours,Integer income,int usedHours,
                  int commuteHours,int shortage,int totalSpare,int totalFamily,int highStressMonths) {}

    private final LifeConfig config;
    private final Conditions rules;
    private final Arc[] arcs=new Arc[2];
    private final int[] skill=new int[2], failed=new int[2];
    private final Scenario[] scenes;
    private final String[] subjects;
    private int side=-1;
    private int totalSpare, totalFamily, highStressMonths;
    private int stress, work, capacity, family, commute, spare, shortage, weeks;
    private Long balance;
    private int memoryMonth;
    private String memory="";

    Living(PathEngine.Plan plan, Origin origin) {
        config=plan.life();
        rules=plan.conditions();
        scenes=plan.directions()==null? new Scenario[]{plan.scenario(),plan.scenario()} :
                new Scenario[]{config.a(),config.b()};
        subjects=plan.directions()==null ? new String[]{origin.focus()} :
                new String[]{plan.directions().a().name(),plan.directions().b().name()};
        if(config.savings()!=null && config.income()!=null && config.expenses()!=null)
            balance=Long.valueOf(config.savings());
        if(plan.directions()==null) activate(0,1);
    }

    int activate(int next,int m){
        side=next;
        if(arcs[side]==null){
            arcs[side]=new Arc(scenes[side],rules,m,subjects[side]);
            skill[side]=arcs[side].initialPreparation()*4;
        }
        return Math.min(7,arc().initialPreparation()+arc().experience()+skill[side]/25);
    }
    boolean visited(int next){return arcs[next]!=null;}
    Arc arc(){return side<0?null:arcs[side];}
    Scenario scene(){return side<0?null:scenes[side];}
    int begin(int weekly, int periods){
        weeks=periods;
        work=0;
        int pool=weekly*weeks;
        commute=Math.min(pool, n(config.commute())*weeks);
        int left=pool-commute;
        family=Boolean.TRUE.equals(config.family()) ? Math.min(weeks,left) : 0;
        left-=family;
        spare=Math.min(left,n(config.reserveHours())*weeks);
        shortage=Math.max(0,(n(config.commute())+n(config.reserveHours())+
                (Boolean.TRUE.equals(config.family())?1:0))*weeks-pool);
        capacity=left-spare;
        return capacity;
    }

    // 按当月余下时间分配投入，周时间增加不会在第六小时就完全失效。
    int allocate(int requested,boolean light) {
        if(requested==1) return work=Math.min(1,capacity);
        int share=switch(requested) {
            case 2 -> 18;
            case 3 -> 30;
            case 4 -> 37;
            case 6 -> 48;
            case 12 -> 80;
            case 16 -> 90;
            default -> light ? 45 : 68;
        };
        return work=Math.min(capacity,(capacity*share+99)/100);
    }

    int gain(int nominal) {
        if(work==0) return 0;
        if(work<4) return Math.min(nominal,1);
        if(nominal==0) return 0;
        return Math.max(1,nominal + (work>=32?1:0) - (stress>=60?1:0));
    }

    int experience(){
        return arc()==null?0:Math.min(3,arc().experience()+skill[side]/40);
    }
    int stressPenalty(){return stress>=60?2:stress>=40?1:0;}
    boolean strained(){return stress>=70 || balance!=null && balance<0;}
    boolean changeRoute(){
        return side>=0 && (failed[side]>=2 || (failed[side]>=1 && strained()))
                && failed[1-side]<failed[side];
    }
    String result(boolean success,int month) {
        failed[side]=success?0:failed[side]+1;
        return arc().settle(success,month);
    }

    Detail close(int month,String action,int beforeEnergy){
        if(balance!=null){
            int extra=side<0?0:n(side==0?config.extraA():config.extraB());
            balance+=(long)config.income()-config.expenses()-extra;
        }
        int rest=spare+capacity-work;
        totalSpare+=rest;
        totalFamily+=family;
        if(side>=0 && work>0) skill[side]=Math.min(100,skill[side]+1+Math.min(5,work/10));
        int pressure=(work>=weeks*8?10:work>=weeks*4?5:work>0?1:-7)
                + (shortage>0?6:0) + (beforeEnergy<=2 && work>0?5:0)
                + (balance!=null && balance<0?5:0) + (action.equals("SETBACK")?7:0)
                - (action.equals("REST")?16:action.equals("SUCCESS")?5:0) - Math.min(6,rest/6);
        stress=Math.min(100,Math.max(0,stress+pressure));
        if(stress>=60) highStressMonths++;
        if(arc()!=null) {
            memoryMonth=arc().memoryMonth();
            memory=arc().memory();
        }
        return new Detail(scene(),arc()==null?"核对方向":arc().phase(),memory,memoryMonth,
                side<0?0:skill[side],stress,balance,family,rest,config.income(),work,commute,shortage,
                totalSpare,totalFamily,highStressMonths);
    }
}
