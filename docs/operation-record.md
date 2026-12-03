# G09 Docker 操作记录

## 虚拟机运行状态

| 项目 | 观察结果 |
| --- | --- |
| 构建 | 首轮已验证 Compose 配置，完成 `g09-api:v1` 与 `g09-web:v1` 多阶段镜像构建。后端首次启动发现配置依赖环，拆分配置后重建成功。 |
| Compose | 暂停时 Frontend、Backend 和 MySQL 均为 healthy。恢复时通过虚拟机的 18090 端口访问 `/api/ready`，返回 HTTP 200、UP、v1。 |
| 接口文档更新 | 恢复后发现虚拟机旧镜像的 OpenAPI 生成失败。本地拆分 Knife4j 静态界面与 Springdoc 接口生成，已重打包并实测通过。待同步到虚拟机并重建后端镜像。 |
| Minikube | 暂停时 G09 独立配置 `t53-g09` 的 Host、Kubelet、APIServer 为 Running，Kubeconfig 为 Configured。应用部署与 addon 状态待复查。 |
| 存储复测 | Compose MySQL 重建与卷复查待实测。F4 资源已准备，见[演练记录](incident-record.md)。 |
| 发布与扩容 | K8s 应用实际部署、正常与异常发布、回滚、手动扩容和 HPA 结果待实测。 |

虚拟机登录页已[抓取截图](../evidence/browser/01-login.png)。虚拟机部署步骤见[运行手册](runbook.md)。本机独立 MySQL 的业务测试见 [Java Web 验收记录](business-flow-record.md)。
