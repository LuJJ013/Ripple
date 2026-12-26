package com.jjlu.aiassistant.dto;

import java.util.List;

public record DeepSeekRequest(String model, List<Message> messages, boolean stream) {
    public record Message(String role, String content) {}
}
