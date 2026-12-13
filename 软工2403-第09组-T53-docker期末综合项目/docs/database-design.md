# 数据库设计

数据库使用 MySQL 8 与 InnoDB。主要业务时间以 UTC 写入 DATETIME(6)，前端按本地时区显示。八张表的结构与约束以 [schema.sql](../database/schema.sql) 为准。演示数据见 [seed.sql](../database/seed.sql)。

```mermaid
erDiagram
    USERS ||--o{ TRAINING_CLASSES : 负责
    USERS ||--o{ CLASS_MEMBERS : 入班
    TRAINING_CLASSES ||--o{ CLASS_MEMBERS : 包含
    TRAINING_CLASSES ||--o{ TRAINING_TASKS : 发布范围
    USERS ||--o{ TRAINING_TASKS : 创建
    TRAINING_TASKS ||--o{ TASK_CLAIMS : 领取
    USERS ||--o{ TASK_CLAIMS : 学生
    TASK_CLAIMS ||--o{ SUBMISSIONS : 成果版本
    SUBMISSIONS ||--o| TASK_REVIEWS : 评审
    USERS ||--o{ TASK_REVIEWS : 评审教师
    TASK_CLAIMS ||--o{ STATUS_LOGS : 流转
    USERS ||--o{ STATUS_LOGS : 操作人
```

## 表与关键字段

- `users` 保存唯一账号、显示名称、角色、启用状态和 BCrypt 散列。
- `training_classes` 保存班级名称和负责教师外键。
- `class_members` 管理班级和学生的关系，由 `(class_id, student_id)` 防止重复加入。
- `training_tasks` 保存任务说明、归属班级、发布时间、截止时间、发布状态和更新版本。复合索引用于班级内状态过滤。
- `task_claims` 管理学生任务状态、当前提交版本、最终成绩和并发版本号。`(task_id, student_id)` 防止并发重复领取，`(status, updated_at, id)` 和 `(student_id, updated_at, id)` 支持队列分页。
- `submissions` 以 `(claim_id, attempt)` 唯一保存每次成果的说明、链接、时间和逾期标记。
- `task_reviews` 每版成果最多一个决定，退回只记录反馈，评分同时检查有效分值。
- `status_logs` 保存原状态、新状态、处理人、时间与备注，`(claim_id, id)` 支持按领取单顺序读取。

## 并发与事务

领取靠数据库唯一索引防重。成果提交和评审先对领取单用旧状态与版本执行条件更新，再写自己的成果或评审记录及流转日志。多表写入在同一个 Spring 事务内。更新失败为冲突，后续写入抛出异常时一并回滚。评审队列通过 Mapper XML 一次连接任务、班级、学生和当前成果版本，查询返回 VO。
