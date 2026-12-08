#!/bin/bash
# generate_sales_data.sh — sales 인덱스용 가짜 데이터 1만 건 생성

OUTPUT="sales_bulk.json"
COUNT=10000

# 제품 카탈로그 (제품명, 카테고리, 가격대 최소~최대)
PRODUCTS=(
  "Laptop|electronics|800|3000"
  "Smartphone|electronics|400|1500"
  "Tablet|electronics|300|1200"
  "Monitor|electronics|150|800"
  "Keyboard|accessories|20|200"
  "Mouse|accessories|10|150"
  "Headphones|accessories|30|500"
  "Camera|electronics|200|2500"
  "Watch|accessories|50|800"
  "Speaker|accessories|40|600"
  "Desk|furniture|100|800"
  "Chair|furniture|80|600"
  "Sofa|furniture|300|2000"
  "T-shirt|clothing|10|50"
  "Jeans|clothing|30|150"
  "Shoes|clothing|40|300"
  "Jacket|clothing|50|400"
  "Book|media|10|80"
  "Headphone|accessories|20|400"
  "Charger|accessories|10|80"
)

REGIONS=("Seoul" "Busan" "Daegu" "Incheon" "Gwangju" "Daejeon" "Ulsan" "Sejong")

# 시작·종료 날짜 (epoch seconds)
START_DATE=$(date -d "2025-01-01" +%s 2>/dev/null || date -j -f "%Y-%m-%d" "2025-01-01" +%s)
END_DATE=$(date +%s)
DATE_RANGE=$((END_DATE - START_DATE))

> "$OUTPUT"  # 파일 비우기

echo "Generating $COUNT documents..."

for ((i=1; i<=COUNT; i++)); do
  # 무작위 제품 선택
  PRODUCT_LINE="${PRODUCTS[RANDOM % ${#PRODUCTS[@]}]}"
  IFS='|' read -r PRODUCT CATEGORY MIN_PRICE MAX_PRICE <<< "$PRODUCT_LINE"

  # 가격 (min~max 사이 랜덤)
  PRICE_RANGE=$((MAX_PRICE - MIN_PRICE))
  PRICE=$((MIN_PRICE + RANDOM % PRICE_RANGE))

  # 수량 1~20
  QUANTITY=$((1 + RANDOM % 20))

  # 무작위 날짜
  RANDOM_OFFSET=$((RANDOM * RANDOM % DATE_RANGE))
  RANDOM_DATE=$((START_DATE + RANDOM_OFFSET))
  DATE=$(date -d "@$RANDOM_DATE" +"%Y-%m-%d" 2>/dev/null || date -r "$RANDOM_DATE" +"%Y-%m-%d")

  # 무작위 지역, 고객
  REGION="${REGIONS[RANDOM % ${#REGIONS[@]}]}"
  CUSTOMER_ID="user_$((1000 + RANDOM % 5000))"

  # 간단한 description
  DESC="$PRODUCT is a high-quality $CATEGORY item, perfect for everyday use"

  # bulk 형식 (한 줄: action, 다음 줄: source)
  echo "{\"index\":{\"_id\":\"$i\"}}" >> "$OUTPUT"
  echo "{\"date\":\"$DATE\",\"product\":\"$PRODUCT\",\"category\":\"$CATEGORY\",\"description\":\"$DESC\",\"price\":$PRICE,\"quantity\":$QUANTITY,\"customer_id\":\"$CUSTOMER_ID\",\"region\":\"$REGION\"}" >> "$OUTPUT"

  # 진행률 표시 (1000건마다)
  if (( i % 1000 == 0 )); then
    echo "  $i / $COUNT done..."
  fi
done

# bulk API 끝에 빈 줄 필수
echo "" >> "$OUTPUT"

echo "✓ $OUTPUT created ($(wc -l < $OUTPUT) lines, $(du -h $OUTPUT | cut -f1))"