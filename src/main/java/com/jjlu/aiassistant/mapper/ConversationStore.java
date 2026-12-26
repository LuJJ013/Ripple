package com.jjlu.aiassistant.mapper;

import com.jjlu.aiassistant.dto.DeepSeekRequest.Message;
import com.jjlu.aiassistant.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Repository
public class ConversationStore {
    private final JdbcTemplate db;
    private static final String OWNER = "user_id = (SELECT id FROM `user` WHERE username = ?)";
    private static final RowMapper<Message> MESSAGE = (rs, i) ->
            new Message(rs.getString("role_name"), rs.getString("content"));

    public ConversationStore(JdbcTemplate db) {
        this.db = db;
    }

    public record Conversation(String id, String title, LocalDateTime updatedAt) {}

    public List<Conversation> list(String owner) {
        return db.query("SELECT id, title, updated_at FROM conversation WHERE " + OWNER
                        + " ORDER BY updated_at DESC",
                (rs, i) -> new Conversation(rs.getString(1), rs.getString(2),
                        rs.getObject(3, LocalDateTime.class)), owner);
    }

    private BusinessException missing() {
        return new BusinessException(HttpStatus.NOT_FOUND, "会话不存在");
    }

    public long version(String owner, String id) {
        return db.queryForList("SELECT version FROM conversation WHERE id = ? AND " + OWNER,
                Long.class, id, owner).stream().findFirst().orElseThrow(this::missing);
    }

    private static final String MESSAGES = """
            SELECT m.role_name, m.content FROM message m
            JOIN conversation c ON c.id = m.conversation_id WHERE c.id = ? AND
            """ + OWNER;

    public List<Message> history(String owner, String id) {
        version(owner, id);
        return db.query(MESSAGES + " ORDER BY m.id", MESSAGE, id, owner);
    }

    public List<Message> recent(String owner, String id) {
        // 最多取最近十轮，按整轮裁剪，避免长回复挤占上下文。
        var rows = db.query(MESSAGES + " ORDER BY m.id DESC LIMIT 20", MESSAGE, id, owner);
        int count = 0;
        int remaining = 32000;
        while (count + 1 < rows.size()) {
            remaining -= rows.get(count).content().length() + rows.get(count + 1).content().length();
            if (remaining < 0) break;
            count += 2;
        }
        var messages = rows.subList(0, count);
        Collections.reverse(messages);
        return messages;
    }

    @Transactional
    public String save(String owner, String id, long version, String text, String reply) {
        if (id == null) {
            id = UUID.randomUUID().toString();
            int inserted = db.update("""
                    INSERT INTO conversation (id, user_id, title, updated_at)
                    SELECT ?, id, LEFT(?, 36), NOW(6) FROM `user` WHERE username = ?
                    """, id, text, owner);
            if (inserted == 0) throw missing();
        } else {
            int updated = db.update("UPDATE conversation SET version = version + 1, updated_at = NOW(6)"
                    + " WHERE id = ? AND version = ? AND " + OWNER, id, version, owner);
            if (updated == 0) {
                throw new BusinessException(HttpStatus.CONFLICT, "会话已变化，请刷新后重试");
            }
        }
        db.update("""
                INSERT INTO message (conversation_id, role_name, content)
                VALUES (?, 'user', ?), (?, 'assistant', ?)
                """, id, text, id, reply);
        return id;
    }

    public void delete(String owner, String id) {
        if (db.update("DELETE FROM conversation WHERE id = ? AND " + OWNER, id, owner) == 0) {
            throw missing();
        }
    }
}
