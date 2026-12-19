#!/bin/bash
set -eo pipefail

BACKEND_DIR="/home/ubuntu/backend"
APP_DIR="$BACKEND_DIR/app"
ENV_FILE="$BACKEND_DIR/.env"
PORT1=8081
PORT2=8082
HEALTH_URL="/actuator/health"
MONITORING_ENV="${ZZICGO_MONITORING_ENV:-/home/ubuntu/monitoring/monitoring.env}"

if [[ ! -r "$ENV_FILE" || ! -d "$APP_DIR" ]]; then
  echo "백엔드 환경 파일 또는 작업 디렉터리가 없습니다: $ENV_FILE / $APP_DIR" >&2
  exit 1
fi

exec 9>"$BACKEND_DIR/.deploy.lock"
if ! flock -n 9; then
  echo "다른 백엔드 배포가 진행 중입니다." >&2
  exit 1
fi

if [[ ! -r "$MONITORING_ENV" ]]; then
  echo "모니터링 환경 파일을 읽을 수 없습니다: $MONITORING_ENV" >&2
  exit 1
fi

set -a
source "$MONITORING_ENV"
set +a


echo "🚀 Zero-Downtime Deployment Start (Safe Mode)"

# 환경변수 로드
set -a
source "$ENV_FILE"
set +a

cd "$APP_DIR"

JAR_FILE="${1:-}"
if [[ -z "$JAR_FILE" ]]; then
  for candidate in "$APP_DIR"/*.jar; do
    [[ -f "$candidate" && "$candidate" != *-plain.jar ]] || continue
    if [[ -z "$JAR_FILE" || "$candidate" -nt "$JAR_FILE" ]]; then
      JAR_FILE="$candidate"
    fi
  done
fi
if [[ -z "$JAR_FILE" || ! -r "$JAR_FILE" || "$JAR_FILE" == *-plain.jar ]]; then
  echo "실행할 Spring Boot JAR를 찾을 수 없습니다." >&2
  exit 1
fi
echo "📁 Using JAR: $JAR_FILE"

# 현재 실행중인 포트 확인
CURRENT_PORT=$(lsof -nP -iTCP -sTCP:LISTEN 2>/dev/null | awk '$1 == "java" && $9 ~ /:(8081|8082)$/ { sub(/^.*:/, "", $9); print $9 }' | sort -u || true)
if [[ "$CURRENT_PORT" == *$'\n'* ]]; then
  echo "8081과 8082가 모두 실행 중입니다. 기존 프로세스 상태를 확인한 뒤 재배포하세요." >&2
  exit 1
fi

if [ "$CURRENT_PORT" == "$PORT1" ]; then
  IDLE_PORT=$PORT2
elif [ "$CURRENT_PORT" == "$PORT2" ]; then
  IDLE_PORT=$PORT1
else
  echo "⚠ 아무 것도 실행되지 않음 → 8081 사용"
  IDLE_PORT=$PORT1
fi

echo "🔍 현재 포트: ${CURRENT_PORT:-none}"
echo "🆕 시작할 포트: $IDLE_PORT"

# 포트별 애플리케이션 로그 파일
export APP_ENVIRONMENT=production
export LOG_FILE_NAME="/var/log/zzicgo/app-${IDLE_PORT}.log"

echo "📝 Application log: $LOG_FILE_NAME"

# Separate management ports prevent collisions while both JVMs are running.
export ZZICGO_MANAGEMENT_PORT=$((IDLE_PORT + 10000))

# 새 서버 실행
nohup java -Xms256m -Xmx512m \
  -javaagent:/opt/otel/opentelemetry-javaagent-2.32.0.jar \
  -jar "$JAR_FILE" \
  --server.port="$IDLE_PORT" \
  --server.address=127.0.0.1 \
  --spring.profiles.include="${SPRING_PROFILES_INCLUDE:+${SPRING_PROFILES_INCLUDE},}metrics" \
  9>&- < /dev/null > "$APP_DIR/console.log" 2> "$APP_DIR/error.log" &


NEW_PID=$!
echo "📌 New PID = $NEW_PID"

echo "⏳ Health Check 시작: http://localhost:$IDLE_PORT$HEALTH_URL"

SUCCESS=false

# Health check 시간 90초로 증가
for i in {1..30}
do
  HEALTH=$(curl -s --fail --connect-timeout 2 --max-time 5 "http://127.0.0.1:$IDLE_PORT$HEALTH_URL" | grep '"status":"UP"' || true)
  if [ ! -z "$HEALTH" ]; then
    echo "✅ Health OK → 새 서버 준비됨"
    SUCCESS=true
    break
  fi
  echo "⏳ Health Check 대기중... ($i/30)"
  sleep 3
done

if [ "$SUCCESS" = false ]; then
  echo "❌ Health Failed → 새 서버만 종료 (기존 서버 유지)"
  kill "$NEW_PID" 2>/dev/null || true
  exit 1
fi



# Nginx upstream 설정
UPSTREAM_DIR="/etc/nginx/upstreams"
UPSTREAM_LINK="/etc/nginx/conf.d/zzicgo-upstream.conf"
NEW_UPSTREAM="${UPSTREAM_DIR}/zzicgo-${IDLE_PORT}.conf"

# 전환 실패 시 복구할 기존 링크 저장
OLD_UPSTREAM=$(readlink "$UPSTREAM_LINK" 2>/dev/null || true)

if [ ! -f "$NEW_UPSTREAM" ]; then
  echo "❌ upstream 설정 파일이 없습니다: $NEW_UPSTREAM"
  kill "$NEW_PID" 2>/dev/null || true
  exit 1
fi

echo "🔀 Nginx upstream 전환: ${IDLE_PORT}"

sudo ln -sfn \
  "$NEW_UPSTREAM" \
  "$UPSTREAM_LINK"

# 변경된 Nginx 설정 검증
if ! sudo nginx -t; then
  echo "❌ Nginx 설정 검증 실패 → 기존 upstream 복구"

  if [ -n "$OLD_UPSTREAM" ]; then
    sudo ln -sfn "$OLD_UPSTREAM" "$UPSTREAM_LINK"
  fi

  kill "$NEW_PID" 2>/dev/null || true
  exit 1
fi

# 새 upstream 설정 적용
if ! sudo systemctl reload nginx; then
  echo "❌ Nginx reload 실패 → 기존 upstream 복구"

  if [ -n "$OLD_UPSTREAM" ]; then
    sudo ln -sfn "$OLD_UPSTREAM" "$UPSTREAM_LINK"
    if ! sudo nginx -t || ! sudo systemctl reload nginx; then
      echo "⚠ 기존 upstream 링크는 복구했지만 Nginx 재적용에 실패했습니다." >&2
    fi
  fi

  echo "❌ 새 서버 종료 (기존 서버 유지)"
  kill "$NEW_PID" 2>/dev/null || true
  exit 1
fi

echo "✅ Nginx가 ${IDLE_PORT} 포트를 바라봅니다."

# 기존 서버 종료 (새 서버가 올라온 뒤에만)
# Nginx 전환이 끝난 다음 기존 서버 종료
if [ -n "${CURRENT_PORT:-}" ]; then
  echo "🔪 기존 서버(${CURRENT_PORT}) 종료"

  CURRENT_PID=$(sudo lsof -t \
    -iTCP:"$CURRENT_PORT" \
    -sTCP:LISTEN 2>/dev/null || true)

  if [ -n "$CURRENT_PID" ]; then
    kill "$CURRENT_PID" 2>/dev/null || true
  fi
fi

echo "🎉 무중단 배포 완료! 현재 실행중인 포트 = $IDLE_PORT"
