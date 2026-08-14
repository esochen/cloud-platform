# CloudPlatform 云文档平台

[![CI](https://github.com/esochen/cloud-platform/actions/workflows/ci.yml/badge.svg)](https://github.com/esochen/cloud-platform/actions/workflows/ci.yml)

CloudPlatform 是一个基于原生 Java Web 技术构建的云文档与协作知识库平台。项目保留 Servlet + JDBC + MVC 架构，覆盖用户认证、公开/私有知识库、协作管理员、Markdown 文章以及围绕文章的互动能力，适合作为 Java Web 学习项目、课程设计和简历项目展示。

## 技术栈

- 后端：Java 17、Servlet 4、JDBC、HikariCP、Jackson、JUnit 4
- 数据库：MySQL 8
- 前端：Vue 3、Vite、Element Plus、Axios、Marked、DOMPurify
- 部署：Maven WAR、外部 Tomcat 8.5+（推荐 Tomcat 9.x；当前使用 `javax.servlet`，不直接兼容 Tomcat 10）

## 核心功能

- Session 用户认证：注册、邮箱验证码、登录、退出、当前用户查询
- 公开与私有知识库、知识库创建者与管理员协作
- 管理员邀请、列表和移除
- Markdown 文章创建、编辑、删除、详情、列表与搜索
- 树形评论、点赞与点赞状态
- 文章收藏与“我的收藏”
- 当前用户最近浏览历史
- PNG/JPEG 安全上传与外部持久目录访问
- Vue History 路由及 Tomcat context path 部署

## 安全与工程化亮点

- 使用 BCrypt 保存新密码，旧明文账号首次成功登录后自动升级哈希
- 用户身份只从 `session.currentUser` 获取，写操作在服务端完成权限校验
- 私有知识库文章的列表、搜索、收藏和浏览历史在 SQL 层过滤，避免内存过滤导致数据泄露
- Markdown 经 `marked.parse()` 后统一使用 DOMPurify 清洗，阻止脚本、事件属性和危险链接
- 图片保存为稳定的 `upload://` 文件键，实际文件存放在 Web/WAR 之外
- HikariCP 统一管理数据库连接，DAO 使用 try-with-resources 释放 JDBC 资源
- 数据库密码使用本地私有 `db.properties`，邮件授权信息与上传目录使用环境变量
- 客户端错误响应不暴露 SQL、SMTP 异常原文或堆栈

## 目录结构

```text
CloudPlatform/
├─ backend/
│  ├─ src/main/java/com/zja/
│  │  ├─ dao/            # JDBC DAO 与实现
│  │  ├─ model/          # 数据模型与统一响应
│  │  ├─ service/        # 业务与权限校验
│  │  ├─ servlet/        # HTTP API
│  │  ├─ filter/         # SPA History fallback
│  │  └─ util/           # 认证、连接池、密码、上传等工具
│  ├─ src/main/resources/
│  ├─ src/main/webapp/   # Vite 构建后进入 WAR 的静态资源
│  ├─ src/test/          # 后端自动化测试
│  └─ pom.xml
├─ frontend/
│  ├─ src/views/         # Vue 页面
│  ├─ src/components/    # 应用外壳与公共组件
│  ├─ src/router/        # Vue Router
│  ├─ src/utils/         # Axios、Markdown、上传 URL 工具
│  └─ vite.config.js
├─ database/
│  ├─ schema.sql         # 全新空数据库初始化
│  ├─ demo-data.sql      # 可选、脱敏演示内容
│  └─ migrations/        # 旧数据库 V001-V004 增量升级
├─ .gitignore
└─ README.md
```

## 环境要求

- JDK 17
- Maven 3.8+
- MySQL 8
- Node.js 18+ 与 npm
- Tomcat 8.5+，推荐 Tomcat 9.x

确认命令可用：

```powershell
java -version
mvn -version
node -v
npm -v
mysql --version
```

## 配置

### 数据库配置

复制模板生成本地私有配置：

```powershell
Copy-Item backend/src/main/resources/db.properties.example backend/src/main/resources/db.properties
```

在本地编辑 `db.properties` 的占位符。真实文件已被 `.gitignore` 忽略，禁止提交数据库连接地址、用户名或密码。仓库中的 `db.properties.example` 只能保留占位符。

### 环境变量

| 变量 | 用途 | 必需性 |
| --- | --- | --- |
| `MAIL_FROM_EMAIL` | SMTP 发件账号 | 使用注册验证码邮件时必需 |
| `MAIL_AUTH_CODE` | SMTP 授权码，不是邮箱登录密码 | 使用注册验证码邮件时必需 |
| `MAIL_SMTP_HOST` | SMTP 服务主机 | 使用注册验证码邮件时必需 |
| `APP_UPLOAD_DIR` | 图片外部持久化目录 | 可选；未设置时使用 `${user.home}/CloudPlatform/uploads` |

不要把这些值写进源码、README、SQL、提交记录或截图。环境变量修改后需要重启 Tomcat。

## 本地启动步骤

1. 安装并确认 JDK 17、Maven、MySQL 8、Node.js 和 Tomcat 可用。
2. 创建空数据库并执行 `database/schema.sql`；已有旧库则改为依次执行 V001-V004。
3. 从 `db.properties.example` 复制本地 `db.properties`，只在本机填写连接配置。
4. 按需配置邮件和外部上传目录环境变量。
5. 在 `frontend` 目录执行 `npm ci`、`npm run build`。
6. 在 `backend` 目录执行 `mvn test`、`mvn package`。
7. 将 WAR 以 `backend_war.war` 部署到外部 Tomcat，启动后访问 `http://localhost:8080/backend_war/`。

## 数据库初始化与升级

### 全新空数据库

新建空数据库后，只执行 [database/schema.sql](database/schema.sql)。该文件已经包含 V001-V004 之后的最终核心结构，不需要再执行 migrations。

MySQL 客户端示例：

```sql
CREATE DATABASE cloud_platform CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE cloud_platform;
SOURCE D:/path/to/CloudPlatform/database/schema.sql;
```

`schema.sql` 只创建当前使用的八张核心表：`user`、`knowledge_base`、`knowledgebase_admin`、`article`、`comment`、`likes`、`article_view_history`、`article_favorite`。它不包含账号、密码、邮箱、旧 `favorite` 表或聊天、组织、部门等未实现模块。

### 旧数据库升级

已有旧库不能执行 `schema.sql`，应先备份，再按顺序、每个版本仅执行一次：

1. `V001__fix_knowledge_base_admin.sql`：把历史拼写错误列改为 `knowledge_base_id`。
2. `V002__knowledgebase_admin_constraints.sql`：检查重复/孤立数据后增加管理员组合唯一约束和外键。
3. `V003__article_view_history_integrity.sql`：检查孤立历史后增加用户、文章级联外键。
4. `V004__article_favorite.sql`：创建独立 `article_favorite` 表，不迁移或删除旧 `favorite` 数据。

V002、V003 遇到脏数据会主动中止，需人工检查后再执行；不要通过删除数据绕过检查。若旧库已经手工完成某项变更，应先核对结构，不要盲目重复执行对应迁移。

### 可选演示内容

仓库不提供固定演示账号。先通过注册页创建本地账号，然后在同一个 MySQL 会话中设置其本地 ID 并导入：

```sql
USE cloud_platform;
SET @demo_user_id = 你的本地用户ID;
SOURCE D:/path/to/CloudPlatform/database/demo-data.sql;
```

`demo-data.sql` 只添加脱敏的公开知识库和 Markdown 文章，不包含用户、密码、邮箱、头像或个人数据。

## 构建与部署

### 构建前端

Vite 默认 context path 为 `/backend_war/`，构建产物会写入 `backend/src/main/webapp`：

```powershell
Set-Location frontend
npm ci
npm run build
Set-Location ..
```

如果 WAR 使用其他 context path，应在构建前设置 `VITE_CONTEXT_PATH`，并确保以 `/` 开头和结尾：

```powershell
$env:VITE_CONTEXT_PATH = '/cloudplatform/'
npm --prefix frontend run build
```

### 后端测试与 WAR 打包

```powershell
Set-Location backend
mvn test
mvn package
Set-Location ..
```

WAR 输出：`backend/target/backend-1.0-SNAPSHOT.war`。

### 部署到外部 Tomcat

默认前端 base 为 `/backend_war/`，因此把 WAR 复制并命名为 `backend_war.war`：

```powershell
Copy-Item backend/target/backend-1.0-SNAPSHOT.war <TOMCAT目录>/webapps/backend_war.war
```

启动 Tomcat 后访问：

```text
http://localhost:8080/backend_war/
```

图片不保存在 WAR 中。生产或长期演示环境建议显式配置 `APP_UPLOAD_DIR`，确保重新部署 WAR 后图片仍然存在。

## 常用接口概览

所有前端请求通过统一 Axios 实例拼接 `${BASE_URL}api`，不要在页面中写死 `/api` 或 Tomcat context path。

| 模块 | 方法与路径 | 说明 |
| --- | --- | --- |
| 认证 | `POST /api/auth/register` | 注册 |
| 认证 | `POST /api/auth/login` | Session 登录 |
| 认证 | `GET /api/auth/current` | 获取当前安全用户信息 |
| 认证 | `POST /api/auth/logout` | 退出登录 |
| 邮件 | `POST /api/auth/sendEmailCode` | 发送注册验证码 |
| 知识库 | `POST /api/kb/create` | 创建知识库 |
| 知识库 | `GET /api/knowledgebase/my` | 我创建的知识库 |
| 知识库 | `GET /api/home/managed-kbs` | 我创建或管理的知识库 |
| 管理员 | `GET /api/knowledgebase/admins` | 管理员列表 |
| 管理员 | `POST /api/knowledgebase/inviteAdmin` | 邀请管理员 |
| 管理员 | `POST /api/knowledgebase/removeAdmin` | 移除管理员 |
| 文章 | `GET /api/article/get` | 读取文章详情 |
| 文章 | `GET /api/article/list` | 文章列表 |
| 文章 | `GET /api/article/search` | 权限过滤搜索 |
| 文章 | `POST /api/article/create` | 新建文章 |
| 文章 | `POST /api/article/update` | 修改文章 |
| 文章 | `POST /api/article/delete` | 删除文章 |
| 评论 | `GET/POST/DELETE /api/comment` | 评论树、发布和删除 |
| 点赞 | `POST /api/article/like`、`POST /api/article/unlike` | 点赞切换 |
| 收藏 | `POST /api/article/favorite`、`POST /api/article/unfavorite` | 收藏切换 |
| 收藏 | `GET /api/article/favorites` | 我的收藏 |
| 历史 | `GET /api/viewHistory/list` | 我的最近浏览 |
| 历史 | `POST /api/viewHistory/delete`、`deleteAll` | 删除或清空历史 |
| 图片 | `POST /api/upload/image` | 登录用户上传 PNG/JPEG |
| 图片 | `GET /api/upload/image/{uuid.ext}` | 受控图片访问 |

接口统一返回：

```json
{
  "success": true,
  "message": "提示文本",
  "data": null
}
```

## 测试

当前自动化测试共 **26 项**，覆盖 BCrypt、旧密码升级、管理员权限、邮件安全诊断、上传引用、浏览历史和文章收藏等关键逻辑。

```powershell
mvn -f backend/pom.xml test
npm --prefix frontend run build
mvn -f backend/pom.xml package
git diff --check
```

提交前还应确认 `git status` 不包含 `db.properties`、日志、上传文件、WAR、ZIP、真实账号、邮箱或授权码。
