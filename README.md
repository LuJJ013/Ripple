# AI Assistant

Java 17、Spring Boot MVC、MyBatis-Plus、MySQL 8。使用 WebClient 调用 DeepSeek，当前支持登录后的单轮对话。

## 本地启动

1. 在 MySQL 中创建 ai_assistant 数据库，在该库中执行 schema.sql。已有 user 表可跳过建表。
2. 在项目根目录创建 local-secrets.yml，填入本地数据库凭据和至少 32 字节的随机 JWT 密钥。此文件已被 Git 忽略。更换 JWT 密钥后需要重新登录。

```yaml
spring:
  datasource:
    username: "填写数据库用户名"
    password: "填写数据库密码"
security:
  jwt-secret: "请替换为随机密钥"
```

3. 在环境变量 DEEPSEEK_API_KEY 中提供密钥，或将单行密钥保存到仓库上一级的 DSAPI.txt。Windows 下从项目根目录运行以下命令。

```powershell
.\start.cmd
```

此命令可直接在 PowerShell 中运行，无需更改脚本执行策略。看到 Started AiAssistantApplication 后保持窗口打开，按 Ctrl+C 停止服务。

脚本优先使用环境变量。IDE 直接启动时请把工作目录设为项目根目录并配置 DEEPSEEK_API_KEY。默认模型为 deepseek-flash，可通过 DEEPSEEK_MODEL 更改。默认数据库地址可用 DB_URL 覆盖。请勿提交本地凭据。

## 接口

| 请求 | 请求体 | 返回的 data |
| --- | --- | --- |
| POST /user/register | {"username":"alice","password":"替换为自己的密码"} | 注册成功 |
| POST /user/login | 同上 | JWT |
| GET /user/current | 无 | 当前用户名 |
| POST /chat/send | {"message":"你好"} | 模型回复 |

POST 请求使用 application/json。最后两个接口需在 Authorization 请求头中使用 Bearer 加空格和登录取得的 JWT。DeepSeek 密钥仅供服务端使用。

调用顺序为 JwtInterceptor → ChatController → ChatService → DeepSeekServiceImpl。每次只发送当前一条用户消息，最多等待 60 秒。HTTP 401 表示需要重新登录，429 表示限流，502 表示上游调用或响应异常，503 表示服务不可用，504 表示超时。具体原因见响应的 message。

## 测试

运行 `.\mvnw.cmd test`。自动化测试使用本地 HTTP 模拟服务，无需真实模型密钥，不消耗模型额度。
