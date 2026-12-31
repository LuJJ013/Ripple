package com.jjlu.ripple;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import com.jjlu.ripple.Monday.Resident;

/** Residents move with the clock even if the driver did not visit their street. */
final class Neighborhood {
    private record Walk(String name, String from, String to, int change, String before, String after) {
        Resident at(int minute) {
            boolean moved=minute>=change;
            return new Resident(name,moved?to:from,moved?after:before);
        }
    }
    private static final List<Walk> WALKS=List.of(
        new Walk("早餐摊主","street","park",600,"把第一锅热豆浆搬到了站牌旁。","靠着树，终于喝上自己留的半杯豆浆。"),
        new Walk("骑车的邮差","street","studio",810,"在树下把信件按门牌排好。","送来了照相馆最后一封挂号信。"),
        new Walk("退休教师","park","print",920,"在长椅上给旧讲义勘误。","借了支红笔，给复印件补上一个逗号。"),
        new Walk("穿帆布鞋的学生","metro","park",1050,"把单词本翻到折角那页。","把书包放在脚边，停下来听吉他。"),
        new Walk("快递员","flower","street",730,"从花店搬走几只空纸箱。","在树荫下重新系紧车上的绑带。"),
        new Walk("带小狗的人","park","flower",950,"解开缠在长椅上的牵引绳。","小狗在门边闻了一圈。"),
        new Walk("穿灰外套的奶奶","flower","studio",780,"问小满有没有白色的桔梗。","把一小束白花放在柜台边。"),
        new Walk("修表匠","studio","street",1090,"替秦伯校准墙上的钟。","在站牌下对了两次表。"),
        new Walk("背纸筒的女孩","print","metro",860,"挑了一张带纹理的厚纸。","把纸筒横过来，小心地过闸机。"),
        new Walk("夜班护士","park","metro",1140,"在树下补了一小会儿觉。","一边下楼，一边把长发扎起来。"),
        new Walk("卖报人","metro","print",900,"在出口摊开今天的晚报。","问白姨借一卷打包绳。"),
        new Walk("穿校服的男孩","print","flower",990,"望着打印机里吐出来的试卷。","低头数了数手里的零钱。"),
        new Walk("面包师","studio","park",1010,"从橱窗里找出一张旧合照。","掰开面包，自己坐在岸边吃。"),
        new Walk("保洁员","metro","street",1170,"收拾入口旁被风吹乱的落叶。","把排水口的树叶扫到一边。")
    );
    static List<Resident> localsAt(int now,Set<String> marks){
        List<Resident> people=new ArrayList<>();
        boolean portrait=marks.contains("portrait") && now>=1100 && now<1120;
        people.add(new Resident("林小满","flower",portrait?"把向日葵抱在胸前，看向秦伯。":
                marks.contains("repair")?"试了试修好的脚轮。":marks.contains("rack")?"在给收好的花盆套纸袋。":"在给最后一枝向日葵剪去多余的叶子。"));
        people.add(new Resident("秦伯",portrait?"flower":"studio",portrait?"举起了那台旧相机。":"一张一张地取下橱窗里的老照片。"));
        people.add(new Resident("白姨","print",marks.contains("late")?"在柜台旁摊开阿澈的谱纸。":"正在给机器换墨。"));
        people.add(new Resident("叶宁","metro","在给路人指河边的近路。"));
        people.add(new Resident("周屿",now<1080?"park":"street",now<1080?"对着江面画一盏旧路灯。":"翻开手机，确认末班地铁的时间。"));
        people.add(new Resident("阿澈","park",marks.contains("late")?"合上琴盒，准备晚点去取印好的手稿。":"在长椅旁调试一把吉他。"));
        WALKS.forEach(w->people.add(w.at(now)));
        return people;
    }
}
