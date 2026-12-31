package com.jjlu.ripple;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Stateless replay. The only save input is a chronological list of performed gestures. */
public final class Monday {
    static final int SHIFT = 21*60+39, ON_TIME = SHIFT+1, LAST_TRAIN = 21*60+56;
    static final List<String> DISTRICT = List.of("room","street","flower","studio","print","metro","park");
    private static final int[][] XY = {{0,0},{1,1},{2,1},{2,2},{1,2},{0,3},{3,2}};

    public record Action(String id,String label,int until,String consequence) {}
    public record Clue(String id,String place,int at,String text) {}
    public record Resident(String name,String location,String sight) {}
    public record View(String place,int time,List<Action> options,List<Clue> clues,Set<String> marks,
                       List<Resident> people,boolean atStop,AfterHours.Reel reel) {}

    private String place="room";
    private int now=450;
    private final Set<String> marks=new HashSet<>();
    private final List<Clue> clues=new ArrayList<>();
    private AfterHours.Reel reel;

    public static View replay(List<String> steps) {
        if(steps==null || steps.size()>240) throw new IllegalArgumentException();
        var day=new Monday();
        for(String id: steps) day.take(id);
        return new View(day.place,day.now,day.actions(),day.clues,day.marks,
                day.neighbors(),day.now>=day.arrival(),day.reel);
    }

    private int arrival() {
        // Two ways of saving closing time affect the same trolley. No double savings.
        return 21*60+42 - (marks.contains("repair")?3:marks.contains("rack")?2:0);
    }

    private void take(String id) {
        if(id==null || id.length()>26) throw new IllegalArgumentException();
        Action a=actions().stream().filter(action->action.id.equals(id)).findFirst()
                .orElseThrow(IllegalArgumentException::new);
        now=a.until;
        if(id.startsWith("go-")) place=id.substring(3);
        else if(id.equals("shift")) place="cab";
        else if(id.equals("depart")) {
            reel=AfterHours.resolve(now,arrival(),marks);
            place="night";
        } else if(!id.startsWith("skip-") && !id.equals("wait")) {
            if(marks.add(id)) clues.add(new Clue(id,place,now,a.consequence));
        }
    }

    private int travel(String target) {
        var here=XY[DISTRICT.indexOf(place)];
        var there=XY[DISTRICT.indexOf(target)];
        return 4+5*(Math.abs(here[0]-there[0])+Math.abs(here[1]-there[1]));
    }

    private void add(List<Action> list,String id,String label,int cost,String line) {
        int end=now+cost;
        if(end<=SHIFT && !marks.contains(id)) list.add(new Action(id,label,end,line));
    }

    private List<Action> actions() {
        List<Action> list=new ArrayList<>();
        if(reel!=null) return list;
        if(place.equals("cab")){
            if(marks.contains("passage") && !marks.contains("tell"))
                list.add(new Action("tell","告诉他近路",now,"我指了指河边那扇小门。他把地图放大，又确认了一遍。"));
            if(now<ON_TIME+5)
                list.add(new Action("wait","再等一分钟",now+1,""));
            list.add(new Action("depart","关门发车",Math.max(now,ON_TIME),""));
            return list;
        }
        switch(place){
            case "room" -> {
                add(list,"calendar","翻开台历",0,"星期一。红笔圈着今晚的末班车，明天起我就要换线路了。");
                add(list,"photo","翻到背面",0,"背面浮起一行铅笔字。那天我走了以后，长椅上的人又坐了多久？");
                add(list,"radio","听听天气",1,"沿江一带晚上有雨。带伞，也别忘了看看身后。");
            }
            case "street" -> {
                add(list,"board","看站牌",0,"沿江路末班车 21:40。到地铁站要开十二分钟。");
                add(list,"crossing","看看斑马线",3,"过了路口，花店和老照相馆挨在一起。那只蓝色花架有个轮子总是卡住。");
                add(list,"bench","在长椅坐坐",8,"从这里望过去，打印店的灯箱隐在树后。一张招贴上画着把吉他。");
            }
            case "flower" -> {
                add(list,"sign","看营业牌",0,"每天 21:30 打烊。小满说，收花架要四分钟，走到站台还要八分钟。");
                add(list,"wheel","蹲下看看轮子",2,"左边的轮子松了。隔壁白姨开打印店，柜台上常年放着一只橙色工具箱。");
                if(marks.contains("tool") && !marks.contains("rack"))
                    add(list,"repair","拧紧脚轮",14,"花架终于能一把推回去了。收店只用一分钟，我顺手把扳手还了。");
                if(!marks.contains("repair") && now<=21*60+20)
                    add(list,"rack","帮忙收花架",Math.max(now,20*60+50)+7-now,
                            "我把外排花盆抱进店里。小满打烊时只需要再收两分钟。");
                if(now<17*60)
                    add(list,"invite","替小满捎句话",3,"小满想在照相馆歇业前拍张照。她把向日葵包好，让我傍晚六点前去问问秦伯。");
            }
            case "studio" -> {
                add(list,"notice","读歇业启事",0,"今天是老照相馆最后一天。明早秦伯会回来取下招牌。");
                add(list,"roll","看看相机",1,"胶卷还剩一格。秦伯常从江边走回家，下雨时他会去站台躲一阵。");
                if(marks.contains("invite") && now<18*60)
                    add(list,"portrait","约好傍晚的合影",4,"秦伯把最后一格留给花店。约在 18:20，花架旁，不必特意换衣服。");
            }
            case "print" -> {
                add(list,"tool","借一把扳手",4,"白姨翻出一把小扳手。正合花店那只脚轮的尺寸。");
                add(list,"poster","翻看传单",1,"白姨说，平常十点就关门。要是桥洞下的阿澈愿意来印谱子，她可以晚点走。");
                if(marks.contains("song") && now<20*60+30)
                    add(list,"late","把手稿交给白姨",6,"白姨把谱纸压平，答应开到晚上十点半，等阿澈来取。");
            }
            case "metro" -> {
                add(list,"train","读末班时刻",0,"地铁 21:56 发车。从大门走到站台要三分钟。");
                add(list,"passage","跟着叶宁走小门",5,"志愿者叶宁带我走了一遍河边入口。下车后走一分钟就到站台，今晚可以告诉后座的乘客。");
                add(list,"map","看看街区图",1,"地铁站出来往北，是一家小打印店。沿江走还能回到公园。");
            }
            case "park" -> {
                add(list,"listen","坐到树下",8,"阿澈弹错了一个音，自己先笑了。他把一页写满铅笔印的纸从琴盒里拿出来。");
                if(now<20*60)
                    add(list,"song","帮阿澈带手稿",3,"夜里桥下会漏雨。阿澈想把手稿多印一份，让我交给打印店的白姨。");
                add(list,"river","望向对岸",3,"河面上有两道桥影。靠近地铁站的那道下面，藏着一扇小门。");
            }
            default -> throw new IllegalArgumentException();
        }
        if(now<21*60+20){
            for(String target:DISTRICT){
                if(target.equals(place)) continue;
                int end=now+travel(target);
                if(end<=21*60+25) list.add(new Action("go-"+target,target,end,""));
            }
            for(int time:List.of(12*60,16*60+30,18*60+20,20*60+50))
                if(time>now) list.add(new Action("skip-"+time,"等到",time,""));
        }
        list.add(new Action("shift","去接末班车",SHIFT,""));
        return list;
    }

    private List<Resident> neighbors(){
        if(!DISTRICT.contains(place)) return List.of();
        List<Resident> present=new ArrayList<>();
        for(var neighbor:Neighborhood.localsAt(now,marks)){
            if(neighbor.location.equals(place)) present.add(neighbor);
        }
        return present;
    }
}
