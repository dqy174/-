package com.campusquota.controller;

import com.campusquota.dto.PageQueryRequest;
import com.campusquota.pojo.Notification;
import com.campusquota.vo.NotificationListItemVO;
import org.springframework.beans.BeanUtils;
import java.util.List;
import com.campusquota.pojo.User;
import com.campusquota.result.BaseResult;
import com.campusquota.result.PageResult;
import com.campusquota.service.NotificationService;
import com.campusquota.support.CurrentUserResolver;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/notifications")
public class NotificationController {
    private final NotificationService notificationService; private final CurrentUserResolver currentUserResolver;
    public NotificationController(NotificationService notificationService, CurrentUserResolver currentUserResolver) { this.notificationService = notificationService; this.currentUserResolver = currentUserResolver; }
    @GetMapping
    public BaseResult<PageResult<NotificationListItemVO>> list(@RequestHeader("X-Student-Id") String studentId, @Valid PageQueryRequest request, @RequestParam(required = false) Boolean isRead) {
        User user = currentUserResolver.requireStudent(studentId); return BaseResult.ok(notificationService.findMyNotifications(request.getPageNo(), request.getPageSize(), isRead, user.getId()));
    }
}
