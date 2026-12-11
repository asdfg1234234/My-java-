#!/usr/bin/env bash
# ============================================================
#  一键启动 springBootTest 后端（给 AI / Git Bash 用）
#
#  用法：
#      bash start-backend.sh                 # 启动（前台，Ctrl+C 停）
#      bash start-backend.sh --check         # 只体检不启动：环境/Maven/Java/MySQL/端口 逐项报告
#      bash start-backend.sh --stop          # 停掉占用 8081 的后端进程（后台启动的也能停）
#      bash start-backend.sh <项目绝对路径>    # 项目不在脚本所在目录时
#
#  它会依次做：
#    1. 清掉 SERVER__PORT / SERVER_PORT（会劫持 server.port，见 AI_START_HERE.md 坑 2）
#    2. 确认 MySQL80 服务在跑，不在就 net start
#    3. t_user 为空时用 ../game_auth.sql 灌种子数据
#    4. 定位 Maven；**~/.m2 被清空时自动从 maven-wrapper.properties 里的地址下载**
#    5. 用 classworlds 启动器跑 spring-boot:run
#
#  为什么不用 ./mvnw 或 mvn：
#     本机 Git Bash 下 mvn / mvnw 的 shell 脚本会把 Unix 路径喂给 Windows JVM，必然报
#     ClassNotFoundException: plexus.classworlds.launcher.Launcher（项目自带的 mvnw 也一样崩）。
#     从 Bash 调 cmd.exe 又被安全策略拒绝。所以只能直接调 java + plexus-classworlds。
# ============================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# ---------- 参数解析 ----------
MODE="run"
PROJ=""
for a in "$@"; do
  case "$a" in
    --check|-c) MODE="check" ;;
    --stop|-s)  MODE="stop" ;;
    -*)         echo "未知参数: $a" >&2; exit 2 ;;
    *)          PROJ="$a" ;;
  esac
done
PROJ="${PROJ:-$SCRIPT_DIR}"
PROJ="${PROJ%/}"
PROJ_WIN="$(cygpath -w "$PROJ")"

MYSQL_BIN="/c/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe"
MYSQL_USER="root"
MYSQL_PASS="123456"
MYSQL_DB="game_auth"
SEED_SQL="$(dirname "$PROJ")/game_auth.sql"
APP_PORT="${APP_PORT:-8081}"

log() { printf '[env-up] %s\n' "$*"; }

# ---------- 0. stop 模式：只杀端口上的进程，不做任何其它准备 ----------
if [ "$MODE" = "stop" ]; then
  # ⚠️ 末尾的 || true 不能去掉：set -o pipefail 下 grep 没匹配到会返回 1，
  #    整个命令替换随之失败，set -e 会让脚本在这里静默退出（连后面的提示都打不出来）。
  PIDS="$(netstat -ano 2>/dev/null | grep ":${APP_PORT}.*LISTENING" | awk '{print $NF}' | sort -u || true)"
  if [ -z "$PIDS" ]; then
    log "端口 $APP_PORT 上没有监听进程，后端本来就没在跑"
    exit 0
  fi
  for p in $PIDS; do
    log "停止 PID $p（占用端口 $APP_PORT）"
    MSYS_NO_PATHCONV=1 taskkill /PID "$p" /F >/dev/null 2>&1 \
      || log "  taskkill 失败（可能需要管理员权限）"
  done
  sleep 2
  if netstat -ano 2>/dev/null | grep -q ":${APP_PORT}.*LISTENING"; then
    log "警告：端口 $APP_PORT 仍被占用，可能还有别的进程"
    exit 1
  fi
  log "端口 $APP_PORT 已释放，后端已停止"
  exit 0
fi

# ---------- 1. 环境变量护栏 ----------
# SERVER__PORT=51484 是 WorkBuddy 注入的，Spring 松散绑定把它当成 server.port，
# 优先级高于 application-dev.properties，而 51484 被宿主进程占用 → 启动直接失败。
for v in SERVER__PORT SERVER_PORT server_port; do
  if [ -n "${!v:-}" ]; then
    log "清掉环境变量 $v=${!v}"
    unset "$v"
  fi
done
export MAVEN_OPTS="${MAVEN_OPTS:-} -Dfile.encoding=UTF-8"

# ---------- 2. MySQL ----------
mysql_ok() { "$MYSQL_BIN" -u"$MYSQL_USER" -p"$MYSQL_PASS" -e "SELECT 1" >/dev/null 2>&1; }

if ! mysql_ok; then
  log "MySQL 连不上，尝试启动 MySQL80 服务"
  MSYS_NO_PATHCONV=1 net start MySQL80 >/dev/null 2>&1 || true
  for _ in $(seq 1 10); do
    mysql_ok && break
    sleep 3
  done
fi
if mysql_ok; then
  log "MySQL 就绪"
else
  log "警告：MySQL 仍不可用，应用会在初始化连接池时启动失败"
fi

# ---------- 3. 种子数据 ----------
if [ -f "$SEED_SQL" ]; then
  ROWS="$("$MYSQL_BIN" -u"$MYSQL_USER" -p"$MYSQL_PASS" -N -B \
          -e "SELECT COUNT(*) FROM ${MYSQL_DB}.t_user" 2>/dev/null || echo "")"
  if [ "$ROWS" = "0" ]; then
    log "${MYSQL_DB}.t_user 为空，导入种子数据 $(basename "$SEED_SQL")"
    "$MYSQL_BIN" -u"$MYSQL_USER" -p"$MYSQL_PASS" --default-character-set=utf8mb4 \
      "$MYSQL_DB" < "$SEED_SQL"
    log "种子数据已导入"
  elif [ -n "$ROWS" ]; then
    log "${MYSQL_DB}.t_user 已有 $ROWS 行，跳过导入"
  else
    log "${MYSQL_DB}.t_user 查不到（库或表还不存在），等应用启动时自建"
  fi
else
  log "未找到 $SEED_SQL，跳过种子导入"
fi

# ---------- 4. 定位 Maven（缺则自动下载） ----------
WRAPPER_PROPS="$PROJ/.mvn/wrapper/maven-wrapper.properties"
DIST_URL="$(sed -n 's/^[[:space:]]*distributionUrl=//p' "$WRAPPER_PROPS" 2>/dev/null | tr -d '\r' | head -1)"
WANT_VER="$(printf '%s' "$DIST_URL" | sed -n 's/.*apache-maven-\([0-9][0-9.]*\)-bin\.zip.*/\1/p')"

# mvnw / mvnw.cmd 缓存目录名 = md5(distributionUrl)（实测确认：md5 结果与 mvnw.cmd 建出的目录同名）。
# 对齐它，是为了让「脚本下载的」和「mvnw.cmd 下载的」互相复用，不重复下 9MB。
DIST_HASH=""
[ -n "$DIST_URL" ] && DIST_HASH="$(printf '%s' "$DIST_URL" | md5sum | cut -d' ' -f1)"

# 本机存在两种缓存布局，必须都认（踩过一次坑：只认 A 会导致重复下载）：
#   A) dists/apache-maven-<v>-bin/<随机hash>/apache-maven-<v>/    ← 旧 wrapper / 本项目早期缓存
#   B) dists/apache-maven-<v>/<md5(distributionUrl)>/             ← mvnw.cmd 的布局，Maven 文件平铺在 hash 目录里
# 靠「目录下有 lib/」来判定是不是一个真正可用的发行版。
find_mh() {
  local v="${1:-}" d
  local pats=()
  if [ -n "$v" ]; then
    pats+=( "$HOME"/.m2/wrapper/dists/apache-maven-"$v"-bin/*/apache-maven-"$v" )
    pats+=( "$HOME"/.m2/wrapper/dists/apache-maven-"$v"/*/ )
  else
    pats+=( "$HOME"/.m2/wrapper/dists/apache-maven-*-bin/*/apache-maven-* )
    pats+=( "$HOME"/.m2/wrapper/dists/apache-maven-*/*/ )
  fi
  for d in "${pats[@]}"; do
    [ -d "$d/lib" ] && { printf '%s\n' "${d%/}"; return 0; }
  done
  return 1
}

MH=""
[ -n "$WANT_VER" ] && MH="$(find_mh "$WANT_VER" || true)"
[ -z "$MH" ] && MH="$(find_mh "" || true)"

if [ -z "$MH" ]; then
  # 本机没有 Maven 发行版（~/.m2/wrapper 被重置清空时就是这样）
  if [ -z "$DIST_URL" ]; then
    log "找不到 Maven，且 maven-wrapper.properties 里没有 distributionUrl，无法自动下载"
    exit 1
  fi
  VER="${WANT_VER:-3.9.9}"
  DEST="$HOME/.m2/wrapper/dists/apache-maven-${VER}/${DIST_HASH}"
  mkdir -p "$DEST"
  # ⚠️ curl 是原生 Windows 程序（C:\Windows\system32\curl），不认 Git Bash 的 /tmp 这类
  #    虚拟路径，-o 必须给 Windows 路径，否则报 "Failure writing output to destination"。
  ZIP_WIN="$(cygpath -w "$DEST/maven.zip")"
  log "本机没有 Maven 发行版，自动下载 apache-maven-${VER}（约 9MB，仅首次）"
  OK=0
  # 先按项目里写的地址下，失败再退到阿里云镜像（国内更快）
  for URL in "$DIST_URL" \
             "https://maven.aliyun.com/repository/public/org/apache/maven/apache-maven/${VER}/apache-maven-${VER}-bin.zip"; do
    log "  尝试 $URL"
    if curl -fL --retry 2 --connect-timeout 15 -o "$ZIP_WIN" "$URL" 2>/dev/null; then
      OK=1; break
    fi
  done
  if [ "$OK" != "1" ]; then
    log "Maven 下载失败（没网？）。可以让用户双击 qidonghouduan.bat 走 mvnw.cmd 试试"
    exit 1
  fi
  # 压缩包内层是 apache-maven-<v>/，而 mvnw 的布局是「内容平铺在 hash 目录下」，所以解到临时目录再搬平
  UNZIP_TMP="$DEST/.unzip"
  rm -rf "$UNZIP_TMP"; mkdir -p "$UNZIP_TMP"
  unzip -q -o "$DEST/maven.zip" -d "$UNZIP_TMP" || { log "解压 $DEST/maven.zip 失败"; rm -rf "$UNZIP_TMP"; exit 1; }
  if [ -d "$UNZIP_TMP/apache-maven-${VER}" ]; then
    find "$UNZIP_TMP/apache-maven-${VER}" -mindepth 1 -maxdepth 1 -exec mv -f {} "$DEST/" \;
  fi
  rm -rf "$UNZIP_TMP" "$DEST/maven.zip"
  MH="$DEST"
  [ -d "$MH/lib" ] || { log "解压结果不对（缺少 lib/），下载包可能不完整：$MH"; exit 1; }
  log "Maven 就绪：$MH"
fi

MH_WIN="$(cygpath -w "$MH")"
# 同上：ls 在无匹配时非零，pipefail 会让赋值失败 → 必须 || true，否则下面那句友好提示永远不会出现
CW="$(ls "$MH"/boot/plexus-classworlds-*.jar 2>/dev/null | head -1 || true)"
if [ -z "$CW" ]; then log "找不到 plexus-classworlds jar，Maven 发行版不完整：$MH"; exit 1; fi
CW_WIN="$(cygpath -w "$CW")"
log "Maven: $MH"

# ---------- 5. 定位 java ----------
JH_U="$(cygpath -u "${JAVA_HOME:-/c/Program Files/Zulu/zulu-21}" 2>/dev/null || echo "")"
JH_U="${JH_U%/}"   # JAVA_HOME 末尾常自带反斜杠，去掉避免出现 //bin/java.exe
JAVA_BIN=""
for cand in "$JH_U/bin/java.exe" "$JH_U/bin/java"; do
  [ -x "$cand" ] && JAVA_BIN="$cand" && break
done
[ -z "$JAVA_BIN" ] && JAVA_BIN="$(command -v java || true)"
if [ -z "$JAVA_BIN" ]; then log "找不到 java，请设置 JAVA_HOME"; exit 1; fi
log "Java:  $JAVA_BIN"

# ---------- 6. 体检模式：报告完就退出 ----------
if [ "$MODE" = "check" ]; then
  if netstat -ano 2>/dev/null | grep -q ":${APP_PORT}.*LISTENING"; then
    PORT_STATE="已被占用（服务可能已在运行）"
  else
    PORT_STATE="空闲"
  fi
  if mysql_ok; then
    DB_STATE="OK"
    # 同上：mysql 出错时管道非零，pipefail + set -e 会静默退出，必须 || true
    ROWS_STATE="$("$MYSQL_BIN" -u"$MYSQL_USER" -p"$MYSQL_PASS" -N -B \
      -e "SELECT COUNT(*) FROM ${MYSQL_DB}.t_user" 2>/dev/null | sed 's/^/t_user 共 /;s/$/ 行/' || true)"
    [ -n "$ROWS_STATE" ] || ROWS_STATE="t_user 还不存在（应用启动时会自建）"
  else
    DB_STATE="不可用"
    ROWS_STATE="查不了（MySQL 没连上）"
  fi
  cat <<EOF

---------------- 体检结果 ----------------
项目目录 : $PROJ
Maven    : $MH
Java     : $JAVA_BIN
MySQL    : $DB_STATE
种子数据 : $ROWS_STATE
端口 $APP_PORT : $PORT_STATE
------------------------------------------
（--check 模式不会启动服务）
EOF
  exit 0
fi

# ---------- 7. 启动 ----------
log "启动后端 → http://192.168.68.24:${APP_PORT}/  (Ctrl+C 停止)"
exec "$JAVA_BIN" \
  -classpath "$CW_WIN" \
  -Dclassworlds.conf="$MH_WIN\\bin\\m2.conf" \
  -Dmaven.home="$MH_WIN" \
  -Dmaven.multiModuleProjectDirectory="$PROJ_WIN" \
  -Dfile.encoding=UTF-8 \
  org.codehaus.plexus.classworlds.launcher.Launcher \
  -B -f "$PROJ_WIN/pom.xml" -DskipTests \
  org.springframework.boot:spring-boot-maven-plugin:3.4.5:run
