#!/usr/bin/env bash
set -euo pipefail

project_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
jdk_home="${REMINDER_JAVA_HOME:-C:/Program Files/Android/Android Studio/jbr}"

java_bin="$jdk_home/bin/java"
javac_bin="$jdk_home/bin/javac"
if [[ -f "$java_bin.exe" ]]; then
    java_bin="$java_bin.exe"
fi
if [[ -f "$javac_bin.exe" ]]; then
    javac_bin="$javac_bin.exe"
fi

if [[ ! -x "$java_bin" || ! -x "$javac_bin" ]]; then
    printf '未找到完整的 JDK 21：%s\n请检查脚本中的 JDK 路径。\n' "$jdk_home" >&2
    exit 1
fi

if ! java_version="$("$java_bin" -version 2>&1)"; then
    printf '无法启动 Java：%s\n%s\n' "$java_bin" "$java_version" >&2
    exit 1
fi
case "$java_version" in
    *'version "21.'*|*'version "21"'*|*'version "21-'*|*'version "21+'*) ;;
    *)
        printf '打包需要 JDK 21，当前检测结果：\n%s\n' "$java_version" >&2
        exit 1
        ;;
esac

export JAVA_HOME="$jdk_home"
export PATH="$JAVA_HOME/bin:$PATH"

# 默认使用已有依赖缓存；缺少缓存时可用 --online 联网构建。
offline_args=(--offline)
if [[ "${1:-}" == "--online" ]]; then
    offline_args=()
    shift
fi

printf '使用 JDK 21：%s\n' "$JAVA_HOME"
cd -- "$project_dir"
exec ./gradlew :app:assembleRelease "${offline_args[@]}" --no-daemon --console=plain "$@"
