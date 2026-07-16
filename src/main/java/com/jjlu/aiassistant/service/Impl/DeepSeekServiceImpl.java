package com.jjlu.aiassistant.service.Impl;


import com.jjlu.aiassistant.service.AiService;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;


@Service
public class DeepSeekServiceImpl implements AiService {


    private final WebClient webClient;


    public DeepSeekServiceImpl(WebClient webClient){
        this.webClient = webClient;
    }


    @Override
    public String chat(String message) {

        return "测试DeepSeek调用";

    }

}