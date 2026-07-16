package com.jjlu.aiassistant.service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import ch.qos.logback.core.pattern.color.BoldCyanCompositeConverter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jjlu.aiassistant.entity.User;
import com.jjlu.aiassistant.exception.BusinessException;
import com.jjlu.aiassistant.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import com.jjlu.aiassistant.dto.RegisterDTO;
import com.jjlu.aiassistant.dto.LoginDTO;
import com.jjlu.aiassistant.util.JwtUtil;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserService {

    private final UserMapper userMapper;

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public List<User> list() {
        return userMapper.selectList(null);
    }
    public void register(RegisterDTO dto) throws BusinessException {

        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, dto.getUsername());

        User user = userMapper.selectOne(queryWrapper);

        if(user != null){
            throw new BusinessException("用户已存在");
        }

        User newUser = new User();
        newUser.setUsername(dto.getUsername());
        newUser.setPassword(encoder.encode(dto.getPassword()));
        newUser.setCreateTime(LocalDateTime.now());

        userMapper.insert(newUser);
    }
    public String login(LoginDTO dto) throws BusinessException {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, dto.getUsername());
        User user = userMapper.selectOne(queryWrapper);
        if(user == null){
            throw new BusinessException(
             "用户不存在"
            );
        }
        if(!encoder.matches(dto.getPassword(), user.getPassword())){
            throw new BusinessException(
                    "密码错误"
            );

        }
        return JwtUtil.generateToken(user.getUsername());
    }
    @Autowired
    private BCryptPasswordEncoder encoder;
}

