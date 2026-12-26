package com.jjlu.aiassistant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jjlu.aiassistant.dto.LoginDTO;
import com.jjlu.aiassistant.dto.RegisterDTO;
import com.jjlu.aiassistant.entity.User;
import com.jjlu.aiassistant.exception.BusinessException;
import com.jjlu.aiassistant.mapper.UserMapper;
import com.jjlu.aiassistant.util.JwtUtil;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class UserService {
    private final UserMapper userMapper;
    private final BCryptPasswordEncoder encoder;
    private final JwtUtil jwt;

    public UserService(UserMapper userMapper, BCryptPasswordEncoder encoder, JwtUtil jwt) {
        this.userMapper = userMapper;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public void register(RegisterDTO dto) {
        validate(dto.getUsername(), dto.getPassword());
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(encoder.encode(dto.getPassword()));
        user.setCreateTime(LocalDateTime.now());
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户已存在");
        }
    }

    public String login(LoginDTO dto) {
        validate(dto.getUsername(), dto.getPassword());
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername()));
        if (user == null || !encoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        return jwt.generateToken(user.getUsername());
    }

    private void validate(String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new BusinessException("用户名和密码不能为空");
        }
    }
}
