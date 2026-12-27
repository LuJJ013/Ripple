package com.jjlu.whatif;

import com.fasterxml.jackson.databind.JsonNode;
import com.jjlu.whatif.simulation.Origin;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** 问题和可写入的选项由本机维护，大模型只改写问题。 */
public final class Interview {
    private static final Pattern JOB = Pattern.compile("求职|找工作|换工作|换份工作|换个工作|辞掉工作|转行|应聘|回(?:老家|家乡|乡)工作|辞职|跳槽|换岗|转岗|换行业|面试|入职|录用|就业|offer", Pattern.CASE_INSENSITIVE);
    private static final Pattern HOURS = Pattern.compile("(?:每周|一周)\\s*(?:大约|大概|只有|最多|至少)?\\s*(?:可以|能|有|可)?\\s*(?:投入|拿出|抽出|安排|用|留出)?\\s*([1-9][0-9]?|[一二两三四]?十[一二三四五六七八九]?|[一二两三四五六七八九])\\s*(?:个)?小时");
    public record Question(String key, String prompt, String effect) {}
    public record Plan(List<Question> questions, Integer statedHours, boolean ai) {}

    private static int parseHours(String value) {
        if (Character.isDigit(value.charAt(0))) return Integer.parseInt(value);
        String digits="零一二三四五六七八九";
        String normalized=value.replace('两','二');
        int ten=normalized.indexOf('十');
        if (ten<0) return digits.indexOf(normalized);
        int tens=ten==0 ? 1 : digits.indexOf(normalized.charAt(0));
        int ones=ten==normalized.length()-1 ? 0 : digits.indexOf(normalized.charAt(ten+1));
        return tens*10+ones;
    }

    static Plan plan(Origin origin) {
        String focus = (origin.wish() + " " + origin.question()).strip();
        if (focus.isBlank()) focus = origin.present();
        var matcher = HOURS.matcher(String.join("，", origin.present(), origin.wish(), origin.question()));
        Integer hours = null;
        if (matcher.find()) {
            int candidate = parseHours(matcher.group(1));
            if (candidate <= 40 && !matcher.find()) hours = candidate;
        }
        var questions = new ArrayList<Question>();
        if (JOB.matcher(focus).find()) {
            questions.add(new Question("job","关于下一份工作，你目前走到哪一步了？",
                    "决定先了解岗位、准备沟通，还是核对已有的录用条件。"));
        } else {
            String subject = focus.contains("钢琴") ? "弹钢琴" : focus.contains("编程") || focus.contains("开源")
                    ? "动手写代码" : "这件事";
            questions.add(new Question("skill","对" + subject + "，你已经有多少实践经验？",
                    "影响起始熟练度和最早能够尝试的挑战。"));
        }
        if (hours == null) questions.add(new Question("hours","一周里，你通常能为这个计划留出多少时间？",
                "影响每月可投入的时间。每周不足 4 小时不会出现付费选项。"));
        questions.add(new Question("priority","如果原来的安排和新机会发生冲突，你更想保留什么？",
                "影响人物面对机会时的主动程度，以及是否优先休息。"));
        return new Plan(List.copyOf(questions), hours, false);
    }

    static Plan adapt(Plan original, JsonNode response) {
        var updated = new ArrayList<Question>();
        for (var q : original.questions()) {
            String prompt = response.path(q.key()).asText("").strip();
            if (prompt.length()<6 || prompt.length()>65 || !prompt.endsWith("？")
                    || prompt.contains("\n") || prompt.contains("http") || prompt.contains("@")
                    || prompt.indexOf('？') != prompt.length()-1) return original;
            updated.add(new Question(q.key(),prompt,q.effect()));
        }
        return new Plan(List.copyOf(updated),original.statedHours(),true);
    }
}
