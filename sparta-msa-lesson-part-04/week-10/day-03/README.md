# Week 10 Day 03 - 네트워크 · 볼륨 · 보안

교안 3일차 실습의 명령을 순서대로 스크립트로 묶었습니다. 교안의 `docker exec -it` 는 스크립트에서 실행할 수 있도록 `-it` 없이 실행합니다.

```bash
cd week-10/day-03
./scripts/01-network.sh          # 네트워크 (기본 bridge, 커스텀 bridge, host, none)
./scripts/02-storage.sh          # 볼륨 / 바인드 마운트 / tmpfs (mysql-vol 은 백업 단계에서 쓰므로 남겨 둠)
./scripts/03-security.sh         # 보안 옵션 / 리소스 제한
./scripts/04-backup-restore.sh   # 볼륨 백업 / 복원 / mysqldump, 볼륨 정리
```

| 파일 | 교안 | 확인할 결과 |
|---|---|---|
| `scripts/01-network.sh` | 기본 bridge에서 통신 확인 | `ping: bad address 'svc2'`, IP 로는 통신 |
| | 커스텀 bridge 네트워크로 이름 통신 | 이름으로 ping 성공, `nslookup` 의 `Server: 127.0.0.11`, 다른 네트워크는 100% packet loss, `network connect` 후 통신 |
| | Host와 None 네트워크 실행 | `200` / `Network unreachable`, `bad address 'google.com'` |
| `compose-network/docker-compose.yml` | Compose와 네트워크 | `app` 은 `web`, `db` 모두 ping 성공, `web` 에서 `db` 는 `bad address` |
| `scripts/02-storage.sh` | 볼륨에 데이터 남기기 | 컨테이너를 지워도 `Hello Volume`, MySQL 재생성 후에도 `볼륨 테스트` 행 유지 |
| | 바인드 마운트로 호스트와 파일 공유 | 컨테이너에서 만든 `docker_data/from-container.txt` 가 호스트에 보임, `:ro` 는 `Read-only file system` |
| | 볼륨과 바인드 마운트 비교 (초기 데이터) | 빈 바인드 마운트 403, 빈 볼륨 200 |
| | tmpfs 쓰기 속도와 데이터 유실 확인 (`Dockerfile`) | `df` 에 `tmpfs 64M`, tmpfs 의 `dd` 가 디스크보다 빠름, 재시작 후 `/app` 은 비고 `/disk` 는 남음, 크기 초과 시 `No space left on device` |
| `scripts/03-security.sh` | 보안 옵션 적용하기 | `Permission denied`, `Operation not permitted`, `CapEff: 0000000000000000`, `Read-only file system`, `MEM LIMIT 256MiB`, `OOMKilled true`, `secure-nginx 200` |
| `scripts/04-backup-restore.sh` | 볼륨 백업과 복원 | `myvolume.tar` 생성, 새 볼륨에서 `Hello, Docker!`, `testdb-backup.sql` 생성 |

Compose 네트워크 예제

```bash
cd week-10/day-03/compose-network
docker compose up -d
docker compose exec app ping -c 1 db     # 성공 (backend)
docker compose exec app ping -c 1 web    # 성공 (frontend)
docker compose exec web ping -c 1 db     # ping: bad address 'db' (frontend 에서는 backend 접근 불가)
docker compose down
```

- overlay(Swarm 클러스터 필요), macvlan(Linux 서버의 물리 인터페이스 필요)은 `01-network.sh` 에 명령만 주석으로 남겼습니다.
- `docker volume prune` 은 이 실습과 무관한 볼륨까지 지울 수 있어 스크립트에서 실행하지 않습니다. 실습 볼륨은 `docker volume rm` 으로 이름을 지정해 지웁니다.
- 스크립트는 8080, 8081, 8082 포트를 사용합니다.
