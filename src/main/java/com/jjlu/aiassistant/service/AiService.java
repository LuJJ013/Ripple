package com.jjlu.aiassistant.service;

import com.jjlu.aiassistant.dto.DeepSeekRequest.Message;
import java.util.List;

public interface AiService {
    String chat(List<Message> messages);

    default String chat(String message) {
        return chat(List.of(new Message("user", message)));
    }
}
