# BackendCloud 工程化方案对话记录

## 日期
2026-06-07

## 用户需求
当前 `backendcloud` 是 backend(4000) 与 matchingsystem(4001) 多模块 Maven 工程，配置（数据库、Redis、JWT、OSS）散落在 `application.properties` 中，构建依赖手工 `mvn clean package` + `java -jar`。请给出完整工程化方案：Dockerfile（多阶段构建，分别产出两个镜像）、docker-compose 本地编排（含 MySQL/Redis）、GitHub Actions CI（编译 + 单测 + 镜像推送）、配置外置到环境变量/Nacos、健康检查端点与日志规范。

## 实现方案总览

### 1. Docker 多阶段构建

#### Backend 镜像
- 位置：[backend/Dockerfile](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/backend/Dockerfile)
- 阶段一：使用 `maven:3.8.6-openjdk-8-slim` 编译打包
- 阶段二：使用 `openjdk:8-jre-slim` 作为运行时镜像
- 设置时区为 `Asia/Shanghai`
- 默认 JVM 参数：`-Xms256m -Xmx512m`

#### MatchingSystem 镜像
- 位置：[matchingsystem/Dockerfile](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/matchingsystem/Dockerfile)
- 同样采用多阶段构建
- 默认 JVM 参数：`-Xms128m -Xmx256m`

### 2. Docker Compose 本地编排
- 位置：[docker-compose.yml](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/docker-compose.yml)
- 包含 4 个服务：
  - mysql:8.0 (端口 3306)
  - redis:7-alpine (端口 6379)
  - backend (端口 4000)
  - matchingsystem (端口 4001)
- 服务间通过 `backendcloud-network` 内部网络通信
- 数据持久化使用命名卷
- 所有服务均配置健康检查
- 环境变量示例：[.env.example](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/.env.example)

### 3. GitHub Actions CI/CD
- 位置：[.github/workflows/ci-cd.yml](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/.github/workflows/ci-cd.yml)
- 包含 3 个 Job：
  - build-and-test：构建与测试（MySQL + Redis 服务容器）
  - build-and-push-images：镜像构建推送至 ghcr.io
  - code-quality：代码质量检查

### 4. 配置外置改造
- 新增配置属性类：
  - [JwtProperties.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/backend/src/main/java/com/myweb/backend/config/JwtProperties.java)
  - [OssProperties.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/backend/src/main/java/com/myweb/backend/config/OssProperties.java)
- 重构工具类：
  - [JwtUtil.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/backend/src/main/java/com/myweb/backend/utils/JwtUtil.java)
  - [Oss.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/backend/src/main/java/com/myweb/backend/utils/Oss.java)
- 配置优先级：环境变量 > application.properties > 默认值
- 启动类添加 `@ConfigurationPropertiesScan` 注解

### 5. 健康检查端点
- 已开启的 Actuator 端点：
  - `/actuator/health` - 健康检查
  - `/actuator/info` - 应用信息
  - `/actuator/metrics` - 指标信息
  - `/actuator/prometheus` - Prometheus 格式指标
- 自定义健康检查：
  - [DatabaseHealthIndicator.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/backend/src/main/java/com/myweb/backend/config/health/DatabaseHealthIndicator.java)
  - [RedisHealthIndicator.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/backend/src/main/java/com/myweb/backend/config/health/RedisHealthIndicator.java)
- Kubernetes 探针：
  - `/actuator/health/liveness` - 存活探针
  - `/actuator/health/readiness` - 就绪探针
- 更新 SecurityConfig 放行 `/actuator/**` 端点

### 6. 日志规范
- 配置文件：
  - backend: [logback-spring.xml](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/backend/src/main/resources/logback-spring.xml)
  - matchingsystem: [logback-spring.xml](file:///home/jiangyong/ws/bytedance/solo0601/JY-060/JY-060-22/backendcloud/matchingsystem/src/main/resources/logback-spring.xml)
- 特性：
  - INFO 和 ERROR 分级输出
  - 异步写入提升性能
  - 按天 + 大小滚动（100MB/文件），自动压缩
  - 保留 30 天，总大小限制
  - 统一日志格式，支持 MDC traceId
  - 包级别日志控制

## 快速使用指南

### 本地开发
```bash
# 1. 启动依赖中间件
cd backendcloud
docker-compose up -d mysql redis

# 2. 本地运行应用
./mvnw spring-boot:run -pl backend
./mvnw spring-boot:run -pl matchingsystem
```

### Docker 完整部署
```bash
cd backendcloud
cp .env.example .env
# 修改 .env 中的敏感配置
docker-compose up -d --build
```

### 健康检查验证
```bash
curl http://localhost:4000/actuator/health
curl http://localhost:4001/actuator/health
```

## 修改的文件列表

### 新增文件
- backendcloud/backend/Dockerfile
- backendcloud/matchingsystem/Dockerfile
- backendcloud/docker-compose.yml
- backendcloud/.env.example
- backendcloud/.dockerignore
- backendcloud/docker/redis/redis.conf
- backendcloud/docker/mysql/init/.gitkeep
- .github/workflows/ci-cd.yml
- backendcloud/backend/src/main/java/com/myweb/backend/config/JwtProperties.java
- backendcloud/backend/src/main/java/com/myweb/backend/config/OssProperties.java
- backendcloud/backend/src/main/java/com/myweb/backend/config/health/DatabaseHealthIndicator.java
- backendcloud/backend/src/main/java/com/myweb/backend/config/health/RedisHealthIndicator.java
- backendcloud/backend/src/main/resources/logback-spring.xml
- backendcloud/matchingsystem/src/main/resources/logback-spring.xml

### 修改文件
- backendcloud/pom.xml
- backendcloud/backend/pom.xml（添加 actuator 依赖）
- backendcloud/matchingsystem/pom.xml（添加 actuator 依赖）
- backendcloud/backend/src/main/resources/application.properties（支持环境变量）
- backendcloud/matchingsystem/src/main/resources/application.properties（支持环境变量）
- backendcloud/backend/src/main/java/com/myweb/backend/utils/JwtUtil.java（从配置读取）
- backendcloud/backend/src/main/java/com/myweb/backend/utils/Oss.java（从配置读取）
- backendcloud/backend/src/main/java/com/myweb/backend/BackendApplication.java（添加 @ConfigurationPropertiesScan）
- backendcloud/matchingsystem/src/main/java/com/myweb/matchingsystem/MatchingSystemApplication.java（添加 @ConfigurationPropertiesScan）
- backendcloud/backend/src/main/java/com/myweb/backend/config/security/SecurityConfig.java（放行 actuator）
- backendcloud/matchingsystem/src/main/java/com/myweb/matchingsystem/config/SecurityConfig.java（放行 actuator）
