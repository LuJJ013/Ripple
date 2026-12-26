package com.jjlu.whatif.simulation;

import java.util.stream.Stream;

public record Origin(String age, String present, String wish, String question) {
    public boolean valid() {
        return Stream.of(age, present, wish, question).allMatch(s -> s != null && s.length() <= 600)
                && Stream.of(age, present, wish, question).anyMatch(s -> !s.isBlank())
                && (age.isEmpty() || (age.matches("[0-9]{1,3}") && Integer.parseInt(age) <= 125));
    }

    String focus() {
        if (!wish.isBlank()) return wish;
        if (!question.isBlank()) return question;
        return present.isBlank() ? "找一件愿意一直做下去的事" : present;
    }
}
