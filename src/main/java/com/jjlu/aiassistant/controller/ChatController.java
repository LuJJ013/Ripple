package com.jjlu.aiassistant.controller;

import com.jjlu.aiassistant.common.Result;
import com.jjlu.aiassistant.dto.ChatDTO;
import com.jjlu.aiassistant.dto.DeepSeekRequest.Message;
import com.jjlu.aiassistant.mapper.ConversationStore.Conversation;
import com.jjlu.aiassistant.service.ChatService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/chat")
public class ChatController {
    private final ChatService chat;

    public ChatController(ChatService chat) {
        this.chat = chat;
    }

    @PostMapping("/send")
    public Result<String> send(@RequestBody ChatDTO dto) {
        return Result.success(chat.chat(dto));
    }

    @GetMapping("/conversations")
    public Result<List<Conversation>> list() {
        return Result.success(chat.list());
    }

    @GetMapping("/conversations/{id}")
    public Result<List<Message>> history(@PathVariable String id) {
        return Result.success(chat.history(id));
    }

    @PostMapping({"/conversations", "/conversations/{id}"})
    public Result<ChatService.Turn> send(@PathVariable(required = false) String id,
                                         @RequestBody ChatDTO dto) {
        return Result.success(chat.send(id, dto));
    }

    @DeleteMapping("/conversations/{id}")
    public Result<Void> delete(@PathVariable String id) {
        chat.delete(id);
        return Result.success(null);
    }
}
