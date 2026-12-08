#!/bin/bash
# 교안 3일차 실습: Docker 네트워크 (bridge / 커스텀 bridge / host / none)
# 사용법: cd week-10/day-03 && ./scripts/01-network.sh
# 교안의 docker exec -it 는 스크립트에서 실행할 수 있도록 -it 없이 실행한다.
cd "$(dirname "$0")/.." || exit 1

step() { printf '\n========== %s ==========\n' "$1"; }

step "기본 bridge 네트워크: 이름으로는 통신 불가"
# 현재 Docker 네트워크 확인 (bridge, host, none 은 Docker 가 기본으로 만들어 둔 네트워크)
docker network ls
# sleep infinity : 컨테이너 안에서 끝나지 않는 프로세스를 실행해 컨테이너를 계속 살려 둠
docker run -d --name svc1 --network bridge busybox sleep infinity
docker run -d --name svc2 --network bridge busybox sleep infinity
docker exec svc1 ping -c 3 svc2                       # ping: bad address 'svc2'

# svc2 의 IP 주소 확인 후 IP 로 ping: 통신된다
SVC2_IP=$(docker inspect -f '{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}' svc2)
echo "svc2 IP = $SVC2_IP"
docker exec svc1 ping -c 3 "$SVC2_IP"

step "커스텀 bridge 네트워크: 이름으로 통신 (내장 DNS 127.0.0.11)"
docker network create my-network
docker run -d --name svc3 --network my-network busybox sleep infinity
docker run -d --name svc4 --network my-network busybox sleep infinity
docker exec svc3 ping -c 3 svc4
docker exec svc3 nslookup svc4                        # Server: 127.0.0.11
docker network inspect my-network --format '{{range .Containers}}{{.Name}} {{.IPv4Address}}{{"\n"}}{{end}}'

step "네트워크가 다르면 격리된다"
SVC4_IP=$(docker inspect -f '{{(index .NetworkSettings.Networks "my-network").IPAddress}}' svc4)
echo "svc4 IP = $SVC4_IP"
docker exec svc1 ping -c 2 -W 1 "$SVC4_IP" || echo "=> 응답 없음 (서로 다른 네트워크)"
# svc1 을 my-network 에도 연결하면 통신 가능 (컨테이너는 여러 네트워크에 동시에 연결될 수 있다)
docker network connect my-network svc1
docker exec svc1 ping -c 2 svc4

step "host 네트워크"
docker run -d --name host-nginx --network host nginx
sleep 2
# 컨테이너 안에서 localhost:80 으로 nginx 확인 (host 모드이므로 컨테이너의 localhost = 호스트)
docker exec host-nginx curl -s -o /dev/null -w "%{http_code}\n" http://localhost

step "none 네트워크: lo 만 있고 외부 통신 불가"
docker run --rm --network none --name no-net-container alpine:3.20 sh -c '
  ip addr
  ping -c 2 8.8.8.8
  ping -c 2 google.com
  exit 0'

# overlay : docker swarm init 후 docker network create -d overlay my-overlay (Swarm 클러스터 필요)
# macvlan : Linux 서버의 물리 인터페이스가 필요하다. (예시)
#   docker network create -d macvlan --subnet=192.168.1.0/24 --gateway=192.168.1.1 -o parent=eth0 my-macvlan

step "네트워크 실습 정리"
docker rm -f svc1 svc2 svc3 svc4 host-nginx
docker network rm my-network
