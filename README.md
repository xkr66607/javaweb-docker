# G09 · T53 校园实训任务管理平台（JavaWeb + Docker）

贵州大学 软件工程 2403 班 第 09 组，项目编号 T53。

| 目录 | 课程 | 内容 |
| --- | --- | --- |
| `软工2403-第09组-T53-javaweb期末综合项目` | Java Web 后端开发技术 | 后端源码、数据库脚本、接口文档与测试集合、业务流程实录、课程设计报告、PPT 与演示视频 |
| `软工2403-第09组-T53-docker期末综合项目` | Docker 云容器与管理技术 | 多阶段镜像、Compose 编排、Kubernetes 清单、HPA、发布回滚与故障演练证据、课程设计报告、PPT 与演示视频 |

## 组员与分工

| 组员 | 学号 | 负责内容 |
| --- | --- | --- |
| 谢开然 | 2400770063 | 任务与班级管理（TaskService、DirectoryService、Controllers 中任务与班级接口）、前端页面与 Compose 联调 |
| 杨文才 | 2400770039 | 状态流转与并发控制（WorkflowService、Mappers、ClaimQueries.xml）、后端镜像、K8s 存储与后端工作负载、发布回滚与 HPA |
| 邓谢方 | 2400770075 | 认证鉴权与异常（Security、Api、ApiErrors）、统计接口、K8s 配置与访问清单、压测脚本、证据与文档整理 |

## 提交说明

- 两个目录均可独立运行：JavaWeb 目录按 README 导入数据库后 `mvn package` 启动；Docker 目录按 README 构建镜像并 `docker compose up -d`。
- 全部数据为模拟数据，仓库内不含真实个人信息、真实口令或密钥；Secret 只提交示例文件。
- 以 tag `v1.0-final` 冻结，答辩时不临时替换。
