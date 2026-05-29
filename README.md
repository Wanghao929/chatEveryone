# ChatEveryone

社交聊天管理系统 — Spring Boot + React 全栈项目。

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Spring Boot 3.3.5, Java 21, Spring Security, JPA, WebSocket, JWT, JavaMail |
| 数据库 | MySQL 8 |
| 前端 | React 18, Vite, React Router, Axios |

## 功能

- 用户注册 / 登录（JWT 认证）
- 密码重置（邮箱验证码）
- 好友管理（添加 / 删除 / 请求处理）
- 实时聊天（WebSocket）

## 项目结构

```
chatEveryone/
├── backend/                  # Spring Boot 后端
│   ├── src/main/java/com/chat/
│   │   ├── config/           # Security, CORS, WebSocket 配置
│   │   ├── controller/       # REST 控制器
│   │   ├── dto/              # 数据传输对象
│   │   ├── entity/           # JPA 实体
│   │   ├── repository/       # 数据仓库
│   │   ├── service/          # 业务逻辑
│   │   ├── util/             # JWT 工具
│   │   └── websocket/        # WebSocket 处理器
│   ├── src/main/resources/
│   │   └── application.yml   # 应用配置
│   ├── mvnw.cmd              # Maven Wrapper（Windows）
│   ├── start-backend.bat     # 后端启动脚本
│   └── pom.xml
├── frontend/                 # React 前端
│   ├── src/
│   │   ├── api/              # API 请求封装
│   │   ├── components/       # Chat, Login, Register, Profile 等
│   │   ├── context/          # Auth 上下文
│   │   └── App.jsx           # 路由入口
│   ├── start-frontend.bat    # 前端启动脚本
│   └── package.json
└── start-all.bat             # 一键启动
```

## 环境要求

- **Java 21** — 默认路径 `C:\Program Files\Java\jdk-21.0.11.10-hotspot`
- **Node.js** — 16 以上
- **MySQL 8** — 需运行在本地
- **MailDev**（可选）— 本地邮件测试工具

## 数据库准备

```sql
CREATE DATABASE IF NOT EXISTS chat_everyone DEFAULT CHARACTER SET utf8mb4;
```

默认连接配置（在 `backend/src/main/resources/application.yml` 中）：

```yaml
datasource:
  url: jdbc:mysql://localhost:3306/chat_everyone
  username: root
  password: root
```

如不一致请修改。

## 邮件配置（本地测试）

项目使用 MailDev 进行本地邮件测试。`application.yml` 已配置：

```yaml
mail:
  host: localhost
  port: 1025   # MailDev 默认 SMTP 端口
  properties:
    mail.smtp.auth: false
```

### 启动 MailDev

```bash
npm install -g maildev   # 仅首次安装
maildev
```

启动后访问 **http://localhost:1080** 查看所有发出的邮件（包括密码重置验证码）。

### 恢复真实邮箱

上线时将 `application.yml` 中的邮件配置改为真实 SMTP：

```yaml
mail:
  host: smtp.qq.com
  port: 587
  username: your-email@qq.com
  password: your-smtp-auth-code
  properties:
    mail.smtp.auth: true
    mail.smtp.starttls.enable: true
```

## 快速启动

### 方式一：一键启动（推荐）

双击项目根目录的 **`start-all.bat`**，自动启动前后端。
所有 .bat/.cmd 文件使用的不要是 Linux 换行符 (LF)，而是 Windows 要求的标准 CRLF (\r\n)才行

### 方式二：分别启动

**后端：**

```batch
cd backend
.\mvnw.cmd spring-boot:run
```

或双击 `backend\start-backend.bat`

端口：**8080**

**前端：**

```batch
cd frontend
npm install    # 仅首次
npm run dev
```

或双击 `frontend\start-frontend.bat`

端口：**3000**

## 停止服务

- 在启动窗口按 `Ctrl + C`
- 或强制终止：`taskkill /PID <pid> /F`（先用 `netstat -ano | findstr ":8080"` 查 PID）

## 访问地址

| 地址 | 说明 |
|------|------|
| http://localhost:3000 | 前端页面 |
| http://localhost:8080 | 后端 API |
| http://localhost:1080 | MailDev 邮件预览（需先启动 MailDev） |

## API 代理

前端开发模式下通过 Vite proxy 将 `/api` 和 `/ws` 请求代理到后端 8080 端口，无需处理跨域。
