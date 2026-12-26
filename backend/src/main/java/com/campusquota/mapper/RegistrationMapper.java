package com.campusquota.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campusquota.pojo.Registration;
import com.campusquota.pojo.RegistrationListItemVO;
import com.campusquota.vo.AdminRegistrationVO;
import org.apache.ibatis.annotations.Param;

public interface RegistrationMapper extends BaseMapper<Registration> {
    Page<RegistrationListItemVO> selectMyRegistrations(Page<RegistrationListItemVO> page, @Param("status") String status, @Param("userId") Long userId);
    Registration selectFirstWaitlistedForUpdate(@Param("activityId") Long activityId);

    int promoteWaitlisted(@Param("id") Long id, @Param("promotedAt") java.util.Date promotedAt);

    Registration selectByIdForUpdate(@Param("id") Long id);
    int decrementWaitlistNumbers(@Param("activityId") Long activityId, @Param("removedWaitlistNo") Integer removedWaitlistNo);
    Page<AdminRegistrationVO> selectAdminRegistrations(Page<AdminRegistrationVO> page, @Param("activityId") Long activityId, @Param("status") String status);
}
