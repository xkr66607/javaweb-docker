# G09 Java Web 业务验收记录

2026 年 12 月 3 日，在本机独立 MySQL 8.0.45 实例导入项目的表结构和演示数据，再用 Java 21、Spring Boot 与 Vue 运行本轮验收。下表记录本机实测结果。虚拟机部署验收另见 [操作记录](operation-record.md)。

| 验收点 | 本机结果 |
| --- | --- |
| 登录与班级 | 教师和学生登录成功。新注册学生经管理员加入班级后可领取任务。未登录读取返回 401。 |
| 发布与查询 | 教师创建草稿并发布。发布前学生端返回 404。条件分页、关联查询返回预期记录。 |
| 并发领取 | 同一学生同时发起两次领取请求，得到一次 201 和一次 409。 |
| 数据权限 | 其他学生读取、提交他人领取单，非归属班级教师评审，及学生调用评分接口均返回 403。 |
| 状态流转 | 领取、提交、评审、退回、重交、复审、评分到归档，保留 2 版成果、2 次评审和 8 条日志。 |
| 异常与参数 | 直接归档返回 409，超范围评分返回 400。已截止任务仍可提交，逾期标记和筛选均有效。 |
| 统计 | 单条验收领取单提交两版，提交率为 100%，只计一次。最终评分及平均分为 93。 |
| 浏览器 | 教师和学生分角色完成领取、提交、退回、重交、评审、评分、归档和统计查看。 |
| 接口文档与测试集合 | Knife4j 实际加载 OpenAPI 3.1，导出含 28 个业务操作。Postman 集合经 Newman 执行 25 个请求、40 条断言，失败数为 0。 |

- [API 实测记录](api-test/local-api-verification.txt)保留验收任务与领取单标识。
- [测试集合](api-test/T53-G09.postman_collection.json)与 [Newman 实测记录](api-test/local-postman-verification.txt)可用于复现。
- [浏览器归档截图](../evidence/browser/local-end-to-end/04-archived.png)、[统计截图](../evidence/browser/local-end-to-end/05-statistics.png)和 [浏览器实测记录](../evidence/browser/local-web-verification.txt)记录实操结果。
- [OpenAPI 导出](api-doc/openapi.json)与 [Knife4j 实测截图](../evidence/browser/06-knife4j-local.png)用于接口说明。
