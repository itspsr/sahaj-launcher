#!/usr/bin/env bash
# Sahaj Launcher build helper.
# Uses the durable toolchain in ~/workspace/tools (JDK 17 + Android SDK + Gradle 8.7).
# Usage: ./build.sh [gradle tasks...]   (default: assembleDebug)
set -euo pipefail
cd "$(dirname "$0")"
TOOLS="$HOME/workspace/tools"
export JAVA_HOME="$TOOLS/jdk17"
export ANDROID_HOME="$TOOLS/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export GRADLE_USER_HOME="$TOOLS/gradle-home"

# Java/Gradle cannot authenticate to the sandbox egress proxy, so route
# through a tiny local CONNECT bridge (reads proxy creds from env at
# runtime; nothing secret is stored in files).
if [ -n "${https_proxy:-${HTTPS_PROXY:-}}" ]; then
  if ! python3 -c "import socket; s=socket.socket(); s.settimeout(1); s.connect(('127.0.0.1',18080))" 2>/dev/null; then
    nohup python3 "$TOOLS/proxy-bridge.py" >/tmp/sahaj-proxy-bridge.log 2>&1 &
    sleep 1
  fi
  mkdir -p "$GRADLE_USER_HOME"
  cat > "$GRADLE_USER_HOME/gradle.properties" <<'EOF'
systemProp.https.proxyHost=127.0.0.1
systemProp.https.proxyPort=18080
systemProp.http.proxyHost=127.0.0.1
systemProp.http.proxyPort=18080
systemProp.http.nonProxyHosts=localhost|127.0.0.1
EOF
  export GRADLE_OPTS="-Xmx768m"
else
  export GRADLE_OPTS="-Xmx768m"
fi

if [ "$#" -eq 0 ]; then set -- assembleDebug; fi
exec "$TOOLS/gradle-8.7/bin/gradle" --no-daemon "$@"
