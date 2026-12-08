# Week 11 - Kubernetes

| 일차 | 주제 | 실습 코드 |
|---|---|---|
| Day 01 | **Kubernetes 아키텍처와 Minikube**<br>컨테이너 오케스트레이션, 선언적 관리, Kubernetes 아키텍처(컨트롤 플레인·워커 노드), Minikube 와 kubectl 명령 구조, YAML 매니페스트, 문제 진단 순서, **실습: Minikube 설치와 kubectl 로 첫 리소스 배포하기** | [`day-01`](day-01) |
| Day 02 | **Pod 와 Deployment**<br>Pod 구조와 생명주기, Deployment·ReplicaSet, 라벨·셀렉터, 네임스페이스, **실습: Pod·Deployment 배포와 자동 복구·롤백** | [`day-02`](day-02) |
| Day 03 | **Service·Ingress 와 무중단 배포**<br>Service 타입과 DNS, Ingress·Ingress Controller, Probe(liveness·readiness·startup), 롤링 업데이트와 preStop, **실습: Service·Ingress 로 앱 공개하고 무중단 배포하기** | [`day-03`](day-03) |
| Day 04 | **볼륨과 StatefulSet**<br>볼륨(emptyDir·hostPath·NFS), PV·PVC, 반환 정책, 정적·동적 프로비저닝, Terminating 과 Finalizer, StatefulSet, **실습: 볼륨·PV/PVC·StatefulSet 으로 데이터 유지하기** | [`day-04`](day-04) |

## 사전 준비

- Docker Desktop (Minikube Docker 드라이버용)
- `minikube`, `kubectl` (설치 방법은 Day 01 실습의 "Minikube 설치")
- 실습 이미지는 amd64 / arm64(Apple Silicon) 모두에서 동작하는 이미지로 구성되어 있습니다.
  (예외: 참고용 `day-04/volume/volume-nfsserver.yaml` 의 `arisu1000/nfs-server` 는 amd64 전용이며 파일 주석에 표시해 두었습니다)
