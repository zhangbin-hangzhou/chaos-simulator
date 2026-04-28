# Chaos Simulator - 故障模拟平台

## 项目简介

Chaos Simulator 是一套轻量级的故障模拟工具，用于在测试环境中手动模拟服务停机和接口超时。平台采用 **Agent + Console** 中心化架构，业务项目引入 Agent JAR 即可自动注册到管理中心，通过唯一的 Web 管理界面对多个项目进行统一的故障注入管理。

### 核心能力

| 能力 | 说明 |
|------|------|
| 服务宕机模拟 | 指定接口直接返回 503，模拟服务不可用 |
| 接口超时模拟 | 指定接口延迟响应，可配置超时毫秒数 |
| 自动发现注册 | 业务项目启动时自动注册到管理中心 |
| 心跳保活 | Agent 每 10s 上报心跳，超时 30s 自动标记离线 |
| 统一管理界面 | 唯一 Console 管理界面，一站式管控所有项目 |
| 规则动态生效 | 创建/启用/禁用/删除规则即时生效，无需重启 |

---

## 系统架构

```
┌──────────────────────────────────────────────────────┐
│           chaos-simulator-console (:8200)             │
│  ┌────────────────────────────────────────────────┐   │
│  │  console-ui.html    唯一管理界面 (Web UI)        │   │
│  │  ProjectRegistry    项目注册中心 + 心跳监控       │   │
│  │  RegistryController 注册/心跳/注销 REST API      │   │
│  └────────────────────────────────────────────────┘   │
│           ↑ 启动注册          ↑ 心跳(10s)             │
│  ┌────────┴────────┐    ┌────┴───────────┐            │
│  │   项目 A         │    │   项目 B        │           │
│  │ Agent JAR (无UI) │    │ Agent JAR (无UI)│           │
│  │ ChaosFilter      │    │ ChaosFilter     │           │
│  │ RuleEngine       │    │ RuleEngine      │           │
│  │ ConsoleRegister  │    │ ConsoleRegister │           │
│  └──────────────────┘    └─────────────────┘           │
└──────────────────────────────────────────────────────┘
```

### 模块说明

| 模块 | 类型 | 说明 |
|------|------|------|
| `chaos-simulator-agent` | JAR 库 | 业务项目引入，提供 Filter 拦截 + 规则引擎 + 自动注册 |
| `chaos-simulator-console` | 独立应用 | 管理中心，提供注册中心 + Web 管理界面 |

---

## 项目结构

```
chaos-simulator/
├── pom.xml                                    # 父 POM (v2.0.0)
├── chaos-simulator-agent/                     # Agent 模块
│   ├── pom.xml
│   └── src/main/java/com/chaos/simulator/agent/
│       ├── autoconfigure/ChaosAgentAutoConfiguration.java
│       ├── filter/ChaosSimulatorFilter.java
│       ├── engine/RuleEngine.java
│       ├── model/
│       │   ├── FaultRule.java                 # 故障规则实体
│       │   ├── FaultType.java                 # 故障类型枚举
│       │   └── ProjectInfo.java               # 项目信息
│       ├── controller/ChaosRuleController.java
│       └── register/ConsoleRegisterService.java   # 注册+心跳
│
└── chaos-simulator-console/                   # Console 模块
    ├── pom.xml
    └── src/main/java/com/chaos/simulator/console/
        ├── ChaosConsoleApplication.java       # 启动类
        ├── registry/ProjectRegistry.java      # 注册中心
        ├── controller/
        │   ├── RegistryController.java         # 注册/心跳 API
        │   └── ConsoleUiController.java        # UI 路由
        └── resources/
            ├── application.yml
            └── static/console-ui.html          # 管理界面
```

---

## 快速开始

### 环境要求

| 组件 | 版本要求 |
|------|----------|
| JDK | 1.8+ |
| Maven | 3.6+ |
| Spring Boot | 2.7.x (业务项目) |

### 步骤一：编译安装 Agent 到本地仓库

```bash
cd chaos-simulator
mvn clean install -DskipTests
```

---

## 使用文档

### 在业务项目中引入 Agent

**1. 添加 Maven 依赖**

```xml
<dependency>
    <groupId>com.chaos</groupId>
    <artifactId>chaos-simulator-agent</artifactId>
    <version>2.0.0</version>
</dependency>
```

**2. 配置 application.yml**

```yaml
spring:
  application:
    name: your-service-name          # 必填: 项目名，在管理界面显示

server:
  port: 8080

chaos:
  simulator:
    enabled: true                    # 是否启用故障模拟，默认 true
    console-url: http://localhost:8200  # 必填: 管理中心地址
```

**3. 启动项目**

业务项目启动后，控制台将看到以下日志：

```
[ChaosAgent] 初始化规则引擎, projectName=your-service-name
[ChaosAgent] Filter已注册, urlPatterns=/*, order=-2147483638
[ChaosAgent] 本机地址: http://192.168.x.x:8080
[ChaosAgent] 已注册到Console: {code=200, message=注册成功}
```

此时打开 Console 管理界面，即可看到该项目出现在项目列表中。

### 使用管理界面

访问 Console 管理界面：`http://{console-host}:8200/chaos/ui`

**操作流程：**

1. 左侧面板自动显示所有已注册的项目（在线/离线状态一目了然）
2. 点击目标项目，右侧面板加载该项目的规则管理
3. 在创建表单中填写：
   - **URL 路径**: 使用 Ant 风格模式，如 `/api/user/**`
   - **故障场景**: 选择「宕机 (503)」或「超时」
   - **超时时间**: 选择超时场景时填写（单位：毫秒）
4. 点击「创建规则」→ 规则即时下发到目标项目并生效
5. 点击规则状态按钮可随时「启用/禁用」规则
6. 点击「删除」按钮移除规则

**URL 匹配示例：**

| 模式 | 匹配说明 |
|------|----------|
| `/api/user/query` | 精确匹配该接口 |
| `/api/user/**` | 匹配 `/api/user/` 下所有路径 |
| `/api/**` | 匹配 `/api/` 下所有接口 |
| `/order/create` | 精确匹配指定路径 |

---

## 部署文档

### Console 管理中心部署

Console 是一个独立的 Spring Boot 应用，需要单独部署运行。

**1. 打包**

```bash
cd chaos-simulator/chaos-simulator-console
mvn clean package -DskipTests
```

生成的 JAR 包位于 `target/chaos-simulator-console-2.0.0.jar`。

**2. 配置**

默认配置位于 `src/main/resources/application.yml`，部署时可通过外部配置覆盖：

```yaml
server:
  port: 9090                         # Console 监听端口

spring:
  application:
    name: chaos-simulator-console    # 应用名
```

**3. 启动**

```bash
# 开发环境
mvn spring-boot:run

# 生产环境
java -jar chaos-simulator-console-2.0.0.jar

# 指定外部配置
java -jar chaos-simulator-console-2.0.0.jar --spring.config.location=/path/to/application.yml
```

**4. 访问**

启动成功后访问 `http://{host}:9090/chaos/ui` 进入管理界面。

### Docker 部署（可选）

```dockerfile
FROM openjdk:8-jre-alpine
COPY target/chaos-simulator-console-2.0.0.jar /app.jar
EXPOSE 9090
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

```bash
docker build -t chaos-simulator-console:2.0.0 .
docker run -d -p 9090:9090 --name chaos-console chaos-simulator-console:2.0.0
```

### 多项目连接说明

```
Console 部署在:    http://chaos-console:9090
项目 A 配置:       chaos.simulator.console-url=http://chaos-console:9090
项目 B 配置:       chaos.simulator.console-url=http://chaos-console:9090
```

- Console 与各业务项目之间通过 HTTP 通信
- Agent 需要能访问 Console 的 `9090` 端口
- Console 需要能访问各业务项目的端口（用于下发规则）

---

## API 参考

### Agent 端 API（业务项目暴露）

业务项目引入 Agent 后，自动暴露以下接口供 Console 调用：

| 方法 | 路径 | 说明 |
|------|------|------|
| `GET` | `/chaos/api/rules` | 获取所有规则 |
| `POST` | `/chaos/api/rules` | 创建规则 |
| `PUT` | `/chaos/api/rules/{id}` | 更新规则 |
| `DELETE` | `/chaos/api/rules/{id}` | 删除规则 |
| `POST` | `/chaos/api/rules/{id}/toggle` | 启用/禁用规则 |
| `GET` | `/chaos/api/fault-types` | 获取故障类型列表 |

**创建规则请求体：**

```json
{
  "projectName": "demo-service",
  "urlPattern": "/api/user/**",
  "faultType": "DOWNTIME",
  "timeoutMs": null,
  "enabled": true
}
```

### Console 端 API（管理中心暴露）

| 方法 | 路径 | 说明 |
|------|------|------|
| `POST` | `/chaos/api/registry/register` | 项目注册 |
| `POST` | `/chaos/api/registry/heartbeat` | 心跳上报 |
| `POST` | `/chaos/api/registry/unregister` | 项目注销 |
| `GET` | `/chaos/api/registry/projects` | 获取所有已注册项目 |

**项目列表响应示例：**

```json
{
  "code": 200,
  "data": [
    {
      "projectName": "demo-service",
      "baseUrl": "http://192.168.1.99:8081",
      "description": "demo-service (http://192.168.1.99:8081)",
      "online": true,
      "lastHeartbeat": 1777283947413,
      "registerTime": "2026-04-27T17:57:27.108"
    }
  ],
  "total": 1
}
```

---

## 配置参考

### Agent 配置项

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `chaos.simulator.enabled` | `true` | 是否启用故障模拟 Filter |
| `chaos.simulator.console-url` | 空 | Console 管理中心地址，**必填** |
| `spring.application.name` | `unknown` | 项目名称，在管理界面显示 |

### Console 配置项

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `server.port` | `9090` | Console 监听端口 |

### 心跳参数

| 参数 | 值 | 说明 |
|------|-----|------|
| 心跳间隔 | 10 秒 | Agent 向 Console 上报心跳的频率 |
| 心跳超时 | 30 秒 | 超过此时长无心跳，Console 标记项目离线 |
| 超时检测间隔 | 15 秒 | Console 检查心跳超时的频率 |

> 以上心跳参数当前为硬编码，后续版本将支持通过配置文件自定义。

---

## 常见问题

**Q: 业务项目不配置 `console-url` 能正常运行吗？**

A: 可以。Agent 检测到未配置 `console-url` 时仅输出警告日志，Filter 和规则引擎正常初始化。但此时无法通过 Console 管理此项目。

**Q: 规则是持久化存储的吗？**

A: 当前版本规则存储在内存中，业务项目重启后规则丢失。后续版本将支持持久化存储。

**Q: 管理界面能同时管理多少项目？**

A: 理论上无上限，仅受内存限制。项目列表每 10 秒自动刷新。

**Q: 支持 Spring Boot 3.x 吗？**

A: 当前基于 Spring Boot 2.7.x 构建，使用 `javax.servlet` API。Spring Boot 3.x（Jakarta EE）需调整依赖后使用。

---

## 版本历史

| 版本 | 日期 | 变更 |
|------|------|------|
| 1.0.0 | 2026-04 | 初始版本：Embedded 模式，每个项目自带管理界面 |
| 2.0.0 | 2026-04 | 架构升级：Agent + Console 中心化，自动注册发现，唯一管理界面 |
