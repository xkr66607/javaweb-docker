# INC-G09-001 F4 存储故障演练

2026 年 12 月 7 日在 t53-g09 集群完成。第一次实测发现，PV 预先指定 claimRef 时，该版本集群发生预绑定，未稳定触发容量不匹配。移除演练 PV 的预绑定，保留 PVC 对目标卷的显式选择后重测。

申请 128Mi 时，64Mi 卷为 Available，PVC 为 Pending。事件报告 VolumeMismatch 和 requested PV is too small。移除使用该演练申请的观察 Pod，将申请改为 64Mi 后重建，PVC 变为 Bound，观察 Pod 就绪。向挂载目录写入并读回 G09-storage-ok。业务数据库继续使用独立的 g09-mysql-pvc。[实操终端记录](../evidence/vm/recording.txt)

## 演练输入

- 在独立集群配置 `t53-g09` 的 `enterprise-g09` 命名空间使用 [F4 演练清单](../k8s/exercises)。
- 先创建专用 PV、容量不匹配的演练 PVC，以及挂载该 PVC 的观察 Pod。用 PVC 事件和 Pod 事件确认绑定及调度现象。
- 核对 PVC 请求与 PV 容量。按清单恢复匹配条件，再检查 PVC 绑定、Pod 启动与挂载读写。

## 复测步骤

1. 记录发现时间、实际影响与异常现象。
2. 保存故障期间的 `kubectl describe pvc`、`kubectl describe pod` 和 Events。
3. 保存修复后的 PVC、Pod 和挂载读写结果，复测平台就绪接口。
4. 根据实际事件写出根因、最小修复和防复发措施。
