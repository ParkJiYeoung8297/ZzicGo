#!/usr/bin/env bash
set -euo pipefail

if [[ "${EUID}" -ne 0 ]]; then
  echo "root 권한으로 실행해야 합니다." >&2
  exit 1
fi

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"

ALLOY_SOURCE="$SCRIPT_DIR/alloy/config.alloy"
SYSTEMD_SOURCE="$SCRIPT_DIR/alloy/alloy.service.d/zzicgo.conf"
NGINX_SOURCE="$SCRIPT_DIR/nginx/zzicgo-logging.conf"

ALLOY_ENV="/etc/alloy/zzicgo.env"
ALLOY_TARGET="/etc/alloy/config.alloy"
SYSTEMD_TARGET="/etc/systemd/system/alloy.service.d/zzicgo.conf"
NGINX_TARGET="/etc/nginx/conf.d/zzicgo-logging.conf"

for source_file in "$ALLOY_SOURCE" "$SYSTEMD_SOURCE" "$NGINX_SOURCE"; do
  if [[ ! -f "$source_file" ]]; then
    echo "배포 파일이 없습니다: $source_file" >&2
    exit 1
  fi
done

if [[ ! -f "$ALLOY_ENV" ]]; then
  echo "Alloy 환경 파일이 없습니다: $ALLOY_ENV" >&2
  exit 1
fi

for required_key in GRAFANA_CLOUD_OTLP_ENDPOINT GRAFANA_CLOUD_OTLP_USERNAME GRAFANA_CLOUD_OTLP_TOKEN GRAFANA_CLOUD_METRICS_URL GRAFANA_CLOUD_METRICS_USERNAME GRAFANA_CLOUD_METRICS_TOKEN ZZICGO_METRICS_HOST; do
  if ! grep -Eq "^${required_key}=.+" "$ALLOY_ENV"; then
    echo "수집 환경변수를 먼저 추가해야 합니다: $required_key" >&2
    exit 1
  fi
done
if grep -Eq 'replace-with-a-(traces|metrics)-write-token|otlp-gateway-prod-REGION|prometheus-prod-REGION' "$ALLOY_ENV"; then
  echo "예시 metrics/OTLP endpoint/token을 실제 Grafana Cloud 값으로 교체해야 합니다." >&2
  exit 1
fi

echo "Alloy 설정 문법을 검사합니다."
env \
  GRAFANA_CLOUD_LOKI_URL=https://example.invalid/loki/api/v1/push \
  GRAFANA_CLOUD_LOKI_USERNAME=validation \
  GRAFANA_CLOUD_API_TOKEN=validation \
  GRAFANA_CLOUD_OTLP_ENDPOINT=https://example.invalid/otlp \
  GRAFANA_CLOUD_OTLP_USERNAME=validation \
  GRAFANA_CLOUD_OTLP_TOKEN=validation \
  GRAFANA_CLOUD_METRICS_URL=https://example.invalid/api/prom/push \
  GRAFANA_CLOUD_METRICS_USERNAME=validation \
  GRAFANA_CLOUD_METRICS_TOKEN=validation \
  ZZICGO_METRICS_HOST=validation-host \
  ZZICGO_ENVIRONMENT=production \
  ZZICGO_APP_LOG_PATH=/var/log/zzicgo/app.log \
  ZZICGO_NGINX_ACCESS_LOG_PATH=/var/log/nginx/zzicgo_access.log \
  ZZICGO_NGINX_ERROR_LOG_PATH=/var/log/nginx/zzicgo_error.log \
  alloy validate "$ALLOY_SOURCE"

echo "설정 파일을 설치합니다."
install -d -o root -g alloy -m 750 /etc/alloy
install -o root -g alloy -m 640 "$ALLOY_SOURCE" "$ALLOY_TARGET"

install -d -o root -g root -m 755 /etc/systemd/system/alloy.service.d
install -o root -g root -m 644 "$SYSTEMD_SOURCE" "$SYSTEMD_TARGET"

install -d -o root -g root -m 755 /etc/nginx/conf.d
install -o root -g root -m 644 "$NGINX_SOURCE" "$NGINX_TARGET"

echo "Nginx 설정을 검사합니다."
nginx -t

echo "Alloy를 재시작합니다."
systemctl daemon-reload
systemctl enable alloy.service
systemctl restart alloy.service

for _ in $(seq 1 30); do
  if curl --fail --silent http://127.0.0.1:12345/-/ready >/dev/null; then
    break
  fi
  sleep 1
done

curl --fail http://127.0.0.1:12345/-/ready
systemctl is-active alloy.service

echo "Nginx 설정을 다시 불러옵니다."
systemctl reload nginx

echo "모니터링 설정 배포가 완료되었습니다."
