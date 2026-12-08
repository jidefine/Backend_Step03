# Week 10 Day 04 - 로그 · 디스크 · 리소스 모니터링

교안 4일차 실습 파일입니다.

```bash
cd week-10/day-04
chmod +x *.sh scripts/*.sh
```

| 파일 | 교안 | 확인할 결과 |
|---|---|---|
| `scripts/01-log-streams.sh` | 로그 드라이버와 로그 파일, 로그 스트림 확인하기 | `json-file`, stderr 10줄, `docker logs \| grep stderr` 는 0줄 / `2>&1` 후 10줄, `-f` 를 멈춰도 컨테이너는 running, `docker exec` 출력은 로그에 없고 `/proc/1/fd/1` 로 쓴 줄만 남음 |
| `scripts/02-log-rotation.sh` | 로그 로테이션 적용하기 | `{"max-file":"3","max-size":"10m"}`, 작은 로테이션 예제는 2,000줄 중 끝부분만 남음 |
| `daemon.json` | 로그 로테이션 (모든 컨테이너에 기본값으로 적용하기) | Docker Desktop **Settings > Docker Engine** 또는 Linux `/etc/docker/daemon.json` 에 붙여 넣는 예시 |
| `docker-compose.yml` | 로그 로테이션 (교안의 `--log-opt` 설정을 Compose 로 옮긴 참고 예시) | `app`(spring-docker:1.0.1), `log-generator`(YAML 앵커) 모두 `max-size 10m / max-file 3` |
| `scripts/03-docker-stats.sh` | 리소스 사용량과 이벤트 확인하기 | `MEM USAGE / LIMIT ... / 256MiB`, 재시작 시 `kill stop die start restart` |
| `monitor-logs.sh`, `Dockerfile`, `generate-logs.sh` | 로그 모니터링 스크립트 ~ 로그 모니터링 실행 | 100줄을 넘는 순간 `is normal` → `Warning` |
| `advanced-monitor-logs.sh` | 확장편 로그 모니터링 | 화면에 Warning, `container_logs.txt` 에 Warning 과 Backup saved 가 **한 번만** 기록, 컨테이너 중지 후 `is not running!` |
| `monitor-disk-usage.sh`, `generate-data.sh` | 디스크 모니터링 스크립트, 디스크 모니터링 실행 (기본) | `disk-test-1` SIZE 가 약 1.05GB 로 증가 |
| `advanced-disk-monitor.sh` | 디스크 모니터링 실행 (고급) | `disk_usage_log.txt` 에 사용률, 컨테이너 / 볼륨 크기 기록. 임계값을 넘으면 상위 5개 컨테이너와 정리 명령 안내 |
| `container-disk-monitor.sh` | 디스크 모니터링 실행 (컨테이너별) | 컨테이너별 큰 디렉터리 (`disk-test-1` 은 `/tmp` 약 1GB) |

- `docker-compose.yml` 의 `app` 은 2일차에서 만든 `spring-docker:1.0.1` 이미지가 있어야 실행됩니다. (`week-10/day-02/ExamplePart4/scripts/semver-tags.sh`)
- Docker Desktop 은 Docker VM 디스크가 커서 `advanced-disk-monitor.sh 10 10` 으로도 경고가 나지 않을 수 있습니다. 경고 출력을 보려면 `./advanced-disk-monitor.sh 1 10` 처럼 현재 사용률보다 낮게 줍니다.
- 실행 결과 파일(`container_logs.txt`, `disk_usage_log.txt`, `*_logs_*.txt`)은 `.gitignore` 에 등록되어 있습니다.
