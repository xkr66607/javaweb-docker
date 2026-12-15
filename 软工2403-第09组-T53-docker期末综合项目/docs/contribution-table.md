# G09 组员贡献记录

本表用于两门课「分工与个人贡献」评分项。表内数字取自冻结标签 `v1.0-final` 对应的仓库，可用第四节的命令复核。

## 一、仓库实测（tag v1.0-final）

| 检查项 | 结果 | 说明 |
| --- | --- | --- |
| 作者数量 | 3 人 | `git shortlog -sn --all` 输出 3 个作者 |
| 提交次数 | 11 次 | 谢开然 4 次、杨文才 4 次、邓谢方 3 次（含本表所在提交） |
| 冻结标签 | `v1.0-final` | 答辩不临时替换 |

## 二、模块分工

| 组员 | 后端 | 前端 | 部署与文档 | 答辩主答方向 |
| --- | --- | --- | --- | --- |
| 谢开然 | `TaskService`、`DirectoryService`、`Controllers` 中任务与班级接口 | `ManageView.vue`、`ClassesView.vue`、`CatalogView.vue` | `compose.yaml` 联调、`frontend/nginx/default.conf.template`、`docs/requirements.md`、`docs/database-design.md`、`docs/runbook.md` | 角色权限、班级与任务归属校验、Compose 三服务依赖 |
| 杨文才 | `WorkflowService`、`Mappers`、`resources/mapper/ClaimQueries.xml` | `ClaimView.vue`、`ClaimsView.vue` | 后端镜像、`database/schema.sql`、`database/seed.sql`、`k8s/02-storage.yaml`、`03-mysql.yaml`、`04-backend.yaml`、发布回滚与 HPA | 六状态流转、事务与乐观锁、多表关联与统计 SQL |
| 邓谢方 | `Security`（JWT/BCrypt/拦截器）、`Api`/`ApiErrors`、统计接口 | `AuthView.vue`、`StatsView.vue`、`api.js`、`session.js` | `k8s/01-configmap.yaml`、`05-frontend.yaml`、`06-ingress.yaml`、`07-hpa.yaml`、`scripts/`、evidence | JWT 与越权防护、全局异常、发布回滚与 HPA 排查 |

三人均参与后端核心代码，也都参与部署与排障，不存在「只写文档」「只做 PPT」的分工。

## 三、提交记录

| 组员 | 姓名 | 学号 | 提交数 | 代表提交 | 负责内容摘要 | 签字 |
| --- | --- | --- | --- | --- | --- | --- |
| 组员一 | 谢开然 | 2400770063 | 4 | `chore: 重组为两门课程的独立交付目录`、`feat: 前端任务目录、领取与班级管理页面`、`docs: 需求、数据库、运行手册与贡献表` | 任务与班级管理、前端页面、Compose 联调、需求与数据库设计文档 | |
| 组员二 | 杨文才 | 2400770039 | 4 | `feat: 领取单六状态流转、事务与乐观锁`、`docs: 课程设计报告、答辩 PPT 与演示视频`、`chore: 补齐交付目录中的说明文件与资源` | 状态机、事务与并发、建库脚本、后端镜像与 K8s 工作负载、发布回滚与 HPA | |
| 组员三 | 邓谢方 | 2400770075 | 3 | `feat: JWT 鉴权、全局异常与接口测试集合`、`docs: 采集镜像、Compose、集群与故障演练证据` | 鉴权与异常、统计接口、K8s 配置与访问清单、压测与证据整理 | |

说明：答辩前若再补提交，请重跑第四节命令并同步更新本表，保证表内数字与仓库一致。

## 四、取证命令

```bash
git shortlog -sn --all
git log --author="2400770063" --oneline | wc -l
git log --author="2400770039" --oneline | wc -l
git log --author="2400770075" --oneline | wc -l
git tag -l
```

实测输出（tag `v1.0-final`）：

```console
$ git shortlog -sn --all
     4  杨文才
     4  谢开然
     3  邓谢方
$ git tag -l
v1.0-final
```

## 五、答辩要求

每位组员从自己负责的页面或接口出发，讲到对应的类、SQL 与表结构，再讲到 Compose 或 K8s 清单与验证证据。两门课都会追问「本组的文件在哪里、为什么这样设计」，只讲概念不得分。
