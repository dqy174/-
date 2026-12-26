package com.campusquota;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@Slf4j
@SpringBootApplication
@EnableScheduling
@MapperScan("com.campusquota.mapper")
public class CampusQuotaApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusQuotaApplication.class, args);
        log.info("**************项目启动**************");
    }

}
