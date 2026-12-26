# 屿言 · AI 助手

使用 Java 17、Spring Boot MVC、MyBatis-Plus、JdbcTemplate 和 MySQL 8 管理用户与聊天记录。Vue 3 + TypeScript 提供网页，WebClient 直接调用 DeepSeek。支持注册、登录、Markdown 回复、复制、历史记录和删除会话。

## Windows 一键启动

本机已配置好时，双击项目目录的 **start.cmd**，或者在 PowerShell 中运行 `.\start.cmd`。无需修改 PowerShell 执行策略。

启动器检查本机 MySQL，按需安装前端依赖并构建 Vue 页面，然后启动 Spring Boot。服务就绪后自动打开 [本机首页](http://127.0.0.1:8080/)。网页和接口共用 8080 端口。保留终端窗口，按 Ctrl+C 停止应用，MySQL 继续运行。

- 第一次启动需要联网下载依赖，后续启动会复用已构建的页面。设置 ASSISTANT_OPEN_BROWSER=false 可关闭自动打开浏览器。
- 若本机 3306 端口未监听，启动器尝试启动 MySQL80。服务名可以用 MYSQL_SERVICE 指定。如果 Windows 拒绝启动服务，请在系统“服务”中启动 MySQL。指定 DB_URL 时跳过此检查，数据库连接由 Spring Boot 验证。
- 如果提示端口被占用，先检查是否已经在运行。默认仅监听本机 127.0.0.1。
- 首次使用点击“立即注册”。Enter 发送，Shift + Enter 换行。点击左侧“新对话”可开始独立会话。首次回复成功后才保存会话。删除会话将同时删除全部消息。

## 换电脑或首次配置

1. 安装 JDK 17、Node.js 22.12 或更高版本及 MySQL 8。在 MySQL 中创建 ai_assistant 数据库，授权应用账号在该库建表、读写。启动时通过 src/main/resources/schema.sql 创建缺失的表。
2. 在项目目录创建 local-secrets.yml，填入数据库凭据和至少 32 字节的随机 JWT 密钥。此文件已被 Git 忽略。更换 JWT 密钥后需要重新登录。

```yaml
spring:
  datasource:
    username: "填写数据库用户名"
    password: "填写数据库密码"
security:
  jwt-secret: "请替换为随机密钥"
```

3. 用环境变量 DEEPSEEK_API_KEY 提供密钥，或在仓库上一级的 DSAPI.txt 中保存单行密钥。环境变量优先。模型默认 deepseek-flash，可通过 DEEPSEEK_MODEL 更改。请勿提交凭据。
4. 运行 start.cmd。直接从 IDE 启动 Java 时需要先在 frontend 目录执行 npm ci 和 npm run build，在项目根目录启动 Java，并单独配置 DEEPSEEK_API_KEY。

## 接口

| 请求 | 请求体 | 返回的 data |
|---|---|---|
| POST /user/register | {"username":"alice","password":"请替换"} | 注册成功 |
| POST /user/login | 同上 | JWT |
| GET /user/current | 无 | 当前用户名 |
| POST /chat/send | {"message":"你好"} | 单轮回复，不保存 |
| POST /chat/conversations | {"message":"你好"} | 新会话 id 和 reply |
| POST /chat/conversations/{id} | {"message":"继续"} | 会话 id 和 reply |
| GET /chat/conversations | 无 | 当前用户的会话列表 |
| GET /chat/conversations/{id} | 无 | 按时间排序的消息 |
| DELETE /chat/conversations/{id} | 无 | null |

POST 使用 application/json。除登录注册外均需要 Authorization 请求头，值为 Bearer 加空格和登录取得的 JWT。DeepSeek 密钥仅供服务端使用。

## 一条消息如何处理

JwtInterceptor 验证登录身份。ChatController 接收请求，ChatService 校验消息并通过 ConversationStore 获取该用户本次会话的历史。最多带入最近 10 轮、约 32000 个 UTF-16 单元的历史，单次输入上限 8000 个 UTF-16 单元。DeepSeekServiceImpl 发送请求，最多等待 60 秒。成功后一次事务保存提问和回复，并用版本号防止并发覆盖。前端等待完整回答后显示，尚未实现流式输出。

## 开发与测试

- 项目根目录运行 `.\mvnw.cmd test`。自动化测试使用 H2 和本地模拟服务，无需真实模型密钥。
- 前端目录运行 `npm.cmd ci` 和 `npm.cmd run build` 完成依赖安装、类型检查和构建。开发时可运行 `npx.cmd vite`，由 Vite 代理本机后端请求。
- 打包前先完成前端构建，再运行 `.\mvnw.cmd package`。
