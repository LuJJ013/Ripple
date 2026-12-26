package com.jjlu.aiassistant.service;

import com.jjlu.aiassistant.dto.ChatDTO;
import com.jjlu.aiassistant.dto.DeepSeekRequest.Message;
import com.jjlu.aiassistant.exception.BusinessException;
import com.jjlu.aiassistant.mapper.ConversationStore;
import com.jjlu.aiassistant.mapper.ConversationStore.Conversation;
import com.jjlu.aiassistant.util.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
public class ChatService {
    private final AiService ai;
    private final ConversationStore store;

    public ChatService(AiService ai, ConversationStore store) {
        this.ai = ai;
        this.store = store;
    }

    private String validate(ChatDTO dto) {
        if (!StringUtils.hasText(dto.getMessage())) {
            throw new BusinessException("消息不能为空");
        }
        if (dto.getMessage().length() > 8000) {
            throw new BusinessException("单条消息最多 8000 个字符");
        }
        return dto.getMessage().strip();
    }

    public String chat(ChatDTO dto) {
        return ai.chat(validate(dto));
    }

    public List<Conversation> list() {
        return store.list(UserContext.getUsername());
    }

    public List<Message> history(String id) {
        return store.history(UserContext.getUsername(), id);
    }

    public void delete(String id) {
        store.delete(UserContext.getUsername(), id);
    }

    public record Turn(String id, String reply) {}

    public Turn send(String id, ChatDTO dto) {
        String text = validate(dto);
        String owner = UserContext.getUsername();
        var context = new ArrayList<Message>();
        long version = 0;
        if (id != null) {
            version = store.version(owner, id);
            context.addAll(store.recent(owner, id));
        }
        context.add(new Message("user", text));
        // 等待模型时不占用数据库事务，成功后再原子保存一轮。
        String reply = ai.chat(context);
        return new Turn(store.save(owner, id, version, text, reply), reply);
    }
}
