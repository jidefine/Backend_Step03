# 이미지 최적화 실습 (교안 2일차 "Docker 이미지 최적화")

| 파일 | 교안 | 확인할 것 |
|---|---|---|
| `Dockerfile.layers` | 레이어가 만들어지는 방식 | `docker history` 에 `RUN`, `COPY` 는 크기가 있는 레이어로, `WORKDIR`, `CMD` 는 크기가 거의 0 인 줄로 보인다 |
| `Dockerfile.bad` | 같은 레이어 안에서 정리하기 (나쁜 예) | `RUN` 3줄이 레이어 3개가 되고, `rm -rf` 레이어는 크기가 거의 0 이고 apt 캐시는 아래 레이어에 그대로 남는다 |
| `Dockerfile.good` | 같은 레이어 안에서 정리하기 (좋은 예) | `RUN` 1줄, 같은 curl 설치인데 이미지가 더 작다 (검증 환경: bad 253MB / good 113MB) |

```bash
cd week-10/day-02/layer-optimization

# 레이어 구조 확인
docker build -f Dockerfile.layers -t layer-demo .
docker history layer-demo
docker run --rm layer-demo          # Hello Layer!

# 나쁜 예 / 좋은 예 크기 비교
docker build -f Dockerfile.bad  -t layer-bad .
docker build -f Dockerfile.good -t layer-good .
docker images | grep -E "layer-(bad|good)"
docker history layer-bad
docker history layer-good

# 정리
docker rmi layer-demo layer-bad layer-good
```
