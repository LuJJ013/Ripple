package com.jjlu.aiassistant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jjlu.aiassistant.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {

}