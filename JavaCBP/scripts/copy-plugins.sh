#!/usr/bin/env bash
# Build (tuỳ chọn) và chép các file plugin-*.jar sang app-host/plugins/
# Ví dụ:
#   ./scripts/copy-plugins.sh                    # chép cả 7 plugin
#   ./scripts/copy-plugins.sh length-converter   # chỉ chép 1 plugin
#   ./scripts/copy-plugins.sh --clean            # xóa hết .jar trong app-host/plugins/
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$ROOT/app-host/plugins"
mkdir -p "$DEST"

if [[ "${1:-}" == "--clean" ]]; then
  rm -f "$DEST"/*.jar
  echo "Đã xóa toàn bộ .jar trong $DEST"
  exit 0
fi

DEFAULT_PLUGINS=(
  tax-engine
  exchange-rate
  length-converter
  currency-converter
  tax-calculator
  salary-calculator
  foreign-salary
)

TARGETS=("$@")
if [[ ${#TARGETS[@]} -eq 0 ]]; then
  TARGETS=("${DEFAULT_PLUGINS[@]}")
fi

for name in "${TARGETS[@]}"; do
  jar="$ROOT/plugins/plugin-$name/target/plugin-$name.jar"
  if [[ ! -f "$jar" ]]; then
    echo "Chưa có $jar -> chạy mvn package..."
    (cd "$ROOT" && mvn -q -DskipTests package)
    break
  fi
done

for name in "${TARGETS[@]}"; do
  jar="$ROOT/plugins/plugin-$name/target/plugin-$name.jar"
  cp -f "$jar" "$DEST/"
  echo "  -> Đã chép plugin-$name.jar vào app-host/plugins/"
done

echo "Hoàn tất. Bấm 'Reload Plugins' trên trình duyệt để nạp cấu phần mới."
