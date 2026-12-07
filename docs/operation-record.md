# G09 Docker 操作记录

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
