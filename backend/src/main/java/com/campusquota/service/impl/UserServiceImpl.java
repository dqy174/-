package com.campusquota.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campusquota.pojo.User;
import com.campusquota.service.UserService;
import com.campusquota.mapper.UserMapper;
import org.springframework.stereotype.Service;

/**
* @author dqywd
* @description 针对表【cq_user(用户表)】的数据库操作Service实现
* @createDate 2026-11-12 22:32:09
*/
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
    implements UserService{

}




