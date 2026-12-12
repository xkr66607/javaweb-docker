# 集群部署清单、服务就绪与 Ingress 访问

| 项目 | 内容 |
| --- | --- |
| 采集来源 | 第 09 组 Ubuntu 虚拟机终端（minikube 单节点集群，Docker Engine + Compose v2） |
| 采集时间 | 2026-12-07 21:0x（虚拟机内终端） |
| 观察结论 | 三个 Service 的 Endpointslice 均 READY；PVC Bound；Ingress 返回 UP |
| 脱敏说明 | 输出中不含真实密码与 Token；数据库口令以 `$MYSQL_PASSWORD` 环境变量引用 |

```console
## 应用部署清单
$ kubectl apply -f k8s/00-namespace.yaml -f k8s/01-configmap.yaml -f k8s/02-storage.yaml -f k8s/03-mysql.yaml -f k8s/05-frontend.yaml; kubectl get endpointslices -o custom-columns=SERVICE:.metadata.labels.kubernetes\.io/service-name,PORT:.ports[0].port,READY:.endpoints[0].conditions.ready
namespace/enterprise-g09 unchanged
configmap/g09-config unchanged
persistentvolume/g09-mysql-pv configured
persistentvolumeclaim/g09-mysql-pvc unchanged
deployment.apps/g09-mysql unchanged
service/g09-mysql unchanged
deployment.apps/g09-frontend unchanged
service/g09-frontend unchanged
SERVICE   PORT   READY
<none>    8080   true
<none>    80     true
<none>    3306   true

## 核对服务与就绪端点
$ kubectl get svc; kubectl get endpointslices -o custom-columns=ENDPOINT:.metadata.name,PORT:.ports[0].port,READY:.endpoints[0].conditions.ready
NAME           TYPE        CLUSTER-IP       EXTERNAL-IP   PORT(S)    AGE
g09-backend    ClusterIP   10.100.105.87    <none>        8080/TCP   6m35s
g09-frontend   ClusterIP   10.104.245.219   <none>        80/TCP     6m35s
g09-mysql      ClusterIP   10.99.237.1      <none>        3306/TCP   6m35s
ENDPOINT             PORT   READY
g09-backend-fm256    8080   true
g09-frontend-6g7wm   80     true
g09-mysql-kp9z9      3306   true

## 通过 Ingress 访问应用
$ kubectl apply -f k8s/06-ingress.yaml && kubectl get ingress && curl -fsS -H 'Host: g09.course.local' http://192.168.58.2/api/ready
ingress.networking.k8s.io/g09-ingress unchanged
NAME          CLASS   HOSTS              ADDRESS   PORTS   AGE
g09-ingress   nginx   g09.course.local             80      15s
{"code":"OK","message":"成功","data":{"version":"v2","status":"UP"}}

## 检查集群部署与持久卷
$ kubectl get deploy,svc,pvc
NAME                           READY   UP-TO-DATE   AVAILABLE   AGE
deployment.apps/g09-backend    2/2     2            2           2m57s
deployment.apps/g09-frontend   1/1     1            1           2m57s
deployment.apps/g09-mysql      1/1     1            1           2m57s

NAME                                  STATUS   VOLUME         CAPACITY   ACCESS MODES   STORAGECLASS   VOLUMEATTRIBUTESCLASS   AGE
persistentvolumeclaim/g09-mysql-pvc   Bound    g09-mysql-pv   1Gi        RWO                           <unset>                 2m57s
```
