package com.jjlu.aiassistant;

import com.jjlu.aiassistant.util.JwtUtil;
import com.jjlu.aiassistant.util.UserContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "JWT_SECRET=test-only-0123456789abcdef0123456789abcdef")
@AutoConfigureMockMvc
class AiAssistantApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired JwtUtil jwt;

    @Test
    void acceptsBothTokenFormatsAndCleansContext() throws Exception {
        for (String prefix : new String[]{"", "Bearer "}) {
            mvc.perform(get("/user/current").header("Authorization", prefix + jwt.generateToken("alice")))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data").value("alice"));
            assertNull(UserContext.getUsername());
        }
    }

    @Test
    void rejectsMissingAndInvalidTokens() throws Exception {
        mvc.perform(get("/user/current")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
        mvc.perform(get("/user/current").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }
}
