package com.jjlu.aiassistant.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jjlu.aiassistant.common.Result;
import com.jjlu.aiassistant.dto.ChatDTO;
import com.jjlu.aiassistant.service.ChatService;

@RestController
@RequestMapping("/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @PostMapping("/send")
    public Result<String> send(
        @RequestBody ChatDTO dto  ){
            return Result.success(chatService.chat(dto));
        }
}
