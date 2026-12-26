package com.campusquota.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campusquota.pojo.User;
import com.campusquota.result.BusException;
import com.campusquota.result.CodeEnum;
import com.campusquota.service.UserService;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserResolver {
    private final UserService userService;
    public CurrentUserResolver(UserService userService) { this.userService = userService; }
    public User requireUser(String studentId) {
        if (studentId == null || studentId.isBlank()) throw new BusException(CodeEnum.UNAUTHORIZED);
        User user = userService.getOne(new LambdaQueryWrapper<User>().eq(User::getStudentId, studentId).eq(User::getStatus, 1));
        if (user == null) throw new BusException(CodeEnum.UNAUTHORIZED);
        return user;
    }
    public User requireStudent(String studentId) {
        User user = requireUser(studentId);
        if (!"STUDENT".equals(user.getRole())) throw new BusException(CodeEnum.FORBIDDEN);
        return user;
    }
    public User requireAdmin(String studentId) {
        User user = requireUser(studentId);
        if (!"ADMIN".equals(user.getRole())) throw new BusException(CodeEnum.FORBIDDEN);
        return user;
    }
}