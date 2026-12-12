# 校园实训任务管理平台（T53）· Docker 期末综合项目

软工 2403 · 第 09 组 · 项目编号 T53 · 课程：《Docker 云容器与管理技术》
本目录放容器化与云原生交付物：多阶段镜像、Compose 编排、Kubernetes 清单、HPA、发布回滚与故障演练证据。

## 一、命名约定（与方案第五节一致）

| 项目 | 取值 |
| --- | --- |
| Namespace | `enterprise-g09` |
| Ingress Host | `g09.course.local` |
| 镜像 | `g09-web:v1`、`g09-api:v1`（升级演示用 `g09-api:v2`） |
| Service | `g09-frontend`、`g09-backend`、`g09-mysql` |
| 数据库名 | `ctts_g09` |
| 事件编号 | `INC-G09-001`（F4 存储故障） |

## 二、目录结构

```
frontend/             Vue 3 + Vite 前端；Dockerfile（Node → Nginx）、.dockerignore
backend/              Spring Boot 后端；Dockerfile（Maven → JRE）、.dockerignore
database/             schema.sql、seed.sql（Compose 与集群均以初始化脚本挂载）
compose.yaml          frontend / backend / mysql 三服务、自定义网络、具名卷、healthcheck 与 depends_on
.env.example          需要注入的变量示例（真实值不入库）
k8s/                  namespace、configmap、存储、mysql、backend、frontend、ingress、hpa
  examples/secret.example.yaml   仅示例，真实 Secret 由脚本临时生成
  exercises/                     F4 故障演练清单（pending / fixed / observer / pv）
scripts/              deploy_minikube.sh、verify_api.py、hpa_load.py
evidence/             01-image、02-compose、03-k8s-deploy、04-logs-events、05-release-rollback、06-hpa、07-incident、00-raw
docs/                 requirements、database-design、runbook、operation-record、incident-record、
                      business-flow-record、contribution-table、ai-usage-statement
02-G09-Docker-答辩-v2.pptx       答辩 PPT
04-G09-Docker-答辩演示.mp4       答辩演示视频
课程设计报告-Docker.docx          课程设计报告（按已发模板）
```

## 三、镜像构建

```bash
docker build -t g09-api:v1 ./backend     # Maven 构建阶段 + JRE 运行阶段，非 root 用户运行
docker build -t g09-web:v1 ./frontend    # Node 构建阶段 + Nginx 运行阶段
docker image ls --filter reference='g09-*'
```

两个镜像均使用版本标签、不写 `latest`；口令与 Token 只通过环境变量注入，Dockerfile 内不含任何敏感值。

## 四、Compose 启动

```bash
cp .env.example .env    # 填入 MYSQL_PASSWORD、MYSQL_ROOT_PASSWORD、JWT_KEY、DEMO_PASSWORD
docker compose config --quiet
docker compose up -d --wait
docker compose ps
curl http://127.0.0.1:18090/api/ready
```

三个服务同处 `training` 自定义网络，MySQL 使用具名卷 `mysql-data`；后端依赖 MySQL healthy，前端依赖后端 healthy；
仅前端对外暴露端口。删除并重建 MySQL 容器后，任务数据仍在（见 `evidence/02-compose`）。

## 五、Kubernetes 部署

```bash
minikube start --cpus=4 --memory=4096
kubectl apply -f k8s/00-namespace.yaml -f k8s/01-configmap.yaml
kubectl -n enterprise-g09 create secret generic g09-mysql-secret \
  --from-literal=MYSQL_ROOT_PASSWORD=<自行设置> --from-literal=MYSQL_PASSWORD=<自行设置>
kubectl -n enterprise-g09 create secret generic g09-backend-secret \
  --from-literal=DB_PASSWORD=<与 MySQL 一致> --from-literal=JWT_KEY=<32 字节以上随机串> --from-literal=DEMO_PASSWORD=<演示口令>
kubectl -n enterprise-g09 create configmap g09-mysql-init --from-file=database/schema.sql --from-file=database/seed.sql
kubectl apply -f k8s/
kubectl get pods,svc,pvc,ingress,hpa
```

MySQL 采用 Deployment + 1 副本 + RWO PVC + `strategy: Recreate`（教学简化方案）；Backend 2 副本并配置
startup/readiness/liveness 三类探针与 requests/limits；HPA 目标 CPU 60%，副本 2–4。

## 六、证据索引

| 目录 | 内容 |
| --- | --- |
| `evidence/01-image` | 多阶段镜像结构与 `docker image ls` 结果 |
| `evidence/02-compose` | 三服务 healthy、业务接口验证、重建 MySQL 前后同一任务标识一致 |
| `evidence/03-k8s-deploy` | 清单应用、Endpointslice READY、Ingress 返回 UP、PVC Bound |
| `evidence/04-logs-events` | 后端日志与就绪检查；未归档项与复现命令见其中《采集说明》 |
| `evidence/05-release-rollback` | v1→v2 滚动更新、异常发布超时、`rollout undo`、手动扩缩容 |
| `evidence/06-hpa` | 压测 32181 次 200、HPA 由 2 扩到 4、ScalingLimited 事件 |
| `evidence/07-incident` | F4 存储故障复现、修复与挂载读写验证 |
| `evidence/00-raw` | 虚拟机原始终端记录（脱敏） |

每份证据开头都写明来源、采集时间、观察结论与脱敏说明；未采集到的输出在 04 中如实列出原因，不补造。

## 七、故障演练

按方案 4.6，第 09 组（G09，9 mod 5 = 4）对应 **F4 存储故障**：PVC 申请容量与 PV 不匹配导致 Pending。
七段式记录（现象 → 状态检查 → 日志/Events 证据 → 根因 → 最小修复 → 恢复验证 → 预防措施）见
`docs/incident-record.md`，编号 `INC-G09-001`。

## 八、提交与分工

以 Git tag `v1.0-final` 冻结提交。三人分工与提交数见 `docs/contribution-table.md`，AI 使用说明见
`docs/ai-usage-statement.md`；文档与证据中的 Namespace、Host、服务名保持一致，仓库内无真实口令与 Token。
