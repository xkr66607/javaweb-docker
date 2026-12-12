# F4 存储故障复现、修复与读写验证

| 项目 | 内容 |
| --- | --- |
| 采集来源 | 第 09 组 Ubuntu 虚拟机终端（minikube 单节点集群，Docker Engine + Compose v2） |
| 采集时间 | 2026-12-07 21:3x（虚拟机内终端） |
| 观察结论 | PVC 申请 128Mi 与 64Mi PV 不匹配进入 Pending；改为 64Mi 后 Bound 并读写成功 |
| 脱敏说明 | 输出中不含真实密码与 Token；数据库口令以 `$MYSQL_PASSWORD` 环境变量引用 |

```console
## 部署本组存储故障
$ kubectl apply -f k8s/exercises/f4-pv.yaml -f k8s/exercises/f4-pending.yaml -f k8s/exercises/f4-observer.yaml
persistentvolume/g09-f4-pv created
persistentvolumeclaim/g09-f4-pvc created
pod/g09-f4-observer created

## 定位 F4 容量不匹配
$ kubectl get pv g09-f4-pv; kubectl get pvc g09-f4-pvc; kubectl describe pvc g09-f4-pvc | tail -5
NAME        CAPACITY   ACCESS MODES   RECLAIM POLICY   STATUS      CLAIM   STORAGECLASS    VOLUMEATTRIBUTESCLASS   REASON   AGE
g09-f4-pv   64Mi       RWO            Retain           Available           g09-f4-manual   <unset>                          0s
NAME         STATUS    VOLUME      CAPACITY   ACCESS MODES   STORAGECLASS    VOLUMEATTRIBUTESCLASS   AGE
g09-f4-pvc   Pending   g09-f4-pv   0                         g09-f4-manual   <unset>                 0s
Used By:       g09-f4-observer
Events:
  Type     Reason          Age   From                         Message
  ----     ------          ----  ----                         -------
  Warning  VolumeMismatch  0s    persistentvolume-controller  Cannot bind to requested volume "g09-f4-pv": requested PV is too small

## 修正申请容量并恢复挂载
$ kubectl delete pod g09-f4-observer --wait=false && kubectl delete pvc g09-f4-pvc --timeout=60s && kubectl apply -f k8s/exercises/f4-fixed.yaml -f k8s/exercises/f4-observer.yaml && kubectl wait --for=condition=Ready pod/g09-f4-observer --timeout=100s
pod "g09-f4-observer" deleted from enterprise-g09 namespace
persistentvolumeclaim "g09-f4-pvc" deleted from enterprise-g09 namespace
persistentvolumeclaim/g09-f4-pvc created
pod/g09-f4-observer created
pod/g09-f4-observer condition met

## 确认卷绑定并实际读写
$ kubectl get pvc g09-f4-pvc; kubectl exec g09-f4-observer -- sh -c 'echo G09-storage-ok > /exercise/check && cat /exercise/check'
NAME         STATUS   VOLUME      CAPACITY   ACCESS MODES   STORAGECLASS    VOLUMEATTRIBUTESCLASS   AGE
g09-f4-pvc   Bound    g09-f4-pv   64Mi       RWO            g09-f4-manual   <unset>                 1s
G09-storage-ok

```
