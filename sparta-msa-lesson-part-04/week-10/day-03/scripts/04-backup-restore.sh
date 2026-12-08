#!/bin/bash
# 교안 3일차 실습: 볼륨 백업 / 복원 / 마이그레이션
# 사용법: cd week-10/day-03 && ./scripts/04-backup-restore.sh
# 백업 파일 myvolume.tar 는 week-10/day-03 에 만들어진다.
cd "$(dirname "$0")/.." || exit 1

step() { printf '\n========== %s ==========\n' "$1"; }

step "1. 볼륨을 사용하는 컨테이너 실행"
docker run -d --name old-container -v myvolume:/data busybox sh -c 'echo "Hello, Docker!" > /data/test.txt'
sleep 1

step "2. 볼륨 데이터 백업"
docker run --rm --volumes-from old-container -v "$(pwd)":/backup busybox tar cvf /backup/myvolume.tar /data
ls -l myvolume.tar

step "3. 새 볼륨에 복원"
docker run --rm -v newvolume:/data -v "$(pwd)":/backup busybox tar xvf /backup/myvolume.tar -C /

step "4. 복원 확인 (Hello, Docker!)"
docker run --rm -v newvolume:/data busybox cat /data/test.txt

step "DB 는 tar 대신 DB 전용 도구로 백업 (-it 를 붙이지 않는다)"
if [ -n "$(docker ps -q --filter "name=^mysql-vol$")" ]; then
    docker exec mysql-vol mysqldump -uroot -ppassword testdb > testdb-backup.sql
    grep -c "INSERT INTO" testdb-backup.sql
else
    echo "mysql-vol 컨테이너가 없어 건너뜁니다. (먼저 ./scripts/02-storage.sh 실행)"
fi

step "볼륨을 직접 다른 컨테이너에서 마운트하기"
docker run -d --name new-container --volumes-from old-container busybox tail -f /dev/null
docker exec new-container ls /data

step "볼륨 정리"
docker rm -f old-container new-container mysql-vol
docker volume ls
docker volume rm myvolume newvolume my_volume mysql_data
# docker volume prune  : 어떤 컨테이너도 사용하지 않는 볼륨 정리 (주의: 복구 불가)
#   다른 프로젝트의 볼륨까지 지워질 수 있어 스크립트에서는 실행하지 않는다. 필요하면 직접 확인 후 실행한다.
