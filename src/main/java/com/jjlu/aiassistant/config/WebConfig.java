package com.jjlu.aiassistant.config;

import com.jjlu.aiassistant.interceptor.JwtInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig
        implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;

    public WebConfig(
            JwtInterceptor jwtInterceptor) {

        this.jwtInterceptor =
                jwtInterceptor;
    }

    @Override
    public void addInterceptors(
            InterceptorRegistry registry) {

        registry.addInterceptor(
                        jwtInterceptor)

                .addPathPatterns("/**")

                .excludePathPatterns(
                        "/user/login",
                        "/user/register",
                        "/jwt/test"
                );
    }
}