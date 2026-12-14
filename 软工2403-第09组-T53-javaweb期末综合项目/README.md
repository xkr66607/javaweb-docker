# 校园实训任务管理平台（T53）· JavaWeb 期末综合项目

软工 2403 · 第 09 组 · 项目编号 T53 · 课程：《Java Web 后端开发技术》
本目录只放 JavaWeb 课程要求的后端交付物；容器化与集群部署部分见同级的 Docker 项目目录。

## 一、项目简介

平台面向「教师发布实训任务 — 学生领取 — 提交成果 — 教师评审 — 评分归档」的完整流程，后端采用
Java 21 + Spring Boot 3.5 + MyBatis-Plus + MySQL 8，提供 30 个 REST 接口、3 种角色、6 个领取状态的流转与统计。

| 角色 | 主要能力 |
| --- | --- |
| ADMIN 管理员 | 用户分页与启停、班级创建与编辑、班级成员维护 |
| TEACHER 教师 | 任务草稿与发布、评审队列、退回 / 评分 / 归档、提交率与平均分统计 |
| STUDENT 学生 | 浏览已发布任务、领取任务、提交与重交成果、查看本人领取单与状态历史 |

## 二、目录结构

```
backend/            后端源码
  pom.xml           Maven 依赖与构建配置
  Dockerfile        多阶段构建（Maven → JRE），供 Docker 课程使用
  src/main/java/campus/training/
    Controllers.java    Controller 层，30 个接口与角色注解
    TaskService.java    任务草稿、发布与归属校验
    DirectoryService.java  用户与班级管理
    WorkflowService.java   6 状态流转、事务与并发控制
    Security.java       JWT 签发与拦截、BCrypt、角色与归属双防线
    Api.java / ApiErrors.java  统一响应 Result 与全局异常
    Model.java / Contracts.java  Entity / DTO / VO
  src/main/resources/
    application.yml    配置全部走环境变量
    mapper/ClaimQueries.xml  多表关联、动态分页与两条聚合 SQL
database/
  schema.sql         8 张表、12 个外键、必要索引与检查约束
  seed.sql           每张主要表 10–42 条模拟数据
docs/
  requirements.md        角色、功能与状态流转图
  database-design.md     ER 图、表结构与索引说明
  api-doc/openapi.json   OpenAPI 3.1 导出，可直接导入 Apifox / Postman
  api-test/              Postman 集合（31 请求、50 断言）与实测输出
  business-flow-record.md  主流程、异常流程与统计的实测数据与结论
  contribution-table.md    三人分工与提交数
  ai-usage-statement.md    AI 工具使用说明
docs/evidence/browser/  页面与 Knife4j 实测截图
01-G09-JavaWeb-答辩-v2.pptx      答辩 PPT
03-G09-JavaWeb-答辩演示.mp4      答辩演示视频
课程设计报告-JavaWeb.docx         课程设计报告（按已发模板）
```

## 三、环境变量

| 变量 | 必填 | 说明 |
| --- | --- | --- |
| `DB_URL` | 否 | 默认 `jdbc:mysql://localhost:3306/ctts_g09?...` |
| `DB_USER` | 否 | 默认 `training` |
| `DB_PASSWORD` | 是 | 数据库口令，仓库不保存真实值 |
| `JWT_KEY` | 是 | 签发 Token 的密钥，至少 32 字节 |
| `DEMO_PASSWORD` | 否 | 演示账号初始密码，启动时以 BCrypt 写入空口令账号 |
| `SERVER_PORT` | 否 | 默认 8080 |
| `APP_VERSION` | 否 | 健康接口返回的版本号，默认 v1 |

配置不写死在代码里：`application.yml` 全部使用 `${VAR:default}` 形式注入，口令与密钥只存在于运行环境。

## 四、本地启动

```bash
# 1. 初始化数据库（空库一次执行成功）
mysql -u root -p -e "CREATE DATABASE ctts_g09 DEFAULT CHARSET utf8mb4;"
mysql -u root -p ctts_g09 < database/schema.sql
mysql -u root -p ctts_g09 < database/seed.sql
mysql -u root -p -e "CREATE USER 'training'@'%' IDENTIFIED BY '<自行设置>'; GRANT ALL ON ctts_g09.* TO 'training'@'%';"

# 2. 构建与运行
cd backend
mvn package
DB_PASSWORD=<自行设置> JWT_KEY=<32 字节以上随机串> DEMO_PASSWORD=<演示口令> java -jar target/training-api-1.0.0.jar

# 3. 自检
curl http://127.0.0.1:8080/api/health      # {"status":"UP"}
open http://127.0.0.1:8080/doc.html        # Knife4j 接口文档
```

## 五、接口与测试

- 接口清单：`docs/api-doc/openapi.json`，共 30 个接口，覆盖登录注册、基础数据、业务单据、状态流转、统计与健康检查。
- Postman 集合：`docs/api-test/T53-G09.postman_collection.json`，31 条请求 / 50 条断言，覆盖主流程、非法流转、水平越权、角色越权与管理类查询。
- 执行方式：`newman run docs/api-test/T53-G09.postman_collection.json --env-var baseUrl=http://127.0.0.1:18090 --env-var demoPassword=<演示口令>`。
- 端到端脚本：`newman` 之外还提供 Python 断言脚本（见 Docker 目录 `scripts/verify_api.py`），覆盖并发领取 201/409、越权 403、非法流转 409 与统计口径。

## 六、提交与分工

以 Git tag `v1.0-final` 冻结提交，答辩不临时替换。三人分工、负责的类与提交数见 `docs/contribution-table.md`；
AI 工具使用情况见 `docs/ai-usage-statement.md`。仓库内不含真实个人信息、真实口令或密钥，全部为模拟数据。
