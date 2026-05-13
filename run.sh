#!/bin/bash
# 编译并运行 mini-spring 版本演示
# 用法: ./run.sh v1 [v2, v3, ...]

set -e

VERSION="${1:-v1}"
PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
SRC="$PROJECT_DIR/src"
OUT="$PROJECT_DIR/out"

echo ">> 编译 $VERSION ..."
rm -rf "$OUT"
mkdir -p "$OUT"
javac -d "$OUT" "$SRC/com/minispring/$VERSION/"*.java

echo ">> 运行 $VERSION ..."
echo ""
java -cp "$OUT" "com.minispring.$VERSION.Demo"
