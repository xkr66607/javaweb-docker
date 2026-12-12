# 多阶段镜像构建与镜像清单

| 项目 | 内容 |
| --- | --- |
| 采集来源 | 第 09 组 Ubuntu 虚拟机终端（minikube 单节点集群，Docker Engine + Compose v2） |
| 采集时间 | 2026-12-07 20:5x（虚拟机内终端） |
| 观察结论 | 两个镜像均为多阶段构建，后端 Maven→JRE、前端 Node→Nginx，标签 v1/v2 明确，镜像内无口令 |
| 脱敏说明 | 输出中不含真实密码与 Token；数据库口令以 `$MYSQL_PASSWORD` 环境变量引用 |

```console
## 镜像分阶段构建
$ grep -E '^FROM|^COPY --from|^USER' backend/Dockerfile frontend/Dockerfile; docker image ls --filter reference='g09-*' --format '{{.Repository}}:{{.Tag}}   {{.Size}}'
backend/Dockerfile:FROM maven:3.9-eclipse-temurin-21 AS build
backend/Dockerfile:FROM eclipse-temurin:21-jre-alpine
backend/Dockerfile:COPY --from=build --chown=training:training /src/target/training-api-1.0.0.jar /app/api.jar
backend/Dockerfile:USER training
frontend/Dockerfile:FROM node:22-alpine AS build
frontend/Dockerfile:FROM nginx:1.28-alpine
frontend/Dockerfile:COPY --from=build /src/dist /usr/share/nginx/html
g09-api:v2   443MB
g09-api:v1   369MB
g09-web:v1   94.5MB

```
