# Compose 三服务启动、业务验证与数据卷重建

| 项目 | 内容 |
| --- | --- |
| 采集来源 | 第 09 组 Ubuntu 虚拟机终端（minikube 单节点集群，Docker Engine + Compose v2） |
| 采集时间 | 2026-12-07 20:58 起（虚拟机内终端） |
| 观察结论 | 三服务 healthy；重建 MySQL 容器后任务 13 的测试标识仍为 b3396eaa，具名卷生效 |
| 脱敏说明 | 输出中不含真实密码与 Token；数据库口令以 `$MYSQL_PASSWORD` 环境变量引用 |

```console
## Compose 启动三层服务
$ docker compose up -d --wait && docker compose ps --format 'table {{.Service}}\t{{.Status}}'
 Container t53-g09-frontend-1 Running
 Container t53-g09-backend-1 Running
 Container t53-g09-mysql-1 Running
 Container t53-g09-mysql-1 Waiting
 Container t53-g09-mysql-1 Healthy
 Container t53-g09-backend-1 Waiting
 Container t53-g09-backend-1 Healthy
 Container t53-g09-mysql-1 Waiting
 Container t53-g09-frontend-1 Waiting
 Container t53-g09-backend-1 Waiting
 Container t53-g09-mysql-1 Healthy
 Container t53-g09-frontend-1 Healthy
 Container t53-g09-backend-1 Healthy
SERVICE    STATUS
backend    Up 5 minutes (healthy)
frontend   Up 5 minutes (healthy)
mysql      Up 5 minutes (healthy)

## 验证业务接口
$ python3 scripts/verify_api.py http://127.0.0.1:18090
验证时间 2026-12-07T20:58:18+08:00
入口 http://127.0.0.1:18090
健康与就绪 {'status': 'UP', 'version': 'v1'}
通过 登录、学生注册、管理员加入班级和未登录拦截
通过 并发领取 201/409、水平及角色越权 403、非法流转 409、条件分页和关联查询
通过 退回重交后评分归档，领取单 11 保留 2 版成果、2 次评审、8 条流转日志
通过 逾期提交和筛选，领取单 13
通过 统计提交率 100%，重交未重复计数，平均分 93
测试标识 b3396eaa，任务 13，全部断言通过

## 记录重建前的数据
$ docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT id,RIGHT(title,8) AS test_id FROM training_tasks WHERE id=13"'
id	test_id
13	b3396eaa

## 保留卷并重建 MySQL
$ docker compose up -d --no-deps --force-recreate --wait mysql && docker volume ls --filter name=t53-g09_mysql-data
 Container t53-g09-mysql-1 Recreate
 Container t53-g09-mysql-1 Recreated
 Container t53-g09-mysql-1 Starting
 Container t53-g09-mysql-1 Started
 Container t53-g09-mysql-1 Waiting
 Container t53-g09-mysql-1 Healthy
DRIVER    VOLUME NAME
local     t53-g09_mysql-data

## 核对重建后的任务编号
$ docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT id,RIGHT(title,8) AS test_id FROM training_tasks WHERE id=13"'
id	test_id
13	b3396eaa

```
