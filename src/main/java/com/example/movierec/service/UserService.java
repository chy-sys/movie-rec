package com.example.movierec.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.movierec.entity.User;
import com.example.movierec.mapper.UserMapper;
import org.springframework.stereotype.Service;

@Service
public class UserService extends ServiceImpl<UserMapper, User> {
}
