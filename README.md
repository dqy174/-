# CampusQuota（知行约）

面向校园活动管理与学生报名的微信小程序项目，前后端统一维护在本仓库中。

## 项目结构

```text
CampusQuota/
├─ frontend/                 # Taro + React + TypeScript 微信小程序前端
├─ backend/                  # Spring Boot 单体后端
└─ README.md
```

## 技术栈

- 前端：Taro 4、React 18、TypeScript、Zustand
- 后端：Java 17、Spring Boot 3、MyBatis-Plus、Maven
- 数据库：MySQL 5.7
- 缓存：Redis
- 消息中间件：RocketMQ（当前可按需启用）

## 已包含的主要功能

- 活动列表与活动详情
- 管理员创建、发布、取消活动
- 学生报名与取消报名
- 我的报名、通知和管理员报名管理页面
- Redis 缓存与报名并发控制

## 本地运行

### 1. 初始化数据库

在 MySQL 5.7 中执行：

```sql
source backend/docs/sql/campus_quota.sql;
```

如需异步事件相关表，再执行：

```sql
source backend/docs/sql/campus_quota_async_events.sql;
```

### 2. 配置后端

复制示例配置文件：

```powershell
Copy-Item backend\src\main\resources\application.yml.example backend\src\main\resources\application.yml
```

然后在 `application.yml` 中配置本机 MySQL，以及 Redis 与 RocketMQ 的连接信息。该文件已被 Git 忽略，不会提交密码或本地地址。

启动后端：

```powershell
cd backend
mvn spring-boot:run
```

### 3. 启动前端

```powershell
cd frontend
npm install
npm run dev:weapp
```

使用微信开发者工具打开前端编译输出目录后进行调试。

## Linux 中间件部署

Linux 虚拟机中的 Redis 与 RocketMQ **不是提交一条条终端历史命令**，而是应该将可复现的部署配置提交到仓库。

推荐在仓库中新增 `middleware/` 目录，提交以下非敏感文件：

```text
middleware/
├─ docker-compose.yml        # Redis、RocketMQ 容器编排
├─ rocketmq/
│  └─ broker.conf            # RocketMQ Broker 配置
└─ .env.example              # 环境变量示例，不放真实密码
```

不要提交以下内容：

- 真实 `.env` 文件及 Redis 密码
- Docker 数据卷中的 Redis 数据、RocketMQ 日志和消息数据
- 终端历史记录

部署时，在 Linux 中复制 `.env.example` 为 `.env`，填写真实密码和虚拟机 IP，然后执行：

```bash
docker compose up -d
```

> 当前仓库暂未包含 `middleware/` 目录；如果需要，我可以根据你现有 CentOS 7 的配置补齐这些可提交的部署文件。

## Git 提交说明

- `frontend/`：微信小程序前端源码
- `backend/`：Spring Boot 后端源码与数据库脚本
- `application.yml`、`.env`、`node_modules/`、`target/` 等本地文件已被忽略
