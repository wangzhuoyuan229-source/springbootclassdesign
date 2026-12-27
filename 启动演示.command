#!/bin/bash
# 【组员一·系统集成】macOS 演示启动脚本：组装 Maven 打包的 JAR、独立 MySQL/Redis 与演示数据导入流程。
set -eu
umask 077
cd "$(dirname "$0")"
export PATH="/usr/local/mysql/bin:/opt/homebrew/bin:$PATH"
root="$HOME/Library/Application Support/SkillLoop"
mkdir -p "$root"
export DB_PORT=13387 REDIS_PORT=16387 DB_USER=root
socket="$root/mysql.sock"
fail(){ echo "启动失败：$*" >&2; exit 1; }
for tool in java mysql mysqld redis-server redis-cli; do
  command -v "$tool" >/dev/null || fail "找不到 $tool，请先安装或检查 PATH。"
done
for port in "$DB_PORT" "$REDIS_PORT" 18087; do
  if lsof -nP -iTCP:"$port" -sTCP:LISTEN >/dev/null; then
    fail "端口 $port 已被占用，请检查是否已经启动。"
  fi
done

jar=target/skillloop-1.jar
if [[ ! -f "$jar" || pom.xml -nt "$jar" || -n "$(find src/main -type f -newer "$jar" -print -quit)" ]]; then
  maven=$(command -v mvn || true)
  if [[ -z "$maven" ]]; then
    for candidate in "$HOME"/.m2/wrapper/dists/*/*/*/bin/mvn; do
      if [[ -x "$candidate" ]]; then maven=$candidate; break; fi
    done
  fi
  [[ -n "$maven" ]] || fail "需要 Maven 构建项目，请先安装 Maven。"
  echo "正在构建技能环…"
  "$maven" -Dmaven.test.skip=true clean package >"$root/build.log" 2>&1 || fail "构建失败，请查看 $root/build.log"
fi
echo "正在启动 MySQL 和 Redis… 日志目录：$root"
stop(){
  for pid in ${web:-} ${cache:-} ${mysqlpid:-}; do kill "$pid" 2>/dev/null || true; done
  wait || true
}
trap stop EXIT
trap 'exit 0' INT TERM
if [[ ! -d "$root/db" ]]; then
  openssl rand -hex 24 >"$root/key"
  mysqld --no-defaults --initialize-insecure --datadir="$root/db" >"$root/init.log" 2>&1
fi
export DB_PASSWORD="$(cat "$root/key")"
if [[ ! -f "$root/ready" ]]; then
  printf "ALTER USER 'root'@'localhost' IDENTIFIED BY '%s';\nCREATE DATABASE IF NOT EXISTS skillloop CHARACTER SET utf8mb4;\n" "$DB_PASSWORD" >"$root/bootstrap.sql"
  init="--init-file=$root/bootstrap.sql"
else
  init=
fi
# macOS ships Bash 3.2, where expanding an empty array under `set -u` is an error.
mysqld --no-defaults --datadir="$root/db" --bind-address=127.0.0.1 --socket="$socket" --port=$DB_PORT --mysqlx=OFF ${init:+"$init"} >"$root/mysql.log" 2>&1 &
mysqlpid=$!
redis-server --bind 127.0.0.1 --port $REDIS_PORT --dir "$root" --save "" >"$root/redis.log" 2>&1 &
cache=$!
sql(){ MYSQL_PWD="$DB_PASSWORD" mysql -uroot --socket="$socket" -N skillloop "$@"; }
for i in {1..40}; do
  kill -0 "$mysqlpid" "$cache" || fail "请检查 mysql.log 和 redis.log"
  if sql -e 'select 1' >/dev/null 2>&1 && [[ "$(redis-cli -p "$REDIS_PORT" ping 2>/dev/null)" == PONG ]]; then break; fi
  sleep 1
done
sql -e 'select 1' >/dev/null || fail "MySQL 未就绪，请查看 mysql.log"
[[ "$(redis-cli -p "$REDIS_PORT" ping)" == PONG ]] || fail "Redis 未就绪，请查看 redis.log"
touch "$root/ready"
echo "正在启动 Spring Boot…"
java -jar "$jar" --server.address=127.0.0.1 --server.port=18087 >"$root/app.log" 2>&1 &
web=$!
url=http://127.0.0.1:18087
deadline=$((SECONDS + 120))
until curl --noproxy '*' -fs --max-time 2 "$url/login" >/dev/null; do
  kill -0 "$web" && (( SECONDS < deadline )) || fail "应用未就绪，请查看 $root/app.log"
  sleep 1
done
if [[ ! -f "$root/seeded" ]]; then
  sql --default-character-set=utf8mb4 < demo.sql
  touch "$root/seeded"
  echo '已导入管理员 admin 和四位演示学生。'
fi
open "$url" || echo "请手动打开 $url"
echo '访问 http://127.0.0.1:18087 ，按 Ctrl+C 关闭。'
wait "$web"
