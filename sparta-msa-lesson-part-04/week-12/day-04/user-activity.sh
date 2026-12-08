#!/bin/bash
# 교안 4일차 실습: user-activity 인덱스 템플릿(strict 매핑) 등록, 샘플 이벤트 적재, strict 매핑 확인, 퍼널 집계, EQL 퍼널
# 사용법: cd week-12/day-04 && ./user-activity.sh   (1일차 week-12/day-01 의 Elasticsearch 가 실행 중이어야 함)
cd "$(dirname "$0")" || exit 1
ES=${ES:-http://localhost:9200}

step() { printf '\n========== %s ==========\n' "$1"; }

step "환경 준비와 템플릿 등록: 실습 환경 확인 (status 가 green 또는 yellow 이면 준비 완료)"
curl -s "$ES/_cluster/health?pretty"

# 처음부터 다시 할 때: 인덱스를 지우고 템플릿부터 다시 적용 (와일드카드 삭제는 막혀 있으므로 이름을 정확히)
curl -s -X DELETE "$ES/user-activity-2025.03" > /dev/null

step "환경 준비와 템플릿 등록: 인덱스 템플릿 등록 (user-activity-template.json)"
curl -s -X PUT "$ES/_index_template/user-activity" -H 'Content-Type: application/json' \
  --data-binary @user-activity-template.json; echo

step "샘플 이벤트 적재 (sample-events.ndjson, _id = event_id)"
# 한 사용자의 구매 여정(s1)과 중간에 이탈한 사용자들(s2, s3)의 이벤트 7건
curl -s -X POST "$ES/user-activity-2025.03/_bulk?refresh=true" -H 'Content-Type: application/x-ndjson' \
  --data-binary @sample-events.ndjson | python3 -c "import sys,json; r=json.load(sys.stdin); print('errors:', r['errors'], '/ items:', len(r['items']))"
curl -s "$ES/user-activity-*/_count?pretty"    # "count" : 7

step "JSON 데이터 모델의 예시 JSON 도 템플릿으로 그대로 저장된다 (example-event.json)"
curl -s -X POST "$ES/user-activity-2025.03/_doc/a1b2c3d4-5678-9012-3456-abcdef123456?refresh=true" \
  -H 'Content-Type: application/json' --data-binary @example-event.json; echo

step "strict 매핑: 약속하지 않은 필드(coupon) 는 strict_dynamic_mapping_exception"
curl -s -X POST "$ES/user-activity-2025.03/_doc/e99" -H 'Content-Type: application/json' -d'
{"event_id":"e99","event_type":"view_product","timestamp":"2025-03-03T13:00:00Z","coupon":"WELCOME10"}'; echo

step "strict 매핑: 숫자 필드에 문자열은 document_parsing_exception"
curl -s -X POST "$ES/user-activity-2025.03/_doc/e98" -H 'Content-Type: application/json' -d'
{"event_id":"e98","event_type":"purchase","timestamp":"2025-03-03T13:00:00Z","amount":"7만원"}'; echo

# JSON 데이터 모델 예시 이벤트는 퍼널 결과(퍼널 집계, Kibana 퍼널 차트)를 바꾸지 않도록 지운다
curl -s -X DELETE "$ES/user-activity-2025.03/_doc/a1b2c3d4-5678-9012-3456-abcdef123456?refresh=true" > /dev/null

step "퍼널 집계: 단계별 고유 사용자 수"
curl -s -X GET "$ES/user-activity-*/_search" -H 'Content-Type: application/json' -d'
{
  "size": 0,
  "aggs": {
    "funnel": {
      "filters": {
        "filters": {
          "1_view_product":   { "term": { "event_type": "view_product" } },
          "2_add_to_cart":    { "term": { "event_type": "add_to_cart" } },
          "3_begin_checkout": { "term": { "event_type": "begin_checkout" } },
          "4_purchase":       { "term": { "event_type": "purchase" } }
        }
      },
      "aggs": {
        "users": { "cardinality": { "field": "user_id" } }
      }
    }
  }
}' | python3 -c "
import sys, json
b = json.load(sys.stdin)['aggregations']['funnel']['buckets']
top = b['1_view_product']['users']['value']
for k, v in b.items():
    n = v['users']['value']; print(f'{k:<17} users {n}   ({round(n * 100 / top):>3}%)')"
# 1_view_product users 3 (100%) / 2_add_to_cart 2 (67%) / 3_begin_checkout 1 (33%) / 4_purchase 1 (33%)

step "EQL 로 순서 있는 퍼널 찾기: EQL sequence"
curl -s -X GET "$ES/user-activity-*/_eql/search?filter_path=hits.total,hits.sequences.join_keys&pretty" -H 'Content-Type: application/json' -d'
{
  "timestamp_field": "timestamp",
  "event_category_field": "event_type",
  "query": "sequence by session_id with maxspan=30m [ view_product where true ] [ add_to_cart where true ] [ purchase where true ]"
}'
# "total" : { "value" : 1 }, "sequences" : [ { "join_keys" : [ "s1" ] } ]

echo
echo "=> Kibana(http://localhost:5601) 에서 Data View user-activity-* (Timestamp field: timestamp) 를 만들고 교안 \"Kibana 로 퍼널 시각화\" 를 진행합니다."
