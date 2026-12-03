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
