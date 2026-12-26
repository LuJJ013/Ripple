package com.jjlu.aiassistant;

import com.jjlu.aiassistant.dto.ChatDTO;
import com.jjlu.aiassistant.dto.DeepSeekRequest.Message;
import com.jjlu.aiassistant.exception.BusinessException;
import com.jjlu.aiassistant.service.AiService;
import com.jjlu.aiassistant.service.ChatService;
import com.jjlu.aiassistant.util.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "JWT_SECRET=test-only-0123456789abcdef0123456789abcdef",
        "spring.datasource.url=jdbc:h2:mem:history;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.sql.init.mode=always"
})
class ConversationTests {
    @Autowired JdbcTemplate db;
    @Autowired ChatService chat;
    @MockitoBean AiService ai;

    @AfterEach
    void clear() {
        UserContext.remove();
    }

    @Test
    void savesCompleteTurnsAndEnforcesOwnership() {
        db.update("INSERT INTO `user` (username,password) VALUES ('alice','x'),('bob','x')");
        UserContext.setUsername("alice");
        var dto = new ChatDTO();
        dto.setMessage("first");
        when(ai.chat(anyList())).thenReturn("one", "two").thenThrow(new BusinessException("offline"));
        String id = chat.send(null, dto).id();
        dto.setMessage("second");
        chat.send(id, dto);
        verify(ai).chat(List.of(new Message("user", "first"), new Message("assistant", "one"),
                new Message("user", "second")));
        assertThrows(BusinessException.class, () -> chat.send(id, dto));
        assertEquals(4, chat.history(id).size());
        UserContext.setUsername("bob");
        assertTrue(chat.list().isEmpty());
        assertThrows(BusinessException.class, () -> chat.history(id));
        assertThrows(BusinessException.class, () -> chat.send(id, dto));
        assertThrows(BusinessException.class, () -> chat.delete(id));
        UserContext.setUsername("alice");
        chat.delete(id);
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM message", Integer.class));
    }
}
