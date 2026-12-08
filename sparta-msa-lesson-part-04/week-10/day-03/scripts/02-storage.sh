#!/bin/bash
# 교안 3일차 실습: 볼륨 / 바인드 마운트 / tmpfs
# 사용법: cd week-10/day-03 && ./scripts/02-storage.sh
# mysql-vol 컨테이너와 볼륨은 "볼륨 백업과 복원"(04-backup-restore.sh)의 mysqldump 와 정리 단계에서 사용하므로 남겨 둔다.
cd "$(dirname "$0")/.." || exit 1

step() { printf '\n========== %s ==========\n' "$1"; }

wait_mysql() {
    # "ready for connections" 를 기다리는 대신 실제 접속이 될 때까지 기다린다
    for _ in $(seq 1 60); do
        docker exec mysql-vol mysql -uroot -ppassword -e "SELECT 1" > /dev/null 2>&1 && return 0
        sleep 2
    done
    echo "MySQL 이 준비되지 않았습니다"; return 1
}

step "볼륨 생성 및 컨테이너에 마운트"
docker volume create my_volume
docker volume ls | grep my_volume
docker run -d --name vol_test -v my_volume:/data busybox tail -f /dev/null
docker volume inspect my_volume --format 'Mountpoint: {{.Mountpoint}}'
docker exec vol_test sh -c "echo 'Hello Volume' > /data/test.txt"
docker rm -f vol_test
# 새 컨테이너에 같은 볼륨을 마운트해 파일 확인: Hello Volume
docker run --rm -v my_volume:/data busybox cat /data/test.txt

step "MySQL 데이터를 볼륨에 저장하기"
docker run -d --name mysql-vol \
  -e MYSQL_ROOT_PASSWORD=password -e MYSQL_DATABASE=testdb \
  -v mysql_data:/var/lib/mysql \
  mysql:8.0
wait_mysql
docker exec mysql-vol mysql -uroot -ppassword testdb \
  -e "CREATE TABLE memo (id INT PRIMARY KEY, content VARCHAR(100)); INSERT INTO memo VALUES (1, '볼륨 테스트');"
# 컨테이너 삭제 후 같은 볼륨으로 다시 실행 (MYSQL_DATABASE 없이도 testdb 가 남아 있다)
docker rm -f mysql-vol
docker run -d --name mysql-vol -e MYSQL_ROOT_PASSWORD=password -v mysql_data:/var/lib/mysql mysql:8.0
wait_mysql
docker exec mysql-vol mysql -uroot -ppassword testdb -e "SELECT * FROM memo;"

step "바인드 마운트"
mkdir -p docker_data
echo "Hello Bind Mount" > docker_data/hello.txt
docker run --rm -v ./docker_data:/data busybox cat /data/hello.txt
# 컨테이너 안에서 파일 생성: 호스트에서 바로 보인다
docker run --rm -v ./docker_data:/data busybox sh -c "echo 'from container' > /data/from-container.txt"
cat docker_data/from-container.txt
# 읽기 전용(:ro) 마운트: sh: can't create /data/hello.txt: Read-only file system
docker run --rm -v ./docker_data:/data:ro busybox sh -c "echo 'x' > /data/hello.txt"
# 같은 기능을 --mount 문법으로 (호스트 경로가 없으면 오류)
docker run --rm --mount type=bind,source="$(pwd)"/docker_data,target=/data busybox ls /data

step "초기 데이터 차이: 빈 바인드 마운트(403) vs 빈 볼륨(기본 페이지 복사)"
mkdir -p "$(pwd)/empty_html"
docker run -d --name bind-html -p 8081:80 -v "$(pwd)/empty_html":/usr/share/nginx/html nginx:alpine
docker run -d --name vol-html  -p 8082:80 -v html_volume:/usr/share/nginx/html nginx:alpine
sleep 2
echo "bind mount : $(curl -s -o /dev/null -w '%{http_code}' http://localhost:8081)"
echo "volume     : $(curl -s -o /dev/null -w '%{http_code}' http://localhost:8082)"
docker rm -f bind-html vol-html
docker volume rm html_volume
rmdir "$(pwd)/empty_html"

step "tmpfs 마운트"
docker run -d --name tmpfs-test --mount type=tmpfs,destination=/app,tmpfs-size=67108864 ubuntu:24.04 sleep infinity
# 마운트 확인 (Filesystem 이 tmpfs, Size 64M)
docker exec tmpfs-test df -h /app
docker rm -f tmpfs-test

# Tmpfs 마운트 실습 (Dockerfile: week-10/day-03/Dockerfile)
docker build -t ubuntu-tmpfs .
# 교안의 docker run -it ... ubuntu-tmpfs (bash) 대신 백그라운드로 띄우고 exec 로 같은 명령을 실행한다
docker run -d --name tmpfs-test1 --mount type=tmpfs,destination=/app,tmpfs-size=67108864 ubuntu-tmpfs sleep infinity
echo "--- tmpfs (메모리)"
docker exec tmpfs-test1 bash -c 'cd /app && time dd if=/dev/zero of=tempfile bs=1M count=50 conv=fsync'
echo "--- 일반 디스크 (컨테이너 쓰기 레이어)"
docker exec tmpfs-test1 bash -c 'mkdir -p /disk && cd /disk && time dd if=/dev/zero of=tempfile bs=1M count=50 conv=fsync'

# 컨테이너를 중지했다가 다시 시작: /app(tmpfs) 은 비고, /disk(쓰기 레이어) 는 남는다
docker stop tmpfs-test1
docker start tmpfs-test1
docker exec tmpfs-test1 ls -l /app /disk
docker rm -f tmpfs-test1

# tmpfs-size 보다 큰 파일을 쓰면 No space left on device
docker run --rm --mount type=tmpfs,destination=/app,tmpfs-size=10000000 ubuntu-tmpfs \
  dd if=/dev/zero of=/app/tempfile bs=1M count=10 || echo "=> 예상한 오류: tmpfs-size 초과"
