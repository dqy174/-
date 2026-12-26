# 知行约（CampusQuota）需求与接口文档

> 版本：v1.0  
> 接口前缀：`/api/v1`  
> 身份模拟：请求头 `X-Student-Id`  
> 数据库脚本：`docs/sql/campus_quota.sql`

## 1. 项目边界

### 1.1 第一版范围

- 面向高校第二课堂活动的微信小程序后端接口。
- 支持讲座、培训、志愿活动、社团活动四类活动。
- 支持管理员创建、发布、取消活动。
- 支持学生在规定时间内报名；满额后按先后顺序进入候补。
- 支持学生在活动开始前 24 小时取消报名。
- 支持已报名学生取消后，按候补顺序自动递补一人。
- 支持管理员查看报名名单与手工签到。
- 支持站内通知：报名成功、进入候补、候补递补成功、活动取消。

### 1.2 第一版不包含

- 真实微信登录、手机号授权、微信订阅消息。
- 支付、退款、积分、学分、证书、评论、签到二维码。
- 文件上传、复杂组织架构、细粒度 RBAC、多校区隔离。
- 微服务拆分、分布式事务、真实学生档案同步。

### 1.3 技术约束

- 后端：Java 17、Spring Boot 3、MyBatis-Plus、MySQL 5.7.39、Redis、RocketMQ。
- 前端：Taro + React + TypeScript，编译为微信小程序。
- 第一版为单体 Spring Boot 应用。
- MySQL 使用 `utf8mb4`；时间字段使用 `DATETIME`；不使用 MySQL 8 专属语法。
- 不使用真实学校、真实活动或真实学生数据。

## 2. 角色与功能

| 角色 | 页面/功能 |
| --- | --- |
| 学生 | 活动列表、活动详情、报名、取消报名、我的报名、通知中心 |
| 管理员 | 活动管理、创建草稿、发布、取消、报名名单、签到 |
| 系统 | 名额维护、候补排序、自动递补、通知记录 |

### 2.1 枚举定义

| 字段 | 枚举值 | 说明 |
| --- | --- | --- |
| activityType | `LECTURE`、`TRAINING`、`VOLUNTEER`、`CLUB` | 讲座、培训、志愿、社团 |
| activityStatus | `DRAFT`、`PUBLISHED`、`CANCELED`、`FINISHED` | 草稿、已发布、已取消、已结束 |
| registrationStatus | `SIGNED_UP`、`WAITLISTED`、`CANCELED`、`CHECKED_IN` | 已报名、候补、已取消、已签到 |
| notificationType | `SIGNUP_SUCCESS`、`WAITLISTED`、`WAITLIST_PROMOTED`、`ACTIVITY_CANCELED` | 通知类型 |

## 3. 业务规则与状态流转

### 3.1 业务规则

1. 仅 `PUBLISHED` 状态活动可报名。
2. 当前时间必须位于 `[signupStartTime, signupEndTime]` 才可报名。
3. 同一学生同一活动仅允许一条报名记录；第一版取消后不可再次报名。
4. `signedUpCount < capacity` 时创建 `SIGNED_UP`，否则创建 `WAITLISTED`。
5. 候补顺序按报名创建时间和记录 ID 升序；创建候补记录时写入 `waitlistNo`。
6. 仅 `SIGNED_UP`、`WAITLISTED` 状态允许取消，且必须早于活动开始时间 24 小时。
7. 已报名用户取消时，系统在同一事务中递补最早候补用户，并生成递补通知。
8. 候补用户取消仅减少候补人数，不触发递补。
9. 管理员取消活动后，向全部有效报名和候补用户生成取消通知。
10. 签到仅支持 `SIGNED_UP` 状态，且时间窗口为活动开始前 2 小时至活动结束时间。
11. 报名、取消与递补操作必须使用数据库事务，并锁定活动记录，避免超额与重复递补。

### 3.2 状态流转图

```mermaid
stateDiagram-v2
    [*] --> DRAFT: 管理员创建
    DRAFT --> PUBLISHED: 管理员发布
    DRAFT --> CANCELED: 管理员取消
    PUBLISHED --> CANCELED: 管理员取消
    PUBLISHED --> FINISHED: 活动结束后归档
    CANCELED --> [*]
    FINISHED --> [*]

    state "报名记录" as Registration {
        [*] --> SIGNED_UP: 有剩余名额
        [*] --> WAITLISTED: 名额已满
        SIGNED_UP --> CANCELED: 开始前24小时外取消
        WAITLISTED --> CANCELED: 开始前24小时外取消
        WAITLISTED --> SIGNED_UP: 前序已报名者取消\n按候补顺序递补
        SIGNED_UP --> CHECKED_IN: 管理员签到
        CANCELED --> [*]
        CHECKED_IN --> [*]
    }
```

## 4. 通用约定

### 4.1 请求头

```http
X-Student-Id: 20260001
Content-Type: application/json
```

- `X-Student-Id` 必填，系统按其查询 `cq_user.student_id`。
- 管理端接口要求当前用户 `role=ADMIN`。
- 时间字段统一使用 `yyyy-MM-dd HH:mm:ss`。

### 4.2 统一响应体

```json
{
  "code": "SUCCESS",
  "message": "操作成功",
  "data": {}
}
```

### 4.3 分页响应体

```json
{
  "code": "SUCCESS",
  "message": "操作成功",
  "data": {
    "items": [],
    "pageNo": 1,
    "pageSize": 10,
    "total": 0,
    "totalPages": 0
  }
}
```

### 4.4 错误码

| 错误码 | HTTP 状态码 | 含义 |
| --- | ---: | --- |
| `SUCCESS` | 200 | 操作成功 |
| `VALIDATION_ERROR` | 400 | 请求参数不合法 |
| `UNAUTHORIZED` | 401 | 缺失或无效 `X-Student-Id` |
| `FORBIDDEN` | 403 | 无管理员权限或无资源权限 |
| `NOT_FOUND` | 404 | 活动、报名或用户不存在 |
| `ACTIVITY_NOT_PUBLISHED` | 409 | 活动未发布 |
| `ACTIVITY_SIGNUP_NOT_OPEN` | 409 | 不在报名时间内 |
| `ACTIVITY_CANCELED` | 409 | 活动已取消 |
| `DUPLICATE_REGISTRATION` | 409 | 重复报名或取消后再次报名 |
| `CANCEL_DEADLINE_PASSED` | 409 | 已过取消截止时间 |
| `REGISTRATION_STATUS_INVALID` | 409 | 报名状态不支持当前操作 |
| `CHECKIN_TIME_INVALID` | 409 | 不在签到时间窗口 |
| `SYSTEM_ERROR` | 500 | 未预期系统错误 |

## 5. 学生端接口

### 5.1 查询活动列表

- **接口名称**：查询活动列表
- **URL**：`/api/v1/activities`
- **方法**：`GET`
- **权限**：已登录用户
- **请求参数**：

| 参数 | 位置 | 必填 | 类型 | 说明 |
| --- | --- | --- | --- | --- |
| pageNo | query | 否 | int | 页码，默认 1 |
| pageSize | query | 否 | int | 每页数量，默认 10，最大 50 |
| activityType | query | 否 | string | 活动类型 |
| keyword | query | 否 | string | 标题模糊搜索 |
| status | query | 否 | string | 仅管理员可传 |

- **请求示例**：`GET /api/v1/activities?pageNo=1&pageSize=10&activityType=LECTURE`
- **响应示例**：

```json
{
  "code": "SUCCESS",
  "message": "操作成功",
  "data": {
    "items": [
      {
        "id": 1,
        "title": "大学生生涯规划主题讲座",
        "coverUrl": "https://example.com/covers/lecture-01.png",
        "activityType": "LECTURE",
        "location": "教学楼 A201",
        "startTime": "2026-12-20 14:00:00",
        "signupEndTime": "2026-12-18 18:00:00",
        "capacity": 2,
        "signedUpCount": 2,
        "waitlistCount": 1,
        "status": "PUBLISHED"
      }
    ],
    "pageNo": 1,
    "pageSize": 10,
    "total": 1,
    "totalPages": 1
  }
}
```

- **错误码**：`VALIDATION_ERROR`
- **业务校验**：学生默认仅返回已发布且未取消活动；管理员可使用 `status` 筛选。

### 5.2 查询活动详情

- **接口名称**：查询活动详情
- **URL**：`/api/v1/activities/{activityId}`
- **方法**：`GET`
- **权限**：已登录用户
- **请求参数**：路径参数 `activityId`。
- **请求示例**：`GET /api/v1/activities/1`
- **响应示例**：

```json
{
  "code": "SUCCESS",
  "message": "操作成功",
  "data": {
    "id": 1,
    "title": "大学生生涯规划主题讲座",
    "coverUrl": "https://example.com/covers/lecture-01.png",
    "activityType": "LECTURE",
    "location": "教学楼 A201",
    "startTime": "2026-12-20 14:00:00",
    "endTime": "2026-12-20 16:00:00",
    "signupStartTime": "2026-11-10 09:00:00",
    "signupEndTime": "2026-12-18 18:00:00",
    "capacity": 2,
    "signedUpCount": 2,
    "waitlistCount": 1,
    "description": "围绕学业规划、能力成长与职业探索开展主题分享。",
    "status": "PUBLISHED",
    "myRegistration": {
      "registrationId": 3,
      "status": "WAITLISTED",
      "waitlistNo": 1
    }
  }
}
```

- **错误码**：`NOT_FOUND`、`FORBIDDEN`
- **业务校验**：学生不可查看草稿；管理员可查看管理范围内草稿。

### 5.3 查询我的报名列表

- **接口名称**：查询我的报名
- **URL**：`/api/v1/me/registrations`
- **方法**：`GET`
- **权限**：已登录用户
- **请求参数**：`pageNo`、`pageSize`、`status`（可选）。
- **请求示例**：`GET /api/v1/me/registrations?pageNo=1&pageSize=10&status=SIGNED_UP`
- **响应示例**：

```json
{
  "code": "SUCCESS",
  "message": "操作成功",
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

- **错误码**：`VALIDATION_ERROR`
- **业务校验**：仅返回请求头用户自身的报名记录。

### 5.4 报名活动

- **接口名称**：报名活动
- **URL**：`/api/v1/activities/{activityId}/registrations`
- **方法**：`POST`
- **权限**：学生
- **请求参数**：路径参数 `activityId`，无请求体。
- **请求示例**：`POST /api/v1/activities/1/registrations`
- **响应示例**：

```json
{
  "code": "SUCCESS",
  "message": "报名成功",
  "data": {
    "registrationId": 8,
    "activityId": 1,
    "status": "WAITLISTED",
    "waitlistNo": 2,
    "signedUpAt": "2026-11-15 10:00:00"
  }
}
```

- **错误码**：`NOT_FOUND`、`ACTIVITY_NOT_PUBLISHED`、`ACTIVITY_SIGNUP_NOT_OPEN`、`ACTIVITY_CANCELED`、`DUPLICATE_REGISTRATION`
- **业务校验**：
  - 当前用户必须是启用的学生；
  - 活动必须已发布、未取消且处于报名窗口；
  - 使用活动记录锁与唯一索引防止超额及重复报名；
  - 有名额时写入 `SIGNED_UP` 和报名成功通知；满额时写入 `WAITLISTED` 和候补通知。

### 5.5 取消报名

- **接口名称**：取消报名
- **URL**：`/api/v1/registrations/{registrationId}/cancel`
- **方法**：`POST`
- **权限**：报名本人
- **请求参数**：路径参数 `registrationId`，无请求体。
- **请求示例**：`POST /api/v1/registrations/1/cancel`
- **响应示例**：

```json
{
  "code": "SUCCESS",
  "message": "取消报名成功",
  "data": {
    "registrationId": 1,
    "status": "CANCELED",
    "promotedRegistrationId": 3
  }
}
```

- **错误码**：`NOT_FOUND`、`FORBIDDEN`、`CANCEL_DEADLINE_PASSED`、`REGISTRATION_STATUS_INVALID`
- **业务校验**：
  - 仅报名本人可操作；
  - 仅 `SIGNED_UP`、`WAITLISTED` 可取消；
  - 当前时间必须早于 `startTime - 24小时`；
  - 取消已报名记录时，事务内将最早候补更新为 `SIGNED_UP`，并写递补通知；
  - 取消候补记录仅更新其状态和候补人数。

### 5.6 查询通知列表

- **接口名称**：查询我的通知
- **URL**：`/api/v1/me/notifications`
- **方法**：`GET`
- **权限**：已登录用户
- **请求参数**：`pageNo`、`pageSize`、`isRead`（可选）。
- **请求示例**：`GET /api/v1/me/notifications?pageNo=1&pageSize=10&isRead=false`
- **响应示例**：

```json
{
  "code": "SUCCESS",
  "message": "操作成功",
  "data": {
    "items": [
      {
        "id": 3,
        "activityId": 1,
        "notificationType": "WAITLISTED",
        "title": "进入候补",
        "content": "“大学生生涯规划主题讲座”名额已满，您已进入候补队列第 1 位。",
        "isRead": false,
        "createdAt": "2026-11-10 09:10:00"
      }
    ],
    "pageNo": 1,
    "pageSize": 10,
    "total": 1,
    "totalPages": 1
  }
}
```

- **错误码**：`VALIDATION_ERROR`
- **业务校验**：仅返回当前用户通知，按 `createdAt DESC` 排序。

## 6. 管理端接口

### 6.1 创建活动草稿

- **接口名称**：创建活动草稿
- **URL**：`/api/v1/admin/activities`
- **方法**：`POST`
- **权限**：管理员
- **请求参数**：

```json
{
  "title": "校园沟通表达培训",
  "coverUrl": "https://example.com/covers/training-02.png",
  "activityType": "TRAINING",
  "location": "实践中心 C203",
  "startTime": "2027-01-10 14:00:00",
  "endTime": "2027-01-10 17:00:00",
  "signupStartTime": "2026-12-10 09:00:00",
  "signupEndTime": "2027-01-08 18:00:00",
  "capacity": 40,
  "description": "围绕表达、协作与展示进行互动训练。"
}
```

- **响应示例**：

```json
{
  "code": "SUCCESS",
  "message": "创建成功",
  "data": {
    "id": 4,
    "status": "DRAFT"
  }
}
```

- **错误码**：`FORBIDDEN`、`VALIDATION_ERROR`
- **业务校验**：标题、地点、说明必填；`capacity > 0`；开始时间早于结束时间；报名开始早于报名截止，且报名截止早于活动开始。

### 6.2 发布活动

- **接口名称**：发布活动
- **URL**：`/api/v1/admin/activities/{activityId}/publish`
- **方法**：`POST`
- **权限**：管理员
- **请求参数**：路径参数 `activityId`，无请求体。
- **请求示例**：`POST /api/v1/admin/activities/3/publish`
- **响应示例**：

```json
{
  "code": "SUCCESS",
  "message": "发布成功",
  "data": {
    "id": 3,
    "status": "PUBLISHED",
    "publishedAt": "2026-12-01 10:00:00"
  }
}
```

- **错误码**：`NOT_FOUND`、`FORBIDDEN`、`REGISTRATION_STATUS_INVALID`
- **业务校验**：仅 `DRAFT` 可发布，且重新校验活动及报名时间合法性。

### 6.3 取消活动

- **接口名称**：取消活动
- **URL**：`/api/v1/admin/activities/{activityId}/cancel`
- **方法**：`POST`
- **权限**：管理员
- **请求参数**：

```json
{
  "reason": "场地临时不可用，活动取消。"
}
```

- **请求示例**：`POST /api/v1/admin/activities/1/cancel`
- **响应示例**：

```json
{
  "code": "SUCCESS",
  "message": "活动已取消",
  "data": {
    "id": 1,
    "status": "CANCELED",
    "canceledAt": "2026-11-16 11:00:00",
    "notifiedCount": 3
  }
}
```

- **错误码**：`NOT_FOUND`、`FORBIDDEN`、`REGISTRATION_STATUS_INVALID`
- **业务校验**：仅 `DRAFT`、`PUBLISHED` 可取消；取消原因必填、最长 500 字；为未取消的报名和候补用户创建取消通知。

### 6.4 查询活动报名名单

- **接口名称**：查询活动报名名单
- **URL**：`/api/v1/admin/activities/{activityId}/registrations`
- **方法**：`GET`
- **权限**：管理员
- **请求参数**：`pageNo`、`pageSize`、`status`（可选）。
- **请求示例**：`GET /api/v1/admin/activities/1/registrations?pageNo=1&pageSize=20`
- **响应示例**：

```json
{
  "code": "SUCCESS",
  "message": "操作成功",
  "data": {
    "items": [
      {
        "registrationId": 1,
        "studentId": "20260001",
        "studentName": "学生甲",
        "status": "SIGNED_UP",
        "waitlistNo": null,
        "signedUpAt": "2026-11-10 09:05:00",
        "checkedInAt": null
      }
    ],
    "pageNo": 1,
    "pageSize": 20,
    "total": 3,
    "totalPages": 1
  }
}
```

- **错误码**：`NOT_FOUND`、`FORBIDDEN`
- **业务校验**：默认排序为已报名/已签到在前，其次按报名时间；候补用户按 `waitlistNo` 升序。

### 6.5 管理员签到

- **接口名称**：活动签到
- **URL**：`/api/v1/admin/activities/{activityId}/registrations/{registrationId}/check-in`
- **方法**：`POST`
- **权限**：管理员
- **请求参数**：路径参数 `activityId`、`registrationId`，无请求体。
- **请求示例**：`POST /api/v1/admin/activities/1/registrations/1/check-in`
- **响应示例**：

```json
{
  "code": "SUCCESS",
  "message": "签到成功",
  "data": {
    "registrationId": 1,
    "status": "CHECKED_IN",
    "checkedInAt": "2026-12-20 13:20:00"
  }
}
```

- **错误码**：`NOT_FOUND`、`FORBIDDEN`、`CHECKIN_TIME_INVALID`、`REGISTRATION_STATUS_INVALID`
- **业务校验**：活动必须已发布；当前时间在活动开始前 2 小时到活动结束时间内；报名状态必须是 `SIGNED_UP`；重复签到应按幂等成功返回当前签到结果。

## 7. 后端开发任务清单（由易到难）

1. 初始化 Spring Boot 3 单体工程、统一包结构和环境配置。
2. 执行数据库脚本，配置 MySQL、MyBatis-Plus 和分页插件。
3. 创建活动、报名、用户、通知实体与枚举。
4. 实现统一响应体、全局异常、错误码和参数校验。
5. 实现 `X-Student-Id` 解析、当前用户查询及管理员权限拦截。
6. 实现活动列表、活动详情、我的报名、通知列表查询。
7. 实现管理员创建活动草稿和发布活动。
8. 实现管理员取消活动、报名名单查询。
9. 实现学生报名、名额判断、候补记录与通知落库。
10. 实现取消报名、事务控制和候补自动递补。
11. 实现管理员签到与签到时间窗口控制。
12. 引入 Redis 锁或数据库悲观锁，完成高并发报名一致性测试。
13. 引入 RocketMQ 处理通知异步落库、消费者幂等和失败重试。
14. 编写单元测试、事务并发测试、状态流转测试及 Apifox/Postman 联调集合。
