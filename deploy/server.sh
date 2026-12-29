#!/usr/bin/env bash
# 服务器日常运维小工具（对齐 aiplatform / wishift：连接参数与 deploy/release.sh 同套默认，
# 可同法被环境变量覆盖；本脚本只操作 admin 应用容器，不提供共享 infra
# （semgravio-pg/semgravio-redis/semgravio-nginx）或网关的任何操作——infra 归 aiplatform
# 部署单元的 deploy/infra/ 独立管理。
#
# 仓库根执行（Git Bash）：
#   deploy/server.sh status    admin 容器概览（状态/镜像）
#   deploy/server.sh logs      跟日志（semgravio-admin，--tail 200）
#   deploy/server.sh restart   重启应用容器（不重建镜像、不动 infra，秒级）
#   deploy/server.sh rollback  回退到上一版程序镜像（「上一版」标签由 release.sh 发布时打；
#                              切回 ecs-previous 重建容器、不重新构建；只退程序镜像——
#                              数据库迁移不随回退，要回数据用备份恢复）
#   deploy/server.sh dump      pg_dump semgravio_admin → ~/backup-admin-<时间>.sql.gz
#   deploy/server.sh smoke     冒烟：Actuator UP ＋ OpenAPI 文档可达（容器内探测，宿主无 8081）
#   deploy/server.sh sh        应用级 shell：docker exec -it 进 semgravio-admin 容器
#   deploy/server.sh ssh       登服务器交互 shell（应急排查用）
# 换版上线（打包＋发布＋迁移＋重建）不是这里，用 deploy/release.sh。
# 完整 runbook（首装/发布/运维/备份恢复/secret 同步/验收）见 deploy/部署文档.md。
set -euo pipefail
cd "$(dirname "$0")/.."

SERVER_HOST="${SERVER_HOST:-3.70.172.160}"
SERVER_USER="${SERVER_USER:-ubuntu}"
SSH_KEY="${SSH_KEY:-$HOME/ssh/semgravio-eu-1.pem}"
REMOTE_DIR="${REMOTE_DIR:-semgravio-admin}"
REMOTE="${SERVER_USER}@${SERVER_HOST}"
SSH=(ssh -i "$SSH_KEY" -o BatchMode=yes -o ConnectTimeout=15 "$REMOTE")

case "${1:-help}" in
  status)
    "${SSH[@]}" "docker ps -a --filter name=semgravio-admin --format 'table {{.Names}}\t{{.Status}}\t{{.Image}}'"
    ;;
  logs)
    exec "${SSH[@]}" "docker logs -f --tail 200 semgravio-admin"
    ;;
  restart)
    "${SSH[@]}" 'docker restart semgravio-admin >/dev/null && echo 已重启 semgravio-admin（未重建镜像、未动共享 infra）'
    ;;
  rollback)
    # 切回上一版程序镜像（标签由 release.sh 发布时打；无标签时明确报错、不动容器）
    "${SSH[@]}" "REMOTE_DIR=$REMOTE_DIR bash -s" <<'REMOTE'
set -euo pipefail
if [ "${REMOTE_DIR:0:1}" = "/" ]; then APP_PATH="$REMOTE_DIR"; else APP_PATH="$HOME/$REMOTE_DIR"; fi
cd "$APP_PATH"
if ! docker image inspect semgravio-admin:ecs-previous >/dev/null 2>&1; then
  echo "错误：没有 semgravio-admin:ecs-previous 可回退（「上一版」标签只在发布时打，且可能已被更新一次的发布覆盖）"
  exit 1
fi
docker tag semgravio-admin:ecs-previous semgravio-admin:ecs
echo "-- 用上一版镜像重建容器（不重新构建）"
docker compose -f deploy/server.compose.yml --env-file .env.production up -d --force-recreate --no-build
echo "-- 等应用就绪（/actuator/health，最长 180s）"
wait_start=$SECONDS
until docker exec semgravio-admin wget -qO- http://localhost:8081/actuator/health 2>/dev/null | grep -q '"UP"'; do
  if [ $((SECONDS - wait_start)) -ge 180 ]; then
    echo "回退后 180s 未就绪；查日志：deploy/server.sh logs"
    exit 1
  fi
  sleep 3
done
echo "actuator/health : $(docker exec semgravio-admin wget -qO- http://localhost:8081/actuator/health)（期望 {\"status\":\"UP\"}）"
echo "回退完成（只退程序镜像；数据库迁移不随回退——要回数据用 ~/semgravio-admin-backups/ 备份恢复）"
REMOTE
    ;;
  dump)
    # 库不存在（首装未完成）即提示，不伪造空备份；备份≠回滚，恢复是人工决策（见 deploy/部署文档.md）
    "${SSH[@]}" 'if docker exec semgravio-pg psql -U semgravio_admin -d semgravio_admin -tAc "SELECT 1" >/dev/null 2>&1; then
      docker exec semgravio-pg pg_dump -U semgravio_admin semgravio_admin | gzip > ~/backup-admin-$(date +%F-%H%M%S).sql.gz \
        && ls -t ~/backup-admin-*.sql.gz | head -1
    else
      echo "semgravio_admin 库不存在——首装未完成，无库可备份" >&2; exit 1
    fi'
    ;;
  smoke)
    "${SSH[@]}" 'echo "actuator/health : $(docker exec semgravio-admin wget -qO- http://localhost:8081/actuator/health)（期望 {\"status\":\"UP\"}）"
echo "/v3/api-docs    : HTTP $(docker exec semgravio-admin wget --server-response -qO /dev/null http://localhost:8081/v3/api-docs 2>&1 | awk "/^  HTTP/{print \$2}" | tail -1)（期望 200）"'
    ;;
  sh)
    # 应用级 shell：进应用容器（AC「应用级」口径——其余一切经 docker/ssh 在容器面上）
    exec "${SSH[@]}" "docker exec -it semgravio-admin sh"
    ;;
  ssh)
    exec "${SSH[@]}"
    ;;
  *)
    grep '^# ' "$0" | tail -n +2
    ;;
esac
