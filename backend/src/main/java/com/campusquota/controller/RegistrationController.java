package com.campusquota.controller;

import com.campusquota.dto.PageQueryRequest;
import com.campusquota.pojo.RegistrationListItemVO;
import com.campusquota.pojo.User;
import com.campusquota.result.BaseResult;
import com.campusquota.result.PageResult;
import com.campusquota.service.RegistrationService;
import com.campusquota.support.CurrentUserResolver;
import com.campusquota.vo.RegistrationActionVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class RegistrationController {
    private final RegistrationService registrationService; private final CurrentUserResolver currentUserResolver;
    public RegistrationController(RegistrationService registrationService, CurrentUserResolver currentUserResolver) { this.registrationService = registrationService; this.currentUserResolver = currentUserResolver; }
    @GetMapping("/me/registrations")
    public BaseResult<PageResult<RegistrationListItemVO>> myRegistrations(@RequestHeader("X-Student-Id") String studentId, @Valid PageQueryRequest request, @RequestParam(required = false) String status) {
        User user = currentUserResolver.requireStudent(studentId); return BaseResult.ok(registrationService.selectMyRegistrations(request.getPageNo(), request.getPageSize(), status, user.getId()));
    }
    @PostMapping("/activities/{activityId}/registrations")
    public BaseResult<RegistrationActionVO> register(@RequestHeader("X-Student-Id") String studentId, @PathVariable Long activityId) {
        User user = currentUserResolver.requireStudent(studentId); return BaseResult.ok(registrationService.register(activityId, user.getId()));
    }
    @PostMapping("/registrations/{registrationId}/cancel")
    public BaseResult<RegistrationActionVO> cancel(@RequestHeader("X-Student-Id") String studentId, @PathVariable Long registrationId) {
        User user = currentUserResolver.requireStudent(studentId); return BaseResult.ok(registrationService.cancel(registrationId, user.getId()));
    }
}
