# HPA 扩缩容观察与压测

| 项目 | 内容 |
| --- | --- |
| 采集来源 | 第 09 组 Ubuntu 虚拟机终端（minikube 单节点集群，Docker Engine + Compose v2） |
| 采集时间 | 2026-12-07 21:2x（虚拟机内终端） |
| 观察结论 | CPU 60% 目标；100 秒压测 32181 次 200；副本由 2 扩到 4，ScalingLimited 提示已达上限 |
| 脱敏说明 | 输出中不含真实密码与 Token；数据库口令以 `$MYSQL_PASSWORD` 环境变量引用 |

```console
## 观察扩容中的副本
$ kubectl get hpa; kubectl get deploy g09-backend; kubectl get pod -l app=g09-backend
NAME          REFERENCE                TARGETS         MINPODS   MAXPODS   REPLICAS   AGE
g09-backend   Deployment/g09-backend   cpu: 743%/60%   2         4         4          113s
NAME          READY   UP-TO-DATE   AVAILABLE   AGE
g09-backend   4/4     4            4           6m35s
NAME                           READY   STATUS    RESTARTS   AGE
g09-backend-7856d9fd4f-78ws6   1/1     Running   0          3m39s
g09-backend-7856d9fd4f-hsgv8   1/1     Running   0          39s
g09-backend-7856d9fd4f-j47sp   1/1     Running   0          39s
g09-backend-7856d9fd4f-rs5px   1/1     Running   0          3m25s

## 启用 CPU 自动扩容
$ kubectl apply -f k8s/07-hpa.yaml && kubectl top pod -l app=g09-backend && kubectl get hpa
horizontalpodautoscaler.autoscaling/g09-backend unchanged
NAME                           CPU(cores)   MEMORY(bytes)
g09-backend-7856d9fd4f-78ws6   4m           165Mi
g09-backend-7856d9fd4f-rs5px   4m           163Mi
NAME          REFERENCE                TARGETS       MINPODS   MAXPODS   REPLICAS   AGE
g09-backend   Deployment/g09-backend   cpu: 5%/60%   2         4         2          58s

## 向本组 Ingress 发送业务流量
$ python3 scripts/hpa_load.py http://192.168.58.2 --seconds 100 --workers 8
HTTP outcomes {200: 32181}

## 核对 HPA 的实际扩容事件
$ kubectl get hpa; kubectl describe hpa g09-backend | tail -8; kubectl get deploy g09-backend
NAME          REFERENCE                TARGETS         MINPODS   MAXPODS   REPLICAS   AGE
g09-backend   Deployment/g09-backend   cpu: 582%/60%   2         4         4          2m40s
  ScalingLimited  True    TooManyReplicas   the desired replica count is more than the maximum replica count
  ScaledToZero    False   NotScaledToZero   the HPA controller did not scale the workload to zero
Events:
  Type     Reason                        Age                    From                       Message
  ----     ------                        ----                   ----                       -------
  Warning  FailedGetResourceMetric       2m10s (x3 over 2m40s)  horizontal-pod-autoscaler  failed to get cpu utilization: unable to get metrics for resource cpu: unable to fetch metrics from resource metrics API: the server is currently unable to handle the request (get pods.metrics.k8s.io)
  Warning  FailedComputeMetricsReplicas  2m10s (x3 over 2m40s)  horizontal-pod-autoscaler  invalid metrics (1 invalid out of 1), first error is: failed to get cpu resource metric value: failed to get cpu utilization: unable to get metrics for resource cpu: unable to fetch metrics from resource metrics API: the server is currently unable to handle the request (get pods.metrics.k8s.io)
  Normal   SuccessfulRescale             85s                    horizontal-pod-autoscaler  New size: 4; reason: cpu resource utilization (percentage of request) above target
NAME          READY   UP-TO-DATE   AVAILABLE   AGE
g09-backend   4/4     4            4           7m22s

```
