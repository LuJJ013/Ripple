package com.jjlu.aiassistant.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@ConditionalOnProperty(name = "assistant.open.browser", havingValue = "true")
public class BrowserLauncher {
    private static final Logger log = LoggerFactory.getLogger(BrowserLauncher.class);

    @EventListener
    public void open(ApplicationReadyEvent event) {
        var context = (ServletWebServerApplicationContext) event.getApplicationContext();
        String url = "http://127.0.0.1:" + context.getWebServer().getPort() + "/";
        log.info("AI Assistant: {}", url);
        try {
            var browser = new ProcessBuilder("explorer.exe", url);
            browser.environment().remove("DEEPSEEK_API_KEY");
            browser.environment().remove("JWT_SECRET");
            browser.start();
        } catch (IOException ex) {
            log.warn("请手动打开 {}", url);
        }
    }
}
