-- CampusQuota / 知行约
-- MySQL 5.7.39 compatible
-- Charset: utf8mb4

CREATE DATABASE IF NOT EXISTS campus_quota
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE campus_quota;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS cq_notification;
DROP TABLE IF EXISTS cq_registration;
DROP TABLE IF EXISTS cq_activity;
DROP TABLE IF EXISTS cq_user;

SET FOREIGN_KEY_CHECKS = 1;

-- 用户：第一版通过 X-Student-Id 识别学生；管理员通过配置或测试账号识别。
CREATE TABLE cq_user (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id VARCHAR(32) NOT NULL COMMENT '学号，学生唯一标识',
  name VARCHAR(64) NOT NULL COMMENT '展示姓名',
  role ENUM('STUDENT', 'ADMIN') NOT NULL DEFAULT 'STUDENT' COMMENT '角色',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0停用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_cq_user_student_id (student_id),
  KEY idx_cq_user_role_status (role, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE cq_activity (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  title VARCHAR(128) NOT NULL COMMENT '活动标题',
  cover_url VARCHAR(512) DEFAULT NULL COMMENT '封面图片URL',
  activity_type ENUM('LECTURE', 'TRAINING', 'VOLUNTEER', 'CLUB') NOT NULL COMMENT '活动类型',
  location VARCHAR(256) NOT NULL COMMENT '活动地点',
  start_time DATETIME NOT NULL COMMENT '活动开始时间',
  end_time DATETIME NOT NULL COMMENT '活动结束时间',
  signup_start_time DATETIME NOT NULL COMMENT '报名开始时间',
  signup_end_time DATETIME NOT NULL COMMENT '报名截止时间',
  capacity INT UNSIGNED NOT NULL COMMENT '总名额',
  signed_up_count INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '已确认报名人数',
  waitlist_count INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '当前候补人数',
  description TEXT NOT NULL COMMENT '活动说明',
  status ENUM('DRAFT', 'PUBLISHED', 'CANCELED', 'FINISHED') NOT NULL DEFAULT 'DRAFT' COMMENT '活动状态',
  created_by BIGINT UNSIGNED NOT NULL COMMENT '创建管理员ID',
  published_at DATETIME DEFAULT NULL COMMENT '发布时间',
  canceled_at DATETIME DEFAULT NULL COMMENT '取消时间',
  cancel_reason VARCHAR(500) DEFAULT NULL COMMENT '取消原因',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_cq_activity_list (status, activity_type, start_time),
  KEY idx_cq_activity_signup (status, signup_start_time, signup_end_time),
  CONSTRAINT fk_cq_activity_creator FOREIGN KEY (created_by) REFERENCES cq_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='活动表';

CREATE TABLE cq_registration (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  activity_id BIGINT UNSIGNED NOT NULL COMMENT '活动ID',
  student_id BIGINT UNSIGNED NOT NULL COMMENT '学生用户ID',
  status ENUM('SIGNED_UP', 'WAITLISTED', 'CANCELED', 'CHECKED_IN') NOT NULL COMMENT '报名状态',
  waitlist_no INT UNSIGNED DEFAULT NULL COMMENT '候补序号，仅候补时有值',
  signed_up_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
  promoted_at DATETIME DEFAULT NULL COMMENT '候补递补时间',
  canceled_at DATETIME DEFAULT NULL COMMENT '取消时间',
  checked_in_at DATETIME DEFAULT NULL COMMENT '签到时间',
  checked_in_by BIGINT UNSIGNED DEFAULT NULL COMMENT '签到管理员ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_cq_registration_activity_student (activity_id, student_id),
  KEY idx_cq_registration_activity_status_time (activity_id, status, signed_up_at, id),
  KEY idx_cq_registration_student_time (student_id, created_at),
  CONSTRAINT fk_cq_registration_activity FOREIGN KEY (activity_id) REFERENCES cq_activity (id),
  CONSTRAINT fk_cq_registration_student FOREIGN KEY (student_id) REFERENCES cq_user (id),
  CONSTRAINT fk_cq_registration_checker FOREIGN KEY (checked_in_by) REFERENCES cq_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='活动报名表';

CREATE TABLE cq_notification (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  recipient_id BIGINT UNSIGNED NOT NULL COMMENT '接收用户ID',
  activity_id BIGINT UNSIGNED DEFAULT NULL COMMENT '关联活动ID',
  notification_type ENUM('SIGNUP_SUCCESS', 'WAITLISTED', 'WAITLIST_PROMOTED', 'ACTIVITY_CANCELED') NOT NULL COMMENT '通知类型',
  title VARCHAR(128) NOT NULL COMMENT '通知标题',
  content VARCHAR(1000) NOT NULL COMMENT '通知内容',
  is_read TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读：0否，1是',
  read_at DATETIME DEFAULT NULL COMMENT '已读时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_cq_notification_recipient_read_time (recipient_id, is_read, created_at),
  KEY idx_cq_notification_activity (activity_id),
  CONSTRAINT fk_cq_notification_recipient FOREIGN KEY (recipient_id) REFERENCES cq_user (id),
  CONSTRAINT fk_cq_notification_activity FOREIGN KEY (activity_id) REFERENCES cq_activity (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站内通知表';

-- ==================== 初始化测试数据 ====================

INSERT INTO cq_user (id, student_id, name, role, status) VALUES
  (1, 'admin001', '活动管理员', 'ADMIN', 1),
  (2, '20260001', '学生甲', 'STUDENT', 1),
  (3, '20260002', '学生乙', 'STUDENT', 1),
  (4, '20260003', '学生丙', 'STUDENT', 1),
  (5, '20260004', '学生丁', 'STUDENT', 1),
  (6, '20260005', '学生戊', 'STUDENT', 1);

INSERT INTO cq_activity (
  id, title, cover_url, activity_type, location, start_time, end_time,
  signup_start_time, signup_end_time, capacity, signed_up_count, waitlist_count,
  description, status, created_by, published_at
) VALUES
  (1, '大学生生涯规划主题讲座', 'https://example.com/covers/lecture-01.png', 'LECTURE', '教学楼 A201',
   '2026-12-20 14:00:00', '2026-12-20 16:00:00',
   '2026-11-10 09:00:00', '2026-12-18 18:00:00', 2, 2, 1,
   '围绕学业规划、能力成长与职业探索开展主题分享。', 'PUBLISHED', 1, '2026-11-09 10:00:00'),
  (2, '校园应急救护技能培训', 'https://example.com/covers/training-01.png', 'TRAINING', '实践中心 B105',
   '2026-12-24 09:00:00', '2026-12-24 12:00:00',
   '2026-11-12 09:00:00', '2026-12-22 18:00:00', 3, 2, 0,
   '开展基础急救、心肺复苏与现场处置模拟训练。', 'PUBLISHED', 1, '2026-11-11 10:00:00'),
  (3, '冬日图书整理志愿活动', 'https://example.com/covers/volunteer-01.png', 'VOLUNTEER', '校内图书服务中心',
   '2027-01-05 13:30:00', '2027-01-05 17:00:00',
   '2026-12-01 09:00:00', '2027-01-03 18:00:00', 20, 0, 0,
   '协助完成图书整理、分类和阅读空间维护。', 'DRAFT', 1, NULL);

INSERT INTO cq_registration (
  id, activity_id, student_id, status, waitlist_no, signed_up_at, promoted_at, canceled_at, checked_in_at, checked_in_by
) VALUES
  (1, 1, 2, 'SIGNED_UP', NULL, '2026-11-10 09:05:00', NULL, NULL, NULL, NULL),
  (2, 1, 3, 'SIGNED_UP', NULL, '2026-11-10 09:08:00', NULL, NULL, NULL, NULL),
  (3, 1, 4, 'WAITLISTED', 1, '2026-11-10 09:10:00', NULL, NULL, NULL, NULL),
  (4, 2, 2, 'SIGNED_UP', NULL, '2026-11-12 09:03:00', NULL, NULL, NULL, NULL),
  (5, 2, 5, 'SIGNED_UP', NULL, '2026-11-12 09:20:00', NULL, NULL, NULL, NULL);

INSERT INTO cq_notification (recipient_id, activity_id, notification_type, title, content, is_read, created_at) VALUES
  (2, 1, 'SIGNUP_SUCCESS', '报名成功', '您已成功报名“大学生生涯规划主题讲座”。', 1, '2026-11-10 09:05:00'),
  (3, 1, 'SIGNUP_SUCCESS', '报名成功', '您已成功报名“大学生生涯规划主题讲座”。', 0, '2026-11-10 09:08:00'),
  (4, 1, 'WAITLISTED', '进入候补', '“大学生生涯规划主题讲座”名额已满，您已进入候补队列第 1 位。', 0, '2026-11-10 09:10:00'),
  (2, 2, 'SIGNUP_SUCCESS', '报名成功', '您已成功报名“校园应急救护技能培训”。', 0, '2026-11-12 09:03:00'),
  (5, 2, 'SIGNUP_SUCCESS', '报名成功', '您已成功报名“校园应急救护技能培训”。', 0, '2026-11-12 09:20:00');
