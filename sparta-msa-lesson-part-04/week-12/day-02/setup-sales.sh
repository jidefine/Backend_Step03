#!/bin/bash
# sales 인덱스를 정적 매핑으로 만들고 샘플 주문 데이터 1만 건을 적재한다.
# 사용법: ./setup-sales.sh   (day-01 의 docker compose 로 Elasticsearch 가 실행 중이어야 함)

ES=${ES:-http://localhost:9200}
DIR=$(cd "$(dirname "$0")" && pwd)
DATA="$DIR/sales_bulk.json"

echo "1) 기존 sales 인덱스 삭제 (없으면 404 무시)"
curl -s -X DELETE "$ES/sales" > /dev/null

echo "2) 정적 매핑으로 sales 인덱스 생성"
curl -s -X PUT "$ES/sales" -H 'Content-Type: application/json' --data-binary "@$DIR/sales-mapping.json"; echo

echo "3) _bulk 로 1만 건 적재"
curl -s -X POST "$ES/sales/_bulk?refresh=true" -H 'Content-Type: application/x-ndjson' \
  --data-binary "@$DATA" | python3 -c "import sys,json; r=json.load(sys.stdin); print('errors:', r['errors'], '/ items:', len(r['items']))"

echo "4) 문서 수 확인"
curl -s "$ES/sales/_count?pretty"
