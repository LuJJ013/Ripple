package com.jjlu.aiassistant.interceptor;

import com.jjlu.aiassistant.util.JwtUtil;
import com.jjlu.aiassistant.util.UserContext;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtInterceptor
        implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler)
            throws Exception {

        String token =
                request.getHeader(
                        "Authorization"
                );

        if(token == null){

            response.setStatus(401);

            return false;
        }

        try {

            JwtUtil.parseToken(token);

        } catch (Exception e){

            response.setStatus(401);

            return false;
        }
        Claims claims =
                JwtUtil.parseToken(token);

        String username =
                claims.getSubject();

        UserContext.setUsername(
                username
        );
        return true;
    }
}