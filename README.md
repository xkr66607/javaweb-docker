# G09 · 校园实训任务管理平台

T53，供 Java Web 后端开发技术和 Docker 云容器与管理技术期末考查。教师发布班级任务，学生领取并提交成果，教师评审后归档。系统保留退回重交的历史版本，标记逾期提交，按任务统计提交率和平均分。

## 虚拟机快速启动

需要 Docker Engine 与 Docker Compose。首次启动使用空的 MySQL 数据卷。数据库初始化脚本按文件名以 schema、seed 的顺序执行。

```bash
cp .env.example .env
chmod 600 .env
# 填写 MYSQL_PASSWORD、MYSQL_ROOT_PASSWORD、DEMO_PASSWORD
# 用 openssl rand -base64 48 生成 JWT_KEY
docker compose config --quiet
docker compose up -d --build --wait
docker compose ps
```

打开虚拟机的 18090 端口。默认入口为 `http://<虚拟机地址>:18090`。Knife4j 入口是 `/doc.html`，原始 OpenAPI 文档位于 `/v3/api-docs`。

模拟账号为 `admin`、`teacher01`、`teacher02`、`student01` 至 `student10`。首次启动时，后端使用 `DEMO_PASSWORD` 给空密码的种子账号生成 BCrypt 散列。已有账号保留原散列，修改环境变量只会影响刚初始化的种子账号。学生也可自行注册，由管理员分配班级。

## 本地构建

后端使用 Java 21 和 Maven。准备 MySQL 8 的 `ctts_g09` 空库并依次执行 `database/schema.sql`、`database/seed.sql`。设置 `DB_URL`、`DB_USER`、`DB_PASSWORD`、`JWT_KEY`；使用模拟账号时同时设置 `DEMO_PASSWORD`。

```bash
cd backend
mvn package
java -jar target/training-api-1.0.0.jar
```

前端使用 Node 22。独立开发时通过 Vite 代理连接本机 8080 后端，可用 `VITE_PROXY_TARGET` 覆盖目标。

```bash
cd frontend
npm ci
npm run dev
npm run build
```

## Kubernetes 与验收

- [需求与状态流程](docs/requirements.md)、[ER 图与数据表](docs/database-design.md)
- [操作手册](docs/runbook.md)、[验收与答辩入口](docs/business-flow-record.md)
- [接口文档](docs/api-doc)、[Postman 测试集合](docs/api-test)
- [部署与演练记录](docs/operation-record.md)、[F4 故障工单](docs/incident-record.md)
- [人员贡献](docs/contribution-table.md)、[AI 使用说明](docs/ai-usage-statement.md)

## 双课程提交材料

- [课程设计报告（Word）](deliverables/G09-校园实训任务管理平台-课程设计报告.docx)
- [双课程答辩 PPT](deliverables/G09-校园实训任务管理平台-答辩.pptx)
- [双课程实操演示视频（正式提交）](deliverables/G09-校园实训任务管理平台-双课程实操演示.mp4)

报告和 PPT 各一份，都覆盖 Java Web 与 Docker。视频先演示学生提交、教师退回、再次提交和归档，再进入 Ubuntu 虚拟机演示 Compose 和 Kubernetes。播放器支持按章节跳转。两次演练的日期与结果见[操作记录](docs/operation-record.md)。
