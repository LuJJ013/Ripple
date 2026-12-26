package com.jjlu.aiassistant.service;

import org.springframework.stereotype.Service;

import com.jjlu.aiassistant.dto.ChatDTO;
import com.jjlu.aiassistant.exception.BusinessException;
import org.springframework.util.StringUtils;
@Service
public class ChatService {


    private final AiService aiService;


    public ChatService(AiService aiService){
        this.aiService = aiService;
    }



    public String chat(ChatDTO dto){

        if (!StringUtils.hasText(dto.getMessage())) {
            throw new BusinessException("消息不能为空");
        }
        return aiService.chat(dto.getMessage());
    }
}
