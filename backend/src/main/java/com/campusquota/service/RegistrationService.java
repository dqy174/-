package com.campusquota.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campusquota.pojo.Registration;
import com.campusquota.pojo.RegistrationListItemVO;
import com.campusquota.result.PageResult;
import com.campusquota.vo.AdminRegistrationVO;
import com.campusquota.vo.RegistrationActionVO;

public interface RegistrationService extends IService<Registration> {
    PageResult<RegistrationListItemVO> selectMyRegistrations(long pageNo, long pageSize, String status, Long userId);
    RegistrationActionVO register(Long activityId, Long userId);
    RegistrationActionVO cancel(Long registrationId, Long userId);
    PageResult<AdminRegistrationVO> selectAdminRegistrations(Long activityId, long pageNo, long pageSize, String status);
    RegistrationActionVO checkIn(Long activityId, Long registrationId, Long adminId);
}
