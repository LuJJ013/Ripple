package com.jjlu.ripple;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Shared, minute-accurate clock for the route, the last train and chance encounters. */
public final class AfterHours {
    public record Frame(int at,String where,String image,String title,String line) {}
    public record Footstep(int at,String person,String line) {}
    public record Reel(int depart,int arrival,int platform,boolean boarded,boolean caught,boolean encounter,
                       boolean printVisit,String shelter,String print,String caption,String tomorrow,
                       List<Frame> frames,List<Footstep> tracks) {}

    private static String time(int minute) {
        return "%02d:%02d".formatted(minute/60,minute%60);
    }

    static Reel resolve(int leave,int flowerAt,Set<String> marks) {
        int stopAt=leave+12;
        int walk=marks.contains("tell")?1:3;
        int platform=stopAt+walk;
        boolean boarded=flowerAt<=leave;
        boolean caught=platform<=Monday.LAST_TRAIN;
        boolean portrait=marks.contains("portrait");
        // Qin walks past the shelter to use his last exposure, unless he already took it.
        int qinAt=21*60+44;
        int flowerLeaves=boarded?leave:flowerAt+9;
        boolean encounter=!portrait && !boarded && flowerAt<=qinAt && flowerLeaves>=qinAt;
        int copierAt=platform+7;
        int close=marks.contains("late")?22*60+30:22*60;
        boolean printVisit=!caught && copierAt<close;
        String shelter=encounter?"meeting":!portrait?"alone":boarded?"stop":"waiting";
        List<Frame> frames=new ArrayList<>();
        List<Footstep> tracks=new ArrayList<>();
        if(portrait){
            frames.add(new Frame(1100,"花店门口","portrait","关店前的约定",
                    "秦伯提早拍掉了最后一格。小满笑得太用力，向日葵差点碰到镜头。"));
            tracks.add(new Footstep(1100,"秦伯","应小满的邀请，带着最后一格胶卷去了花店。"));
        }
        String closing=marks.contains("repair")?"轮子顺了，收店只花了一分钟。":
                marks.contains("rack")?"有人帮过忙，剩下的花盆两分钟就收好了。":"蓝花架的轮子又卡住了。收店用了四分钟。";
        tracks.add(new Footstep(1290,"林小满",closing+"走到站台还需要八分钟。"));
        tracks.add(new Footstep(flowerAt,"林小满",boarded?"在关门前赶上了车。":"车刚走，决定在这里避一会儿雨。"));
        frames.add(new Frame(leave,"沿江路 · 末班车",boarded?"seat":"shutter",
                boarded?"那朵向日葵上了车":"车门合上了",
                boarded?(flowerAt<=Monday.ON_TIME?closing:"她赶上了你多等的这班车。")+"小满找了个靠窗的座位，把花抱在怀里。":
                "你驶过第一个路口时，后视镜里只剩下雨。"+closing+"小满在 "+time(flowerAt)+" 才到站。"));
        frames.add(new Frame(1305,"沿江路 · 站台",shelter,
                encounter?"最后一格胶卷":portrait?(boarded?"一张空长椅":"熟悉的灯光"):"相机没有响",
                encounter?"秦伯来躲雨，小满把花递向他。他摆了摆手，退后两步。雨声里响起一声快门。":
                portrait?"秦伯留在店里洗傍晚的照片。"+(boarded?"站台上，只有雨落在空长椅上。":"小满坐在长椅上，想起傍晚那张照片。"):
                "秦伯独自坐了一会儿。相机里还剩一格，他没有按下快门。"));
        tracks.add(new Footstep(1305,"秦伯",encounter?"用最后一格胶卷拍了长椅上的小满。":portrait?
                "在照相馆冲洗花店的人像。":"在空长椅上避雨，把胶卷留到了明天。"));
        tracks.add(new Footstep(stopAt,"周屿","公交行驶十二分钟。"+(walk==1?"按你的提醒，走了河边小门。":"从正门往站台走。")));
        tracks.add(new Footstep(platform,"周屿",caught?"赶上 21:56 的末班地铁。":"站台上已经没有车。"));
        frames.add(new Frame(platform,"江湾地铁站",caught?"train":"miss",
                caught?"门在身后合上":"最后两点红光",
                "公交开了十二分钟。"+(walk==1?"周屿走了你说的近路，只用一分钟。":"周屿从正门走了三分钟。")+
                (caught?"他上了 21:56 的末班地铁，手里的画稿还攥得很紧。":"21:56 的末班地铁已经开走。他把画稿收进外套，转身走进雨里。")));
        if(printVisit){
            frames.add(new Frame(copierAt,"白姨的打印店","visit","还有一盏灯",
                    "周屿路过时，白姨还在等阿澈取谱子。他把被雨打湿的画稿摊开，一幅老街的画慢慢从机器里吐出来。"));
            tracks.add(new Footstep(copierAt,"周屿","白姨还没打烊，替他留了一份画稿的副本。"));
        }
        if(marks.contains("late")) tracks.add(new Footstep(1335,"阿澈","从白姨手里接过新印的谱子。"));
        tracks.add(new Footstep(close,"白姨",marks.contains("late")?"手稿送到了，等阿澈取完才关灯。":"十点整，关掉了店门口的灯。"));
        tracks.add(new Footstep(1316,"叶宁","送走今天最后一班地铁。"));
        tracks.sort(java.util.Comparator.comparingInt(Footstep::at));
        String print=encounter?"meeting":portrait?"portrait":printVisit?"visit":boarded?"seat":"alone";
        String caption=encounter?"雨棚下的向日葵":portrait?"花架旁的笑脸":printVisit?"夜里的复印件":
                boarded?"靠窗的座位":"没用完的胶卷";
        String tomorrow=(encounter?"小满推开照相馆的门。柜台上有一张昨夜的照片，她很久都没舍得装进信封。":
                portrait?"小满把傍晚的照片夹在花架上。秦伯路过，笑着替她把相纸扶正。":
                "秦伯往江边走去。相机里还剩最后一格，他想等一等早班车。")+
                (printVisit?" 白姨把周屿的老街速写贴在了打印店门口。":caught?" 周屿带着那张没淋湿的画稿，又坐上了地铁。":" 周屿摊开昨晚的画稿。雨在纸角晕开了一小片灰蓝。");
        return new Reel(leave,flowerAt,platform,boarded,caught,encounter,printVisit,shelter,print,caption,
                tomorrow,List.copyOf(frames),List.copyOf(tracks));
    }
}
