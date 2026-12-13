# G09 部署运行手册

## Compose 验证

在虚拟机进入项目根目录，按 README 准备 .env。运行 `docker compose config --quiet`、`docker compose up -d --build --wait`、`docker compose ps` 和 `docker compose logs --timestamps`。只发布 Frontend 的 18090 端口。

先在网页上保存一条可查到的模拟记录。用 `docker compose rm -sf mysql` 移除本项目 MySQL 容器，再用 `docker compose up -d --no-deps --wait mysql` 重建。保留 `t53-g09_mysql-data`，验证同一记录仍存在。

## Minikube 部署

以下示例使用现有教学虚拟机中的 Docker。用独立 profile 避免重名：

```bash
minikube start -p t53-g09 --driver=docker --container-runtime=containerd --cpus=2 --memory=2500
minikube addons enable ingress -p t53-g09
minikube addons enable metrics-server -p t53-g09
bash scripts/deploy_minikube.sh
```

脚本加载三张镜像、创建初始化 SQL ConfigMap 和两个 Secret，做 client dry-run 后部署。准备 .env 并用真实配置值替换示例占位项，Secret 示例文件用于讲解。部署后检查：

```bash
minikube -p t53-g09 kubectl -- -n enterprise-g09 get pods,service,endpoints,pvc,hpa
curl -H 'Host: g09.course.local' "http://$(minikube ip -p t53-g09)/api/ready"
```

在能直接访问 Minikube 节点的机器上，将 g09.course.local 指向该节点 IP 后可以打开 Ingress。教学 PV 绑定 Minikube 单节点路径，换节点应重新验证存储。

## 运维答辩

- 发布使用 `kubectl set image`。用 rollout status、rollout history、日志和 Events 检查，再用 rollout undo 恢复。
- 后端 readiness 检查数据库连通性，liveness 检查进程 HTTP 服务。Readiness 失败时先核对 Service、DNS、探针结果及数据库。
- HPA 统计 CPU 用量相对于 requests.cpu 的比值。排查未扩容先看 `top pods`、`describe hpa`、压测成功量和 Pod Pending 事件。
- F4 资源位于 k8s/exercises。只在本组命名空间应用演练资源，使用专用 PV 和 PVC 验证容量不匹配，恢复后查看 Pod 是否能读写挂载路径。

## 多环境配置

同一套代码在三套环境下运行，差异只体现在变量来源，不修改任何配置文件。

| 环境 | 启动方式 | 变量来源 | 数据库地址 |
| --- | --- | --- | --- |
| 本机开发 | `java -jar target/training-api-1.0.0.jar`，前端 `npm run dev` | 本机环境变量 | `jdbc:mysql://localhost:3306/ctts_g09` |
| Compose | `docker compose up -d --build --wait` | 根目录 `.env`（由 `.env.example` 复制） | `jdbc:mysql://mysql:3306/ctts_g09` |
| Kubernetes | `bash scripts/deploy_minikube.sh` | ConfigMap `g09-config` + Secret `g09-mysql-secret`、`g09-backend-secret`（脚本用 `.env` 生成） | `jdbc:mysql://g09-mysql.enterprise-g09.svc.cluster.local:3306/ctts_g09` |

必需变量为 `MYSQL_PASSWORD`、`MYSQL_ROOT_PASSWORD`、`JWT_KEY`，缺任意一项后端启动即失败；`DEMO_PASSWORD` 只影响首次生成的种子账号散列。仓库只保留 `.env.example` 与 `k8s/examples/secret.example.yaml` 两类占位文件。

## HPA 未扩容的判别

HPA 的利用率是「实际 CPU ÷ `requests.cpu`」，没有 `requests.cpu` 就没有分母，指标无法计算，所以 4.5 要求的 `requests.cpu` 是自动扩容的前提。

| 现象 | 判断依据 | 处理 |
| --- | --- | --- |
| 负载不足 | `kubectl top pod` 低于 60%，`get hpa` 的 TARGETS 正常但仍为 2 副本 | 加大压测并发或时长，不是集群问题 |
| metrics-server 异常 | `describe hpa` 出现 `FailedGetResourceMetric`、`unable to fetch metrics from resource metrics API` | 检查 `minikube addons enable metrics-server` 与 `kubectl get apiservice v1beta1.metrics.k8s.io` |
| 配置错误 | `get hpa` 显示 `TARGETS <unknown>`，或 Deployment 缺少 `resources.requests.cpu` | 补 `requests.cpu` 后重新 apply HPA |
| 集群资源不足 | 新副本 `Pending`，`describe pod` 出现 `FailedScheduling`（CPU 不足） | 降低 requests 或减少其他工作负载 |

本次实测日志里先出现 `FailedGetResourceMetric`（metrics-server 刚启用尚未就绪），随后出现两条 `SuccessfulRescale`，副本由 2 依次升到 3 和 4，可作为上述四类判别的对照案例。

## 证据采集清单

每份证据固定写三行头：`# 来源`、`# 采集时间`、`# 结论`，输出原样粘贴，敏感值脱敏。

```bash
# 镜像与构建
docker image ls --filter reference='g09-*' --format '{{.Repository}}:{{.Tag}}  {{.Size}}'
# Compose
docker compose config
docker compose up -d --build --wait
docker compose ps
docker compose logs --timestamps
# 集群对象
kubectl -n enterprise-g09 get pods -o wide
kubectl -n enterprise-g09 get deploy,svc,endpoints,pvc,hpa
kubectl -n enterprise-g09 describe pod <pod>
kubectl -n enterprise-g09 get events --sort-by=.lastTimestamp
kubectl -n enterprise-g09 logs deploy/g09-backend --timestamps --tail=30
kubectl -n enterprise-g09 logs deploy/g09-frontend --timestamps --tail=30
kubectl -n enterprise-g09 logs deploy/g09-mysql --timestamps --tail=30
# 发布与回滚
kubectl -n enterprise-g09 rollout history deploy/g09-backend
kubectl -n enterprise-g09 rollout status deploy/g09-backend
# 清单校验
kubectl apply --dry-run=client -f k8s/
```

若容器从未启动（例如 PVC Pending、调度失败），`logs --previous` 会没有历史日志，此时在证据里写明原因，不补造日志。
