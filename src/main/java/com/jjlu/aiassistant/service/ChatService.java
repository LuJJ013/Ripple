package com.jjlu.aiassistant.service;

import org.springframework.stereotype.Service;

import com.jjlu.aiassistant.dto.ChatDTO;
@Service
public class ChatService {


    private final AiService aiService;


    public ChatService(AiService aiService){
        this.aiService = aiService;
    }



    public String chat(ChatDTO dto){

        return aiService.chat(
                dto.getMessage()
        );

    }

}
