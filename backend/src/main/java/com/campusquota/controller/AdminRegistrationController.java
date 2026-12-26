package com.campusquota.controller;

import com.campusquota.dto.PageQueryRequest;
import com.campusquota.pojo.Activity;
import com.campusquota.pojo.User;
import com.campusquota.result.BaseResult;
import com.campusquota.result.BusException;
import com.campusquota.result.CodeEnum;
import com.campusquota.result.PageResult;
import com.campusquota.service.ActivityService;
import com.campusquota.service.RegistrationService;
import com.campusquota.support.CurrentUserResolver;
import com.campusquota.vo.AdminRegistrationVO;
import com.campusquota.vo.RegistrationActionVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/activities/{activityId}/registrations")
public class AdminRegistrationController {
    private final ActivityService activityService;
    private final RegistrationService registrationService;
    private final CurrentUserResolver currentUserResolver;

    public AdminRegistrationController(ActivityService activityService, RegistrationService registrationService,
                                       CurrentUserResolver currentUserResolver) {
        this.activityService = activityService;
        this.registrationService = registrationService;
        this.currentUserResolver = currentUserResolver;
    }

    @GetMapping
    public BaseResult<PageResult<AdminRegistrationVO>> list(@RequestHeader("X-Student-Id") String studentId,
            @PathVariable Long activityId, @Valid PageQueryRequest request,
            @RequestParam(required = false) String status) {
        currentUserResolver.requireAdmin(studentId);
        if (activityService.findById(activityId) == null) throw new BusException(CodeEnum.NOT_FOUND);
        return BaseResult.ok(registrationService.selectAdminRegistrations(activityId,
                request.getPageNo(), request.getPageSize(), status));
    }

    @PostMapping("/{registrationId}/check-in")
    public BaseResult<RegistrationActionVO> checkIn(@RequestHeader("X-Student-Id") String studentId,
            @PathVariable Long activityId, @PathVariable Long registrationId) {
        User admin = currentUserResolver.requireAdmin(studentId);
        return BaseResult.ok(registrationService.checkIn(activityId, registrationId, admin.getId()));
    }
}
