# 知行约（CampusQuota）接口文档

> 版本：v1.1（接口契约草案）  
> 基础路径：`/api/v1`  
> 身份模拟：请求头 `X-Student-Id`  
> 数据库脚本：`docs/sql/campus_quota.sql`

---

## 1. 项目范围

### 1.1 第一版功能

- 学生：查询活动、查看活动详情、报名、取消报名、查看我的报名、查看通知。
- 管理员：创建活动草稿、发布活动、取消活动、查看报名名单、签到。
- 系统：名额控制、候补排序、候补递补、通知记录。

### 1.2 第一版不包含

- 真实微信登录、支付、文件上传、积分/学分/证书、评论、二维码签到。
- 微服务拆分、分布式事务、真实学生档案同步。

### 1.3 技术约束

- Java 17、Spring Boot 3、MyBatis-Plus、MySQL 5.7.39。
- 时间字段使用 `DATETIME`，接口时间格式统一为 `yyyy-MM-dd HH:mm:ss`。
- 第一版为单体应用；报名、取消、候补递补必须使用数据库事务。

---

## 2. 路由与 Controller 划分

`/api/v1` 只是**版本前缀**，不是一个 Controller。Controller 应按资源职责拆分；每个 Controller 都可以带相同的版本前缀。

| Controller | 建议类级路径 | 负责接口 | 说明 |
| --- | --- | --- | --- |
| `ActivityController` | `/api/v1/activities` | 活动列表、活动详情 | 面向学生的活动查询 |
| `RegistrationController` | `/api/v1` | 我的报名、报名、取消报名 | 报名是独立业务资源 |
| `NotificationController` | `/api/v1/me/notifications` | 我的通知 | 只处理通知查询/已读等行为 |
| `AdminActivityController` | `/api/v1/admin/activities` | 创建、发布、取消活动 | 管理端活动生命周期 |
| `AdminRegistrationController` | `/api/v1/admin/activities/{activityId}/registrations` | 报名名单、签到 | 管理端报名管理 |

### 2.1 推荐映射示例

```java
@RestController
@RequestMapping("/api/v1/activities")
public class ActivityController {
}

@RestController
@RequestMapping("/api/v1")
public class RegistrationController {
    @GetMapping("/me/registrations")
    @PostMapping("/activities/{activityId}/registrations")
    @PostMapping("/registrations/{registrationId}/cancel")
}
```

> 不要再使用 `/findById`、`/selectMyRegistrations` 这类动作式路径；接口路径应表达资源。

---

## 3. 通用约定

### 3.1 请求头与当前用户

```http
X-Student-Id: 20260001
Content-Type: application/json
```

| 名称 | 必填 | 说明 |
| --- | --- | --- |
| `X-Student-Id` | 是 | 学号。服务端通过 `cq_user.student_id` 查询当前用户，再使用内部主键 `cq_user.id` 访问报名、通知数据。 |

- 管理端接口要求当前用户 `role=ADMIN`。
- `studentId` 不允许由“我的报名”“我的通知”等接口以 query 参数传入。

### 3.2 统一响应体

当前代码中的 `BaseResult<T>` 使用整数 `code`，因此接口文档统一使用以下格式：

```json
{
  "code": 200,
  "message": "ok",
  "data": {}
}
```

### 3.3 分页响应体

不直接把 MyBatis-Plus 的 `Page<T>` 暴露给前端。统一转换为 `PageResult<T>`：

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "items": [],
    "pageNo": 1,
    "pageSize": 10,
    "total": 0,
    "totalPages": 0
  }
}
```

### 3.4 错误响应

```json
{
  "code": 404,
  "message": "访问的资源不存在",
  "data": null
}
```

| 业务错误标识 | HTTP 状态 | 含义 |
| --- | ---: | --- |
| `VALIDATION_ERROR` | 400 | 请求参数不合法 |
| `UNAUTHORIZED` | 401 | 缺失或无效 `X-Student-Id` |
| `FORBIDDEN` | 403 | 无权限或无资源权限 |
| `NOT_FOUND` | 404 | 活动、报名或用户不存在 |
| `ACTIVITY_NOT_PUBLISHED` | 409 | 活动未发布 |
| `ACTIVITY_SIGNUP_NOT_OPEN` | 409 | 不在报名时间内 |
| `ACTIVITY_CANCELED` | 409 | 活动已取消 |
| `DUPLICATE_REGISTRATION` | 409 | 重复报名或取消后再次报名 |
| `CANCEL_DEADLINE_PASSED` | 409 | 已过取消截止时间 |
| `REGISTRATION_STATUS_INVALID` | 409 | 报名状态不支持当前操作 |
| `CHECKIN_TIME_INVALID` | 409 | 不在签到时间窗口 |

---

## 4. 枚举与数据模型

### 4.1 枚举

| 字段 | 可选值 |
| --- | --- |
| `activityType` | `LECTURE`、`TRAINING`、`VOLUNTEER`、`CLUB` |
| `activityStatus` | `DRAFT`、`PUBLISHED`、`CANCELED`、`FINISHED` |
| `registrationStatus` | `SIGNED_UP`、`WAITLISTED`、`CANCELED`、`CHECKED_IN` |
| `notificationType` | `SIGNUP_SUCCESS`、`WAITLISTED`、`WAITLIST_PROMOTED`、`ACTIVITY_CANCELED` |
| `role` | `STUDENT`、`ADMIN` |

### 4.2 接口对象与 POJO 边界

| 类别 | 建议类 | 用途 |
| --- | --- |
| 数据库实体 Entity | `Activity`、`Registration`、`User`、`Notification` | 与数据表字段对应，不直接承担所有接口响应 |
| 查询请求 DTO | `ActivityQueryRequest`、`RegistrationQueryRequest`、`NotificationQueryRequest` | 接收 query 参数，提供默认值与校验 |
| 写入请求 DTO | `CreateActivityRequest`、`CancelActivityRequest` | 接收 JSON 请求体，避免直接接收 Entity |
| 响应 VO | `ActivityListItemVO`、`ActivityDetailVO`、`RegistrationListItemVO`、`ActivitySummaryVO`、`NotificationListItemVO` | 只返回接口需要的字段 |
| 通用响应 | `PageResult<T>`、`BaseResult<T>` | 统一分页与响应结构 |

> `Activity`、`User.role`、`Notification.notificationType` 不应使用 `Object` 类型；第一版可使用 `String`，后续再替换为枚举加 TypeHandler。

### 4.3 关键 VO 定义

```java
@Data
public class ActivitySummaryVO {
    private Long id;
    private String title;
    private Date startTime;
    private String location;
    private String status;
}

@Data
public class RegistrationListItemVO {
    private Long registrationId;
    private String registrationStatus;
    private Integer waitlistNo;
    private Date signedUpAt;
    private ActivitySummaryVO activity;
}

@Data
public class PageResult<T> {
    private List<T> items;
    private long pageNo;
    private long pageSize;
    private long total;
    private long totalPages;
}
```

> 一条报名记录只对应一个活动，`RegistrationListItemVO.activity` 必须是对象，不能是 `List<Activity>`。

---

## 5. 业务规则

1. 仅 `PUBLISHED` 活动可报名，且当前时间必须位于报名起止时间内。
2. 同一学生同一活动仅允许一条报名记录；第一版取消后不可再次报名。
3. 有剩余名额时创建 `SIGNED_UP`；无名额时创建 `WAITLISTED` 并写入候补顺序。
4. 仅 `SIGNED_UP`、`WAITLISTED` 可取消，且必须早于活动开始前 24 小时。
5. 已报名用户取消时，在同一事务中递补最早候补用户。
6. 签到仅支持 `SIGNED_UP`，时间范围为活动开始前 2 小时至活动结束。
7. 报名、取消、递补需要锁定活动记录，避免超额和重复递补。

---

## 6. 学生端接口

### 6.1 查询活动列表

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 查询活动列表 |
| URL | `GET /api/v1/activities` |
| Controller | `ActivityController` |
| 权限 | 已登录用户 |

| 参数名 | 位置 | 类型 | 必填 | 默认值/说明 |
| --- | --- | --- | --- | --- |
| `pageNo` | query | int | 否 | 默认 `1`，最小 `1` |
| `pageSize` | query | int | 否 | 默认 `10`，最大 `50` |
| `activityType` | query | string | 否 | 活动类型枚举 |
| `keyword` | query | string | 否 | 标题模糊搜索 |
| `status` | query | string | 否 | 仅管理员可用；学生只能查询已发布活动 |

**请求示例**：`GET /api/v1/activities?pageNo=1&pageSize=10&activityType=LECTURE`

**成功返回 `data.items` 字段**：`id`、`title`、`coverUrl`、`activityType`、`location`、`startTime`、`signupEndTime`、`capacity`、`signedUpCount`、`waitlistCount`、`status`。

**失败返回**：`VALIDATION_ERROR`。

---

### 6.2 查询活动详情

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 查询活动详情 |
| URL | `GET /api/v1/activities/{activityId}` |
| Controller | `ActivityController` |
| 权限 | 已登录用户；学生可查看 `PUBLISHED`、`FINISHED` 活动，管理员可查看任意状态 |

| 参数名 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| `activityId` | path | long | 是 | 活动主键 |

**成功返回 `data` 字段**：活动完整信息，以及当前用户的 `myRegistration`（未报名时为 `null`）。

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "id": 1,
    "title": "大学生生涯规划主题讲座",
    "activityType": "LECTURE",
    "location": "教学楼 A201",
    "startTime": "2026-12-20 14:00:00",
    "endTime": "2026-12-20 16:00:00",
    "status": "PUBLISHED",
    "myRegistration": {
      "registrationId": 3,
      "status": "WAITLISTED",
      "waitlistNo": 1
    }
  }
}
```

**失败返回**：`NOT_FOUND`、`FORBIDDEN`。

---

### 6.3 查询我的报名

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 查询我的报名 |
| URL | `GET /api/v1/me/registrations` |
| Controller | `RegistrationController` |
| 权限 | 当前用户 |

| 参数名 | 位置 | 类型 | 必填 | 默认值/说明 |
| --- | --- | --- | --- | --- |
| `pageNo` | query | int | 否 | 默认 `1` |
| `pageSize` | query | int | 否 | 默认 `10`，最大 `50` |
| `status` | query | string | 否 | 报名状态枚举 |

**请求示例**：`GET /api/v1/me/registrations?pageNo=1&pageSize=10&status=SIGNED_UP`

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "items": [
      {
        "registrationId": 1,
        "registrationStatus": "SIGNED_UP",
        "waitlistNo": null,
        "signedUpAt": "2026-11-10 09:05:00",
        "activity": {
          "id": 1,
          "title": "大学生生涯规划主题讲座",
          "startTime": "2026-12-20 14:00:00",
          "location": "教学楼 A201",
          "status": "PUBLISHED"
        }
      }
    ],
    "pageNo": 1,
    "pageSize": 10,
    "total": 1,
    "totalPages": 1
  }
}
```

**Mapper 规则**：以 `cq_registration` 为主表，关联 `cq_activity`；返回 `Page<RegistrationListItemVO>`。不能返回 `Page<Activity>`，也不能通过客户端传入 `studentId`。

**失败返回**：`VALIDATION_ERROR`、`UNAUTHORIZED`。

---

### 6.4 报名活动

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 报名活动 |
| URL | `POST /api/v1/activities/{activityId}/registrations` |
| Controller | `RegistrationController` |
| 权限 | 学生 |

| 参数名 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| `activityId` | path | long | 是 | 活动主键 |

**请求体**：无。

**成功返回 `data` 字段**：`registrationId`、`activityId`、`status`、`waitlistNo`、`signedUpAt`。

**失败返回**：`NOT_FOUND`、`ACTIVITY_NOT_PUBLISHED`、`ACTIVITY_SIGNUP_NOT_OPEN`、`ACTIVITY_CANCELED`、`DUPLICATE_REGISTRATION`。

---

### 6.5 取消报名

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 取消报名 |
| URL | `POST /api/v1/registrations/{registrationId}/cancel` |
| Controller | `RegistrationController` |
| 权限 | 报名本人 |

| 参数名 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| `registrationId` | path | long | 是 | 报名记录主键 |

**请求体**：无。

**成功返回 `data` 字段**：`registrationId`、`status`、`promotedRegistrationId`（无递补时为 `null`）。

**失败返回**：`NOT_FOUND`、`FORBIDDEN`、`CANCEL_DEADLINE_PASSED`、`REGISTRATION_STATUS_INVALID`。

---

### 6.6 查询我的通知

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 查询我的通知 |
| URL | `GET /api/v1/me/notifications` |
| Controller | `NotificationController` |
| 权限 | 当前用户 |

| 参数名 | 位置 | 类型 | 必填 | 默认值/说明 |
| --- | --- | --- | --- | --- |
| `pageNo` | query | int | 否 | 默认 `1` |
| `pageSize` | query | int | 否 | 默认 `10`，最大 `50` |
| `isRead` | query | boolean | 否 | 是否已读 |

**成功返回 `data.items` 字段**：`id`、`activityId`、`notificationType`、`title`、`content`、`isRead`、`createdAt`。

**失败返回**：`VALIDATION_ERROR`、`UNAUTHORIZED`。

---

## 7. 管理端接口

### 7.1 管理员查询活动列表

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 管理员查询活动列表 |
| URL | `GET /api/v1/admin/activities` |
| Controller | `AdminActivityController` |
| 权限 | 管理员 |

| 参数名 | 位置 | 类型 | 必填 | 默认值/说明 |
| --- | --- | --- | --- | --- |
| `pageNo` | query | int | 否 | 默认 `1`，最小 `1` |
| `pageSize` | query | int | 否 | 默认 `10`，最大 `50` |
| `activityType` | query | string | 否 | 活动类型枚举 |
| `keyword` | query | string | 否 | 标题模糊搜索 |
| `status` | query | string | 否 | 活动状态枚举；不传时不限制状态 |

**成功响应**：`data` 为 `PageResult<ActivityListItemVO>`，`items` 字段含 `id`、`title`、`coverUrl`、`activityType`、`location`、`startTime`、`signupEndTime`、`capacity`、`signedUpCount`、`waitlistCount`、`status`，分页字段为 `pageNo`、`pageSize`、`total`、`totalPages`。

**失败返回**：`VALIDATION_ERROR`、`UNAUTHORIZED`、`FORBIDDEN`。

---

### 7.2 创建活动草稿

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 创建活动草稿 |
| URL | `POST /api/v1/admin/activities` |
| Controller | `AdminActivityController` |
| 权限 | 管理员 |

**请求体：`CreateActivityRequest`**

| 字段 | 类型 | 必填 | 规则 |
| --- | --- | --- | --- |
| `title` | string | 是 | 非空，建议最长 100 字 |
| `coverUrl` | string | 否 | 封面地址 |
| `activityType` | string | 是 | 活动类型枚举 |
| `location` | string | 是 | 非空 |
| `startTime` | datetime | 是 | 早于 `endTime` |
| `endTime` | datetime | 是 | 晚于 `startTime` |
| `signupStartTime` | datetime | 是 | 不晚于报名截止 |
| `signupEndTime` | datetime | 是 | 早于活动开始 |
| `capacity` | int | 是 | 大于 0 |
| `description` | string | 是 | 非空 |

**成功返回 `data`**：`id`、`status=DRAFT`。  
**失败返回**：`FORBIDDEN`、`VALIDATION_ERROR`。

---

### 7.3 发布活动

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 发布活动 |
| URL | `POST /api/v1/admin/activities/{activityId}/publish` |
| Controller | `AdminActivityController` |
| 权限 | 管理员 |

| 参数名 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| `activityId` | path | long | 是 | 活动主键 |

**请求体**：无。  
**成功返回 `data`**：`id`、`status=PUBLISHED`、`publishedAt`。  
**失败返回**：`NOT_FOUND`、`FORBIDDEN`、`REGISTRATION_STATUS_INVALID`。

---

### 7.4 取消活动

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 取消活动 |
| URL | `POST /api/v1/admin/activities/{activityId}/cancel` |
| Controller | `AdminActivityController` |
| 权限 | 管理员 |

**请求体：`CancelActivityRequest`**

| 字段 | 类型 | 必填 | 规则 |
| --- | --- | --- | --- |
| `reason` | string | 是 | 最长 500 字 |

**成功返回 `data`**：`id`、`status=CANCELED`、`canceledAt`、`notifiedCount`。  
**行为说明**：取消活动会将状态为 `SIGNED_UP` 或 `WAITLISTED` 的报名改为 `CANCELED`，并为每条受影响的报名创建 `ACTIVITY_CANCELED` 通知；`notifiedCount` 为受影响报名/通知数（相同数值）。活动计数归零。
**失败返回**：`NOT_FOUND`、`FORBIDDEN`、`REGISTRATION_STATUS_INVALID`。

---

### 7.5 查询活动报名名单

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 查询活动报名名单 |
| URL | `GET /api/v1/admin/activities/{activityId}/registrations` |
| Controller | `AdminRegistrationController` |
| 权限 | 管理员 |

| 参数名 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| `activityId` | path | long | 是 | 活动主键 |
| `pageNo` | query | int | 否 | 默认 `1` |
| `pageSize` | query | int | 否 | 默认 `10`，最大 `50` |
| `status` | query | string | 否 | 报名状态枚举 |

**成功返回 `data.items` 字段**：`registrationId`、`studentId`、`studentName`、`status`、`waitlistNo`、`signedUpAt`、`checkedInAt`。

**排序规则**：已报名/已签到优先；候补按 `waitlistNo` 升序；同状态按报名时间升序。

**失败返回**：`NOT_FOUND`、`FORBIDDEN`。

---

### 7.6 管理员签到

| 项目 | 内容 |
| --- | --- |
| 接口名称 | 活动签到 |
| URL | `POST /api/v1/admin/activities/{activityId}/registrations/{registrationId}/check-in` |
| Controller | `AdminRegistrationController` |
| 权限 | 管理员 |

| 参数名 | 位置 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- | --- |
| `activityId` | path | long | 是 | 活动主键 |
| `registrationId` | path | long | 是 | 报名记录主键 |

**请求体**：无。  
**成功返回 `data`**：`registrationId`、`status=CHECKED_IN`、`checkedInAt`。  
**失败返回**：`NOT_FOUND`、`FORBIDDEN`、`CHECKIN_TIME_INVALID`、`REGISTRATION_STATUS_INVALID`。

---

## 8. 实现对齐清单

### 8.1 当前代码需要对齐的地方

1. `ActivityController` 不应承担“我的报名”接口；将其移动到 `RegistrationController`。
2. `GET /findById` 改为 `GET /api/v1/activities/{activityId}`。
3. `GET /selectMyRegistrations` 改为 `GET /api/v1/me/registrations`。
4. “我的报名”完整链路统一使用 `Page<RegistrationListItemVO>`，不能使用 `Page<Activity>`。
5. `RegistrationListItemVO.activity` 改为单个 `ActivitySummaryVO`（或单个 `Activity`），不能是列表。
6. 自定义 Mapper 以 `cq_registration` 为主表，`JOIN cq_activity`；XML 使用 `<association>`，不要使用 `<collection>`。
7. `UserService` 增加按 `studentId` 查询当前用户的方法；Controller 从请求头取学号，不接收客户端 `studentId`。
8. `NotificationService` 增加当前用户分页查询方法。
9. `Activity.activityType`、`User.role`、`Notification.notificationType` 由 `Object` 改为 `String` 或枚举。
10. 将 MyBatis-Plus `Page<T>` 转成 `PageResult<T>` 后再放入 `BaseResult`，确保实际 JSON 与本文档一致。
11. 查询接口仅返回专用响应 VO，避免直接序列化 `Activity`、`Notification` 等数据库实体。

### 8.2 建议包结构

```text
com.campusquota
├── controller
├── dto
│   ├── request
│   └── query
├── vo
├── pojo
├── service
├── mapper
├── result
├── enums
└── support
    └── CurrentUserResolver
```

---

## 9. 开发顺序

1. 先统一 Entity 字段类型和枚举。
2. 补齐 DTO、VO、`PageResult`、当前用户解析。
3. 调整 Controller 路由与职责。
4. 实现活动、我的报名、通知三个查询接口。
5. 实现管理员创建/发布/取消、报名名单和签到。
6. 最后实现报名、取消、候补递补事务和并发测试。
