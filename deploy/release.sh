#!/usr/bin/env bash
# 一键发布 semgravio-admin 到 semgravio-eu-1（AWS 法兰克福）——对齐 aiplatform / wishift
# 统一发布模板：本机全量检查门禁 → 发布批次（合 develop 到 main＋打 vYYYY.M.D.N 标签）→
# 打包 → scp → 服务器（infra 前置检查 → 清场解包 → 上一版标签 → 构建 → 备份 →
# 一次性容器迁移 → 启动 → 健康等待 → 验收）→ 备份下载回开发机 → 切回 develop。
# 仓库根执行：deploy/release.sh（PowerShell 里：bash deploy/release.sh）
#
# 连接参数默认＝法兰克福现网（与 aiplatform / wishift 同一套），环境变量可覆盖：
#   SERVER_HOST=3.70.172.160   SERVER_USER=ubuntu   SSH_KEY=$HOME/ssh/semgravio-eu-1.pem
#   REMOTE_DIR=semgravio-admin（相对服务器 $HOME；绝对路径以 / 开头也可）
#   INFRA_DIR=semgravio-infra（相对服务器 $HOME；共享 infra 单元目录）
#   RELEASE_NOTE=...（可选：发布批次提交说明末尾的一句话摘要，接在「——」后）
# 常用开关：SKIP_VERIFY=1 跳过本机全量检查（应急开关，须显式设置——缺省必跑）；
#   SKIP_BUILD=1 复用 dist/ 里最新的包只发布；SKIP_BACKUP=1 跳过部署前备份（同时跳过
#   备份下载回开发机）。
# 发布批次：与 wishift / aiplatform 同款流程——发布前 checkout main、merge --no-ff develop
# （批次提交「Merge branch 'develop'：YYYY-MM-DD 发布批次——…」）、打 vYYYY.M.D.N 标签；
# 失败删标签并切回 develop（main 停在批次提交上，修好 develop 后重跑）；结束切回 develop。
# 上线成功后自动推送 main、标签与 develop 到 origin（推送是发布流程的一部分）。
# 服务器侧动作内联在本脚本的远程段（经 SSH 灌入执行；deploy/rehearsal.sh 从本脚本
# 抽取同一远程段在隔离环境做黑盒排练，两处行为不劈叉）。
# 服务器侧日常运维（status/logs/restart/rollback/dump/smoke/sh）用 deploy/server.sh。
# 完整 runbook（首装/发布/运维/备份恢复/secret 同步/验收）见 deploy/部署文档.md。
set -euo pipefail
cd "$(dirname "$0")/.."

SERVER_HOST="${SERVER_HOST:-3.70.172.160}"
SERVER_USER="${SERVER_USER:-ubuntu}"
SSH_KEY="${SSH_KEY:-$HOME/ssh/semgravio-eu-1.pem}"
REMOTE_DIR="${REMOTE_DIR:-semgravio-admin}"
INFRA_DIR="${INFRA_DIR:-semgravio-infra}"
REMOTE="${SERVER_USER}@${SERVER_HOST}"
SSH_OPTS=(-i "$SSH_KEY" -o BatchMode=yes -o ConnectTimeout=15)

echo "== 0/8 本机全量检查（不过就停，什么都不动；应急须显式 SKIP_VERIFY=1） =="
if [ "${SKIP_VERIFY:-0}" = "1" ]; then
  echo "   ⚠ SKIP_VERIFY=1：跳过本机检查（应急开关，只在显式设置时生效）"
else
  echo "-- 后端 mvn verify（含 ArchUnit；须本地测试容器 PG/Redis 在跑）"
  mvn verify
fi

echo "== 1/8 前置检查（SSH 连通性与密钥） =="
[ -f "$SSH_KEY" ] || { echo "错误：找不到私钥 $SSH_KEY（可用 SSH_KEY=... 覆盖）"; exit 1; }
ssh "${SSH_OPTS[@]}" "$REMOTE" true || { echo "错误：SSH 连不上 $REMOTE（BatchMode 免密应为已配置）"; exit 1; }

echo "== 2/8 发布批次：合 develop 到 main 并打标签（-no-ff 批次提交；上线成功后 7/8 推送） =="
git checkout main
if ! git merge --no-ff develop -m "Merge branch 'develop'：$(date +%F) 发布批次${RELEASE_NOTE:+——$RELEASE_NOTE}"; then
  echo "错误：合并 develop 到 main 失败（冲突？）——已切回 develop，未做任何其他改动" >&2
  git checkout develop
  exit 1
fi
DATE_TAG=$(date +%Y.%-m.%-d)
N=$(git tag -l "v${DATE_TAG}.*" | wc -l | tr -d ' ')
TAG="v${DATE_TAG}.$((N + 1))"
git tag "$TAG"
echo "   ✓ main=$(git rev-parse --short main) 标签 $TAG"
# 批次之后的任一步失败：删本次标签、切回 develop；成功由 DEPLOY_SUCCEEDED=1 放行
cleanup_on_fail() {
  code=$?
  if [ "$code" != 0 ] && [ "${DEPLOY_SUCCEEDED:-0}" != 1 ]; then
    git tag -d "$TAG" >/dev/null 2>&1 || true
    echo "发布失败（已删标签 $TAG，main 停在 $(git rev-parse --short main)）；修好 develop 后重新执行 deploy/release.sh" >&2
  fi
  git checkout develop >/dev/null 2>&1 || true
  exit "$code"
}
trap cleanup_on_fail EXIT

echo "== 3/8 打包（main HEAD） =="
if [ "${SKIP_BUILD:-0}" = "1" ]; then
  BUNDLE=$(ls -t dist/semgravio-admin-deploy-*.tar.gz 2>/dev/null | head -1 || true)
  [ -n "$BUNDLE" ] || { echo "错误：dist/ 没有现成发布包；去掉 SKIP_BUILD 全新打包，或先跑 deploy/build-bundle.sh"; exit 1; }
  echo "复用现有包：$BUNDLE"
else
  # 只在 dist/ 开头的行里取末行——mvn 警告等杂散 stdout 不会被误当成包路径
  BUNDLE=$(deploy/build-bundle.sh | tee /dev/stderr | grep -E '^dist/' | tail -n 1)
  [ -n "$BUNDLE" ] || exit 1
fi
BASENAME=$(basename "$BUNDLE")

echo "== 4/8 上传（$(du -h "$BUNDLE" | cut -f1) → $REMOTE） =="
scp -i "$SSH_KEY" "$BUNDLE" "$REMOTE:"

echo "== 5/8 服务器：infra 前置检查 → 清场解包 → 上一版标签 → 构建 → 备份 → 迁移 → 启动 → 健康等待 → 验收 =="
# 服务器段内联在下方 heredoc（与 aiplatform / wishift 单文件发布脚本同形）；灌入前剥 \r：
# Windows checkout 是 CRLF，原始字节流过去远端 bash 把 pipefail\r 当非法选项。用进程替换
# 而非管道——管道 + pipefail 下 ssh 提前退出会让 tr 死于 SIGPIPE 连带误判发布失败。
ssh "${SSH_OPTS[@]}" "$REMOTE" \
  "BUNDLE_FN=$BASENAME REMOTE_DIR=$REMOTE_DIR INFRA_DIR=$INFRA_DIR SKIP_BACKUP=${SKIP_BACKUP:-0} \
   PG_CONTAINER=semgravio-pg REDIS_CONTAINER=semgravio-redis NGINX_CONTAINER=semgravio-nginx WEBNET=webnet \
   APP_CONTAINER=semgravio-admin APP_IMAGE=semgravio-admin:ecs DB_NAME=semgravio_admin DB_USER=semgravio_admin bash -s" \
  < <(tr -d '\r' <<'REMOTE'
set -euo pipefail

: "${BUNDLE_FN:?BUNDLE_FN 必填——发布包文件名}"
: "${REMOTE_DIR:?REMOTE_DIR 必填——远端应用目录}"
: "${INFRA_DIR:?INFRA_DIR 必填——共享 infra 目录}"
SKIP_BACKUP="${SKIP_BACKUP:-0}"
PG_CONTAINER="${PG_CONTAINER:-semgravio-pg}"
REDIS_CONTAINER="${REDIS_CONTAINER:-semgravio-redis}"
NGINX_CONTAINER="${NGINX_CONTAINER:-semgravio-nginx}"
WEBNET="${WEBNET:-webnet}"
APP_CONTAINER="${APP_CONTAINER:-semgravio-admin}"
APP_IMAGE="${APP_IMAGE:-semgravio-admin:ecs}"
DB_NAME="${DB_NAME:-semgravio_admin}"
DB_USER="${DB_USER:-semgravio_admin}"
HEALTH_TIMEOUT="${HEALTH_TIMEOUT:-180}"
BACKUP_ROOT="${BACKUP_ROOT:-$HOME/semgravio-admin-backups}"
BACKUP_MARKER="${BACKUP_MARKER:-/tmp/semgravio-admin-last-release-backup}"

if [ "${REMOTE_DIR:0:1}" = "/" ]; then APP_DIR="$REMOTE_DIR"; else APP_DIR="$HOME/$REMOTE_DIR"; fi
if [ "${INFRA_DIR:0:1}" = "/" ]; then INFRA_PATH="$INFRA_DIR"; else INFRA_PATH="$HOME/$INFRA_DIR"; fi

echo "-- infra 前置检查（缺失/不健康即中止——先在服务器上跑 infra 起栈：cd $INFRA_PATH && ./deploy.sh）"
# 本发布对共享 infra 只读检查：绝不启动/停止/重建 PG、Redis、nginx（按上述容器名检查）
infra_bad=0
command -v docker >/dev/null 2>&1 || { echo "   ✗ docker 不可用"; infra_bad=1; }
docker compose version >/dev/null 2>&1 || { echo "   ✗ docker compose v2 插件不可用"; infra_bad=1; }
for c in "$PG_CONTAINER" "$REDIS_CONTAINER" "$NGINX_CONTAINER"; do
  st=$(docker inspect -f '{{.State.Health.Status}}' "$c" 2>/dev/null || echo missing)
  if [ "$st" != "healthy" ]; then
    echo "   ✗ $c：$st"
    infra_bad=1
  else
    echo "   ✓ $c healthy"
  fi
done
if ! docker network inspect "$WEBNET" >/dev/null 2>&1; then
  echo "   ✗ 网络 $WEBNET 缺失"
  infra_bad=1
else
  echo "   ✓ $WEBNET 在"
fi
# 远端应用环境配置：重复发布靠它保持配置不丢，缺失说明首装未完成
if [ ! -f "$APP_DIR/.env.production" ]; then
  echo "   ✗ $APP_DIR/.env.production 缺失——先按 deploy/部署文档.md 完成首装"
  infra_bad=1
else
  echo "   ✓ 远端 .env.production 在（解包不覆盖它）"
fi
[ "$infra_bad" = 0 ] || { echo "infra 前置检查未过：未动现有应用，修好后重跑发布"; exit 1; }

echo "-- 清场解包 $BUNDLE_FN（不含 .env*，现网 env 不被覆盖；上一版残留全清）"
mkdir -p "$APP_DIR"
for entry in "$APP_DIR"/* "$APP_DIR"/.[!.]* "$APP_DIR"/..?*; do
  [ -e "$entry" ] || continue
  [ "$(basename "$entry")" = ".env.production" ] && continue
  rm -rf "$entry"
done
tar -xzf "$HOME/$BUNDLE_FN" --strip-components=1 -C "$APP_DIR"
rm "$HOME/$BUNDLE_FN"
# 双保险：解包后现网输入必须仍在（前置检查已验过它在）
[ -f "$APP_DIR/.env.production" ] || { echo "   ✗ 解包后 .env.production 丢失——立即人工排查"; exit 1; }
echo "   REVISION: $(cat "$APP_DIR/REVISION")"

echo "-- env 模板对照（模板必配、现网 .env.production 未配的变量；仅提示不中止）"
env_missing=$(comm -23 \
  <(grep -oE '^[A-Za-z_][A-Za-z0-9_]*=' "$APP_DIR/deploy/env.server.example" | sort -u) \
  <(grep -oE '^[A-Za-z_][A-Za-z0-9_]*=' "$APP_DIR/.env.production" 2>/dev/null | sort -u) || true)
if [ -n "$env_missing" ]; then
  echo "$env_missing" | sed 's/=$//' | sed 's/^/   ⚠ 缺 /'
else
  echo "   ✓ 无缺失"
fi

echo "-- 给运行中的镜像打「上一版」标签（回退用；须在构建之前——构建会覆写 :ecs 标签）"
if docker image inspect "$APP_IMAGE" >/dev/null 2>&1; then
  docker tag "$APP_IMAGE" "${APP_IMAGE%:*}:${APP_IMAGE##*:}-previous"
else
  echo "   （$APP_IMAGE 不在场——首发布或清理过镜像，跳过；server.sh rollback 会明示无标签）"
fi

echo "-- 构建镜像（服务器本地构建，构建失败时线上不受影响；build 有层缓存）"
docker compose -f "$APP_DIR/deploy/server.compose.yml" --env-file "$APP_DIR/.env.production" build

echo "-- 部署前备份（成对收进 ~/semgravio-admin-backups/<UTC 时间>/，只留最近 10 份；库已存在才备份，首装不伪造）"
rm -f "$BACKUP_MARKER"
if [ "${SKIP_BACKUP}" != "1" ]; then
  if docker exec "$PG_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -tAc 'SELECT 1' >/dev/null 2>&1; then
    BK="$BACKUP_ROOT/$(date -u +%Y%m%d-%H%M%S)"
    mkdir -p "$BK"
    docker exec "$PG_CONTAINER" pg_dump -U "$DB_USER" "$DB_NAME" | gzip > "$BK/db.sql.gz"
    echo "   $BK/db.sql.gz ($(du -h "$BK/db.sql.gz" | cut -f1))"
    echo "$(basename "$BK")" > "$BACKUP_MARKER"
    ls -1d "$BACKUP_ROOT"/* 2>/dev/null | sort | head -n -10 | while read -r d; do rm -rf "$d"; done
  else
    echo "   $DB_NAME 库不存在——按首装处理，跳过备份（不伪造旧版本备份）"
  fi
else
  echo "   SKIP_BACKUP=1，已跳过"
fi

echo "-- 一次性容器执行 Flyway 迁移（prod 不在应用启动自跑；只起数据源＋Flyway 瘦上下文，失败整体停、旧版本继续运行）"
if ! docker run --rm --network "$WEBNET" \
  --env-file "$APP_DIR/.env.production" \
  -e SPRING_PROFILES_ACTIVE=prod \
  "$APP_IMAGE" --migrate-only; then
  echo "   ✗ 迁移失败——旧版本继续运行，新版本未启动" >&2
  exit 1
fi

echo "-- 启动新版本（不重新构建）"
docker compose -f "$APP_DIR/deploy/server.compose.yml" --env-file "$APP_DIR/.env.production" up -d --no-build

echo "-- 健康等待（/actuator/health，最长 ${HEALTH_TIMEOUT}s）"
i=0
tries=$((HEALTH_TIMEOUT / 2))
until docker exec "$APP_CONTAINER" wget -qO- http://localhost:8081/actuator/health 2>/dev/null | grep -q '"UP"'; do
  i=$((i+1))
  if [ "$i" -ge "$tries" ]; then
    echo "   ✗ 应用 ${HEALTH_TIMEOUT}s 未就绪——发布失败，容器现场保留（未回滚、未自动恢复数据库）"
    echo "   排查：deploy/server.sh status / logs；人工恢复边界见 deploy/部署文档.md"
    echo "   现场："
    docker ps -a --filter "name=$APP_CONTAINER" --format 'table {{.Names}}\t{{.Status}}\t{{.Image}}'
    exit 1
  fi
  sleep 2
done
echo "   ✓ $(docker exec "$APP_CONTAINER" wget -qO- http://localhost:8081/actuator/health)"

echo "-- 验收：OpenAPI 文档可达（admin-web 对接面）"
OPENAPI_HTTP=$(docker exec "$APP_CONTAINER" wget --server-response -qO /dev/null http://localhost:8081/v3/api-docs 2>&1 | awk '/^  HTTP/{print $2}' | tail -1)
echo "   /v3/api-docs HTTP $OPENAPI_HTTP（期望 200）"
[ "$OPENAPI_HTTP" = "200" ] || { echo "   ✗ OpenAPI 文档不可达——发布失败（现场保留，排查同上）"; exit 1; }

docker ps --filter "name=$APP_CONTAINER" --format 'table {{.Names}}\t{{.Status}}\t{{.Image}}'
REMOTE
)

echo "== 6/8 备份下载回开发机（防服务器整块盘坏掉） =="
if [ "${SKIP_BACKUP:-0}" = "1" ]; then
  echo "   SKIP_BACKUP=1：当次未做发布前备份，跳过下载"
else
  LAST_BK=$(ssh "${SSH_OPTS[@]}" "$REMOTE" "cat /tmp/semgravio-admin-last-release-backup 2>/dev/null || true")
  if [ -n "$LAST_BK" ]; then
    mkdir -p backups
    scp -q -i "$SSH_KEY" -r "$REMOTE:semgravio-admin-backups/$LAST_BK" backups/
    echo "   ✓ backups/$LAST_BK"
  else
    echo "   当次无备份（首装库不存在）——跳过下载"
  fi
fi

DEPLOY_SUCCEEDED=1

echo "== 7/8 推送：main、标签 $TAG、develop → origin =="
if ! git push origin main develop "$TAG"; then
  echo "错误：推送失败——发布已成功上线（不回滚）；本地 main/develop/$TAG 完整，修好远端后手动补推：git push origin main develop $TAG" >&2
  exit 1
fi
echo "   ✓ 已推送 main、develop、$TAG"

echo "== 完成：$BASENAME 已上线（main=$(git rev-parse --short main) 标签 $TAG；已切回 develop） =="
