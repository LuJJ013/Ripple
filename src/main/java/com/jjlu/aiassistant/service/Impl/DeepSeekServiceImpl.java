package com.jjlu.aiassistant.service.Impl;

import com.jjlu.aiassistant.dto.DeepSeekRequest;
import com.jjlu.aiassistant.dto.DeepSeekResponse;
import com.jjlu.aiassistant.exception.BusinessException;
import com.jjlu.aiassistant.service.AiService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.codec.CodecException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeoutException;

@Service
public class DeepSeekServiceImpl implements AiService {
    private final WebClient client;
    private final String apiKey;
    private final String model;
    private final Duration timeout;

    public DeepSeekServiceImpl(WebClient client,
            @Value("${DEEPSEEK_API_KEY:${ai.deepseek.api-key}}") String apiKey,
            @Value("${ai.deepseek.base-url}") String baseUrl,
            @Value("${DEEPSEEK_MODEL:${ai.deepseek.model}}") String model,
            @Value("${ai.deepseek.timeout}") Duration timeout) {
        this.client = client.mutate().baseUrl(baseUrl).build();
        this.apiKey = apiKey;
        this.model = model;
        this.timeout = timeout;
    }

    @Override
    public String chat(List<DeepSeekRequest.Message> messages) {
        if (!StringUtils.hasText(apiKey)) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "请配置 DEEPSEEK_API_KEY");
        }
        // 当前使用 Spring MVC，同步等待一次完整回复，限制总等待时间。
        DeepSeekResponse reply = client.post()
                .uri("/chat/completions")
                .headers(headers -> headers.setBearerAuth(apiKey))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new DeepSeekRequest(model, messages, false))
                .retrieve()
                .bodyToMono(DeepSeekResponse.class)
                .timeout(timeout)
                .onErrorMap(TimeoutException.class, e ->
                        new BusinessException(HttpStatus.GATEWAY_TIMEOUT, "DeepSeek 响应超时"))
                .onErrorMap(WebClientResponseException.class, e -> upstreamError(e.getStatusCode().value()))
                .onErrorMap(WebClientRequestException.class, e ->
                        new BusinessException(HttpStatus.BAD_GATEWAY, "无法连接 DeepSeek"))
                .onErrorMap(CodecException.class, e -> invalidReply())
                .block();

        if (reply == null || reply.choices() == null || reply.choices().isEmpty()) {
            throw invalidReply();
        }
        var choice = reply.choices().get(0);
        if (choice == null || choice.message() == null || !StringUtils.hasText(choice.message().content())) {
            throw invalidReply();
        }
        return choice.message().content();
    }

    private BusinessException invalidReply() {
        return new BusinessException(HttpStatus.BAD_GATEWAY, "DeepSeek 未返回有效回答");
    }

    private BusinessException upstreamError(int status) {
        return switch (status) {
            case 401, 403 -> new BusinessException(HttpStatus.BAD_GATEWAY, "DeepSeek 密钥或权限异常");
            case 402 -> new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "DeepSeek 账户余额不足");
            case 429 -> new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁，请稍后重试");
            case 503 -> new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "DeepSeek 服务繁忙");
            default -> new BusinessException(HttpStatus.BAD_GATEWAY, "DeepSeek 调用失败");
        };
    }
}
