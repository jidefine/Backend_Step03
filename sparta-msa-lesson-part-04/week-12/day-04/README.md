# Week 12 Day 04 - User Activity 로그 설계

1일차(`week-12/day-01`)의 Elasticsearch 와 Kibana 를 그대로 사용합니다.

| 교안 | 파일 |
|---|---|
| JSON 데이터 모델 | `example-event.json` |
| user-activity 인덱스 템플릿 | `user-activity-template.json` |
| 샘플 이벤트 적재 (교안의 _bulk 데이터와 동일) | `sample-events.ndjson` |
| 환경 준비와 템플릿 등록 ~ EQL 로 순서 있는 퍼널 찾기 (템플릿 등록, 적재, strict 매핑 확인, 퍼널 집계, EQL 퍼널) | `user-activity.sh` |
| 그 밖의 분석 질문 (예시 답안) | 교안의 curl 명령 |
| 수집 파이프라인과 연결하기 | `logstash/user-activity.conf` |

## 실행

```shell
cd week-12/day-01 && docker compose up -d
cd ../day-04
./user-activity.sh
```

- `sample-events.ndjson` 은 한 사용자의 구매 여정(세션 `s1`)과 중간에 이탈한 사용자들(`s2`, `s3`)의 이벤트 7건입니다. `_id` 에 `event_id` 를 사용하므로 다시 실행해도 문서 수는 7건으로 유지됩니다.
- 적재 후 Kibana(http://localhost:5601)에서 Data View `user-activity-*` (Timestamp field: `timestamp`)를 만들고 교안 "Kibana 로 퍼널 시각화" 의 퍼널 차트를 그립니다. 시간 범위는 `2025-03-01 ~ 2025-03-31` 로 바꿉니다.

## 정리

```shell
curl -X DELETE "http://localhost:9200/user-activity-2025.03"
curl -X DELETE "http://localhost:9200/_index_template/user-activity"
```
