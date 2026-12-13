# INC-G09-001 F4 存储故障演练

| 字段 | 内容 |
| --- | --- |
| 事件编号 | INC-G09-001 |
| 故障类型 | F4 存储故障（组号 G09，9 mod 5 = 4） |
| 受影响服务 | 演练专用 `g09-f4-pvc`、`g09-f4-observer`；业务库 `g09-mysql-pvc` 与三个业务服务全程正常 |
| 发现时间 | 2026-12-07 集群段部署完成后进入演练，PVC 创建后立即进入 Pending（事件 Age 为 0s）。精确时刻以[终端录制](../evidence/vm/recording.txt)为准 |
| 影响范围 | 仅演练 Pod 无法启动，挂载目录不可读写；前端、后端、MySQL 与 Ingress 不受影响，`/api/ready` 始终返回 UP |
| 演练环境 | Minikube profile `t53-g09`，命名空间 `enterprise-g09`，清单见 [k8s/exercises](../k8s/exercises) |
| 结论 | 已复现、已定位、已修复、已做挂载读写验证；2026-12-08 在本机重新演练一次，结论一致 |

## 一、业务现象

演练 Pod `g09-f4-observer` 一直未就绪，`/exercise` 挂载路径不可用；修复后执行 `kubectl wait --for=condition=Ready` 才返回 `condition met`。业务侧无异常：同一时段 `curl -H 'Host: g09.course.local' http://<节点>/api/ready` 返回 `{"code":"OK","status":"UP","version":"v2"}`，说明故障被隔离在演练资源内。

## 二、状态检查

先看卷与申请的状态，确认是绑定环节而不是调度或镜像环节：

```bash
kubectl get pv g09-f4-pv
kubectl get pvc g09-f4-pvc
kubectl describe pvc g09-f4-pvc | tail -5
```

```text
NAME        CAPACITY   ACCESS MODES   RECLAIM POLICY   STATUS      CLAIM   STORAGECLASS      VOLUMEATTRIBUTESCLASS   REASON   AGE
g09-f4-pv   64Mi       RWO            Retain           Available           g09-f4-manual     <unset>                          0s

NAME         STATUS    VOLUME      CAPACITY   ACCESS MODES   STORAGECLASS    VOLUMEATTRIBUTESCLASS   AGE
g09-f4-pvc   Pending   g09-f4-pv   0                         g09-f4-manual   <unset>                 0s
```

PV 为 `Available`、容量 64Mi；PVC 为 `Pending`、容量显示 0，且已通过 `volumeName` 指向该 PV。说明 PVC 已找到目标卷但绑定条件不成立，属于容量/访问模式不匹配，不是 StorageClass 缺失，也不是没有可用卷。

## 三、日志与 Events 证据

```bash
kubectl describe pvc g09-f4-pvc
```

```text
Used By:       g09-f4-observer
Events:
  Type     Reason          Age   From                         Message
  ----     ------          ----  ----                         -------
  Warning  VolumeMismatch  0s    persistentvolume-controller  Cannot bind to requested volume "g09-f4-pv": requested PV is too small
```

事件明确给出根因方向：`requested PV is too small`。本组故障属于 PVC 容量与 PV 容量不匹配，容器从未启动，因此没有容器日志，也没有 `--previous` 历史日志，这一点在提交时如实说明，不做补造。

## 四、根因

- 演练 PVC 申请 128Mi，演练 PV 只提供 64Mi，容量校验不通过，PVC 停在 `Pending`，Pod 一直等卷，无法 Ready。
- 首次演练还遇到一个干扰因素：PV 预先写了 `claimRef` 时，该集群会先把 PV 预绑定给该 PVC，容量比较被绕过，故障无法稳定复现。处理方式是去掉演练 PV 的预绑定，只保留 PVC 侧 `volumeName` 的显式选择，故障即可稳定复现。
- 教学集群使用手工 PV（`storageClassName: ""` 与自建 `g09-f4-manual`），没有动态供给，容量不匹配时不会自动扩容或换卷，只能人工修正。

## 五、最小修复

不做任何“重建集群”之类的大动作，只修正申请侧的一个字段：

```bash
kubectl delete pod g09-f4-observer --wait=false
kubectl delete pvc g09-f4-pvc --timeout=60s
kubectl apply -f k8s/exercises/f4-fixed.yaml -f k8s/exercises/f4-observer.yaml
kubectl wait --for=condition=Ready pod/g09-f4-observer --timeout=100s
```

`f4-fixed.yaml` 与 `f4-pending.yaml` 的唯一差异是 PVC 的 `resources.requests.storage` 由 128Mi 改为 64Mi，其余命名、访问模式、`volumeName`、StorageClass 保持一致，因此可以把变量锁定为“容量”一项。

## 六、恢复验证

```bash
kubectl get pvc g09-f4-pvc
kubectl exec g09-f4-observer -- sh -c 'echo G09-storage-ok > /exercise/check && cat /exercise/check'
```

```text
NAME         STATUS   VOLUME      CAPACITY   ACCESS MODES   STORAGECLASS    VOLUMEATTRIBUTESCLASS   AGE
g09-f4-pvc   Bound    g09-f4-pv   64Mi       RWO            g09-f4-manual   <unset>                 1s

G09-storage-ok
```

验证分三层：PVC `Bound`（绑定恢复）、Pod `condition met`（调度与启动恢复）、写入后读回同一字符串（存储真正可读写）。另外复核业务入口仍返回 UP，确认演练没有波及其他服务。

2026-12-08 在本机按同一清单重做一次，得到 `g09-native-pvc Bound 64Mi` 与读回的 `G09-storage-ok`，见[原生桌面录屏的终端复查](../evidence/vm/native-20261208.txt)。

## 七、预防措施

1. **清单评审**：PVC 与 PV 的 `capacity`、`accessModes`、`storageClassName` 三项必须逐项比对后再提交，演练前先 `kubectl apply --dry-run=client` 看一遍渲染结果。
2. **禁止预绑定**：业务与演练 PV 都不预写 `claimRef`，改由 PVC 侧 `volumeName` 显式指定，避免掩盖容量或访问模式问题。
3. **资源隔离**：演练使用独立的 PV/PVC/Pod 与独立名称前缀（`g09-f4-*`），业务库固定使用 `g09-mysql-pvc`，演练失败不影响业务卷。
4. **发布后巡检**：把 `kubectl get pvc` 的 `Pending` 数量纳入每次部署后的检查项，超过 5 分钟仍 Pending 即回看 Events。
5. **演练留痕**：故障工单按“现象 → 状态 → 证据 → 根因 → 修复 → 验证 → 预防”七段固定结构归档，命令与输出内联，不只写结论。

## 八、提交前需补齐的证据（尚未采集）

以下命令本次录制没有覆盖，提交前补采，并按“来源 / 采集时间 / 观察结论”三行头写入 evidence：

```bash
kubectl -n enterprise-g09 get pods -o wide
kubectl -n enterprise-g09 describe pod g09-f4-observer      # 修复前（Pending 状态）
kubectl -n enterprise-g09 get events --sort-by=.lastTimestamp
kubectl -n enterprise-g09 logs deploy/g09-frontend --timestamps --tail=20
kubectl -n enterprise-g09 logs deploy/g09-mysql --timestamps --tail=20
```

补充说明：`describe pod` 需在修复前采集，否则复现证据缺失；`--previous` 无历史日志的原因（容器未启动）已写在第三节，无需额外日志。
