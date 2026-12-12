# 后端日志与就绪端点

| 项目 | 内容 |
| --- | --- |
| 采集来源 | 第 09 组 Ubuntu 虚拟机终端（minikube 单节点集群，Docker Engine + Compose v2） |
| 采集时间 | 2026-12-07 21:0x（虚拟机内终端） |
| 观察结论 | 后端启动日志无敏感信息，/api/health 返回 UP |
| 脱敏说明 | 输出中不含真实密码与 Token；数据库口令以 `$MYSQL_PASSWORD` 环境变量引用 |

```console
## 应用日志与就绪检查
$ kubectl logs deploy/g09-backend --tail=4; kubectl exec deploy/g09-backend -- wget -qO- http://127.0.0.1:8080/api/health
Found 3 pods, using pod/g09-backend-7856d9fd4f-78ws6
2026-12-07T12:58:29.706Z  WARN 1 --- [t53-training-api] [           main] o.s.core.events.SpringDocAppInitializer  : SpringDoc /swagger-ui.html endpoint is enabled by default. To disable it in production, set the property 'springdoc.swagger-ui.enabled=false'
2026-12-07T12:58:30.421Z  INFO 1 --- [t53-training-api] [nio-8080-exec-1] o.a.c.c.C.[Tomcat].[localhost].[/]       : Initializing Spring DispatcherServlet 'dispatcherServlet'
2026-12-07T12:58:30.421Z  INFO 1 --- [t53-training-api] [nio-8080-exec-1] o.s.web.servlet.DispatcherServlet        : Initializing Servlet 'dispatcherServlet'
2026-12-07T12:58:30.422Z  INFO 1 --- [t53-training-api] [nio-8080-exec-1] o.s.web.servlet.DispatcherServlet        : Completed initialization in 1 ms
{"code":"OK","message":"成功","data":{"status":"UP","version":"v2"}}

```
