# v1→v2 发布、异常发布、回滚与手动扩缩容

| 项目 | 内容 |
| --- | --- |
| 采集来源 | 第 09 组 Ubuntu 虚拟机终端（minikube 单节点集群，Docker Engine + Compose v2） |
| 采集时间 | 2026-12-07 21:1x（虚拟机内终端） |
| 观察结论 | 正常发布成功；不存在的镜像导致超时；undo 后回到 v2 且 /api/ready 为 UP；手动 2→3→2 |
| 脱敏说明 | 输出中不含真实密码与 Token；数据库口令以 `$MYSQL_PASSWORD` 环境变量引用 |

```console
## 滚动更新 v1 到 v2
$ kubectl set image deploy/g09-backend backend=g09-api:v2 && kubectl rollout status deploy/g09-backend --timeout=150s
deployment.apps/g09-backend image updated
Waiting for deployment "g09-backend" rollout to finish: 1 out of 2 new replicas have been updated...
Waiting for deployment "g09-backend" rollout to finish: 1 out of 2 new replicas have been updated...
Waiting for deployment "g09-backend" rollout to finish: 1 out of 2 new replicas have been updated...
Waiting for deployment "g09-backend" rollout to finish: 1 old replicas are pending termination...
Waiting for deployment "g09-backend" rollout to finish: 1 old replicas are pending termination...
Waiting for deployment "g09-backend" rollout to finish: 1 old replicas are pending termination...
deployment "g09-backend" successfully rolled out

## 核验发布版本
$ kubectl exec deploy/g09-backend -- wget -qO- http://127.0.0.1:8080/api/ready
{"code":"OK","message":"成功","data":{"status":"UP","version":"v2"}}

## 观察异常发布
$ kubectl set image deploy/g09-backend backend=g09-api:missing-demo && kubectl rollout status deploy/g09-backend --timeout=18s; kubectl get pods -l app=g09-backend
deployment.apps/g09-backend image updated
Waiting for deployment "g09-backend" rollout to finish: 1 out of 2 new replicas have been updated...
error: timed out waiting for the condition
NAME                           READY   STATUS              RESTARTS   AGE
g09-backend-7856d9fd4f-78ws6   1/1     Running             0          47s
g09-backend-7856d9fd4f-rs5px   1/1     Running             0          33s
g09-backend-978db8dfc-ssrn9    0/1     ContainerCreating   0          18s

## 回滚并复核版本
$ kubectl rollout undo deploy/g09-backend && kubectl rollout status deploy/g09-backend --timeout=100s && kubectl exec deploy/g09-backend -- wget -qO- http://127.0.0.1:8080/api/ready
Warning: resource deployments/g09-backend was previously managed with 'kubectl apply'. Rolling back will not update the kubectl.kubernetes.io/last-applied-configuration annotation, which may cause unexpected behavior on future 'kubectl apply' operations. Consider using 'kubectl apply' with your previous configuration file instead.
deployment.apps/g09-backend rolled back
deployment "g09-backend" successfully rolled out
{"code":"OK","message":"成功","data":{"status":"UP","version":"v2"}}

## 手动扩容再恢复
$ kubectl scale deploy/g09-backend --replicas=3 && kubectl rollout status deploy/g09-backend --timeout=120s && kubectl get deploy g09-backend && kubectl scale deploy/g09-backend --replicas=2
deployment.apps/g09-backend scaled
Waiting for deployment "g09-backend" rollout to finish: 2 of 3 updated replicas are available...
deployment "g09-backend" successfully rolled out
NAME          READY   UP-TO-DATE   AVAILABLE   AGE
g09-backend   3/3     3            3           3m59s
deployment.apps/g09-backend scaled

```
