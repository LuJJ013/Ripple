package com.jjlu.aiassistant.controller;

import com.jjlu.aiassistant.common.Result;
import com.jjlu.aiassistant.dto.LoginDTO;
import com.jjlu.aiassistant.dto.RegisterDTO;
import com.jjlu.aiassistant.entity.User;
import com.jjlu.aiassistant.service.UserService;
import com.jjlu.aiassistant.util.JwtUtil;
import com.jjlu.aiassistant.util.UserContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import java.util.List;

@RestController

public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/user/list")
    public List<User> list() {
        return userService.list();
    }

    @PostMapping("/user/register")
    public Result<String> register(@RequestBody RegisterDTO dto){
        userService.register(dto);
        return Result.success("注册成功");
    }
    @PostMapping("/user/login")
    public Result<String> login(@RequestBody LoginDTO dto) {
        return Result.success(userService.login(dto));

    }
    @GetMapping("/user/current")
    public Result<String> currentUser() {

        return Result.success(
                UserContext.getUsername()
        );
    }
    @GetMapping("/bcrypt/test")
    public String test() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String pwd = encoder.encode("123456");
        return pwd;
    }
}