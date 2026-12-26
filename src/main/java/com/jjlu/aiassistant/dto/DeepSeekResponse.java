package com.jjlu.aiassistant.dto;

import java.util.List;

public record DeepSeekResponse(List<Choice> choices) {
    public record Choice(Message message) {}
    public record Message(String content) {}
}
