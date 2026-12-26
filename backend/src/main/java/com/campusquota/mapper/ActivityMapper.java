package com.campusquota.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusquota.pojo.Activity;
import org.apache.ibatis.annotations.Param;

public interface ActivityMapper extends BaseMapper<Activity> {
    Activity selectByIdForUpdate(@Param("id") Long id);
}
