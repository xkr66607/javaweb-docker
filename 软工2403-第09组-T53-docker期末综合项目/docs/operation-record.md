# G09 Docker 操作记录

## 2026 年 12 月 8 日原生桌面录屏

在 Ubuntu 虚拟机内录制终端，镜像与 Compose 从 00:59 开始，集群部署从 02:16 开始，F4 从 04:15 开始。后端冷启动时采用每 5 秒一次、最多 36 次的启动探针，待应用启动后再执行存活检查。

- **Compose**　前端、后端和 MySQL 均为 healthy。重建 MySQL 前后，两次查询都读到了任务 13 的测试标识 `b3396eaa`。
- **发布和回滚**　Ingress 起初返回 v1。更新到 v2 后故意指定不存在的镜像，新副本未能就绪。撤销该次发布后，入口返回 v2 和 UP。
- **伸缩**　手动扩到 3 个就绪副本，再调回 2 个。自动伸缩演练向就绪接口发出请求，得到 4800 次 HTTP 200。HPA 的 CPU 目标为 60%，两条新事件依次把目标调整到 3 和 4。扩容过程中可见 2/4 就绪，随后复查为 4/4。
- **F4**　演练使用独立的 64 MiB 卷。申请 128 MiB 时出现 `VolumeMismatch`。改为 64 MiB 后状态变为 Bound，观察容器从挂载目录读回了刚写入的 `G09-storage-ok`。[录制当日的终端复查](../evidence/vm/native-20261208.txt)

## 2026 年 12 月 7 日录制结果

Compose 三个服务均为 healthy。重建 MySQL 容器后，任务 13 的测试标识仍为 b3396eaa。集群中的前端、后端和数据库服务均有就绪端点，Ingress 返回 UP。后端从 v1 升级到 v2，指定不存在的镜像后回滚到可用的 v2。手动扩到三个副本，再恢复两个。100 秒业务访问得到 32181 次 HTTP 200，HPA 从两个扩到四个，最终四个副本均可用。F4 修复后完成实际挂载读写。[实操终端记录](../evidence/vm/recording.txt)

## 12 月 3 日部署记录

| 项目 | 观察结果 |
| --- | --- |
| 构建 | 首轮已验证 Compose 配置，完成 `g09-api:v1` 与 `g09-web:v1` 多阶段镜像构建。后端首次启动发现配置依赖环，拆分配置后重建成功。 |
| Compose | 暂停时 Frontend、Backend 和 MySQL 均为 healthy。恢复时通过虚拟机的 18090 端口访问 `/api/ready`，返回 HTTP 200、UP、v1。 |
| 接口文档更新 | 恢复后发现虚拟机旧镜像的 OpenAPI 生成失败。本地拆分 Knife4j 静态界面与 Springdoc 接口生成，已重打包并实测通过。待同步到虚拟机并重建后端镜像。 |
| Minikube | 暂停时 G09 独立配置 `t53-g09` 的 Host、Kubelet、APIServer 为 Running，Kubeconfig 为 Configured。应用部署与 addon 状态待复查。 |
| 存储复测 | Compose MySQL 重建与卷复查待实测。F4 资源已准备，见[演练记录](incident-record.md)。 |
| 发布与扩容 | K8s 应用实际部署、正常与异常发布、回滚、手动扩容和 HPA 结果待实测。 |

虚拟机登录页已[抓取截图](../evidence/browser/01-login.png)。虚拟机部署步骤见[运行手册](runbook.md)。本机独立 MySQL 的业务测试见 [Java Web 验收记录](business-flow-record.md)。

## 证据索引

| 评分项 | 已有证据 | 位置 |
| --- | --- | --- |
| A1 镜像 | 两个 Dockerfile 的多阶段结构与 `docker image ls` 结果 | [终端录制](../evidence/vm/recording.txt) 镜像分阶段构建段 |
| A2 Compose | 三服务 healthy、重建 MySQL 前后同一任务标识一致 | 同文件 Compose 启动与重建段 |
| A3 工作负载 | `get deploy,svc,pvc`、清单应用结果 | 同文件应用部署清单、检查集群部署与持久卷段 |
| A4 服务与路由 | endpointslice 全部 READY、Ingress 返回 UP | 同文件核对服务与就绪端点、通过 Ingress 访问应用段 |
| A5 配置与密钥 | 仓库仅保留 Secret 示例，真实值由脚本生成 | [secret.example.yaml](../k8s/examples/secret.example.yaml)、[deploy_minikube.sh](../scripts/deploy_minikube.sh) |
| A6 持久化 | PVC Bound 与实际读写 `G09-storage-ok` | `recording.txt` 确认卷绑定并实际读写段、`native-20261208.txt` |
| A7 发布回滚 | v1→v2、异常镜像超时、`rollout undo`、手动扩缩容 | `recording.txt` 滚动更新至手动扩容段 |
| A8 HPA | `describe hpa` 的 `FailedGetResourceMetric` 与两次 `SuccessfulRescale`、压测 32181 次 200 | `recording.txt` 启用 CPU 自动扩容至核对扩容事件段 |
| A9 故障工单 | F4 复现、修复与读写验证 | [故障工单](incident-record.md)、`recording.txt` F4 段 |

### 待补证据

- `kubectl get events --sort-by=.lastTimestamp`、`describe pod`、前端与 MySQL 的 `logs --timestamps`、`rollout history`。
- `docker compose config`、`docker compose logs --timestamps`、`kubectl apply --dry-run=client -f k8s/` 的输出留存。
- 采集命令已整理在[运行手册的证据采集清单](runbook.md#证据采集清单)，补采后按同样的三行头（来源、采集时间、结论）追加到本记录。
