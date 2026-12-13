# G09 组员贡献记录

本表用于两门课的「分工与个人贡献」评分项，需三位组员确认后签字。提交前用 Git 记录核对提交数，做到表内数字与仓库一致。

## 一、当前仓库实测（提交前必须处理）

| 检查项 | 当前结果 | 要求 |
| --- | --- | --- |
| 作者数量 | `git shortlog -sn --all` 只有 1 个作者 | 三人每人都有提交 |
| 提交次数 | `git log --oneline` 共 4 次 | 每人至少 2 次有意义的提交 |
| 冻结标签 | `git tag` 为空 | 以 tag 冻结，答辩不得临时替换 |

补齐方式：按第三节的模块分工，每位组员用自己的 Git 身份提交自己负责的文件，再合并打出 `v1.0-final` 标签。不伪造作者与提交记录。

## 二、建议模块分工（组员确认后把姓名学号替换进来）

| 组员 | 后端 | 前端 | 部署与文档 | 答辩主答方向 |
| --- | --- | --- | --- | --- |
| 组员一 | `TaskService`、`DirectoryService`、`Controllers` 中 Task/Directory 部分 | `ManageView.vue`、`ClassesView.vue` | `compose.yaml`、`frontend/nginx/default.conf.template` | 角色权限、班级与任务归属校验、Compose 三服务依赖 |
| 组员二 | `WorkflowService`、`Mappers`、`resources/mapper/ClaimQueries.xml` | `ClaimView.vue`、`ClaimsView.vue`、`CatalogView.vue` | `k8s/02-storage.yaml`、`k8s/03-mysql.yaml`、`k8s/04-backend.yaml` | 五状态流转、事务与乐观锁、多表关联与统计 SQL |
| 组员三 | `Security`（JWT/BCrypt/拦截器）、`Api`/`ApiErrors`、统计接口 | `AuthView.vue`、`StatsView.vue`、`api.js`、`session.js` | `k8s/01-configmap.yaml`、`05-frontend.yaml`、`06-ingress.yaml`、`07-hpa.yaml`、`scripts/` | JWT 与越权防护、全局异常、发布回滚与 HPA 排查 |

## 三、提交记录（按实际填写）

| 组员 | 姓名 | 学号 | 提交数 | 代表 commit | 负责内容摘要 | 签字 |
| --- | --- | --- | --- | --- | --- | --- |
| 组员一 | 待填 | 待填 | 待填 | 待填 | 见第二节 | |
| 组员二 | 待填 | 待填 | 待填 | 待填 | 见第二节 | |
| 组员三 | 待填 | 待填 | 待填 | 待填 | 见第二节 | |

## 四、取证命令（提交前粘贴真实输出）

```bash
git shortlog -sn --all
git log --author="<姓名或邮箱>" --oneline | wc -l
git log --author="<姓名或邮箱>" --oneline -5
git tag -l
```

## 五、答辩要求

每位组员需要从自己负责的页面或接口出发，讲到对应的类、SQL、表结构，再讲到 COMPOSE 或 K8s 清单与验证证据。JavaWeb 与 Docker 两门课都会追问「本组文件在哪里、为什么这样设计」，只讲概念不得分。
