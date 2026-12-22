#!/bin/bash
set -eu
umask 077
cd "$(dirname "$0")"
export PATH="/usr/local/mysql/bin:/opt/homebrew/bin:$PATH"
root="$HOME/Library/Application Support/SkillLoop"
mkdir -p "$root"
export DB_PORT=13387 REDIS_PORT=16387 DB_USER=root
socket="$root/mysql.sock"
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
  init=(--init-file="$root/bootstrap.sql")
else
  init=()
fi
mysqld --no-defaults --datadir="$root/db" --bind-address=127.0.0.1 --socket="$socket" --port=$DB_PORT --mysqlx=OFF "${init[@]}" >"$root/mysql.log" 2>&1 &
mysqlpid=$!
redis-server --bind 127.0.0.1 --port $REDIS_PORT --dir "$root" --save "" >"$root/redis.log" 2>&1 &
cache=$!
sql(){ MYSQL_PWD="$DB_PASSWORD" mysql -uroot --socket="$socket" -N skillloop "$@"; }
for i in {1..40}; do
  kill -0 "$mysqlpid" "$cache"
  if sql -e 'select 1' >/dev/null 2>&1; then break; fi
  sleep 1
done
sql -e 'select 1' >/dev/null
touch "$root/ready"
java -jar target/skillloop-1.jar --server.address=127.0.0.1 --server.port=18087 >"$root/app.log" 2>&1 &
web=$!
until curl -sf http://127.0.0.1:18087/login >/dev/null; do kill -0 "$web"; sleep 1; done
echo '访问 http://127.0.0.1:18087 ，按 Ctrl+C 关闭。'
if [[ ! -f "$root/seeded" ]]; then
  echo '请注册“演示员”。注册成功后脚本将自动导入四位学生，使用相同的演示密码。'
  until [[ "$(sql -e "select count(*) from person where name='演示员'")" == 1 ]]; do kill -0 "$web"; sleep 2; done
  sql < demo.sql
  touch "$root/seeded"
  echo '已导入小王、小陈、小李、小张。请登录。'
fi
wait "$web"
