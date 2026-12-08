"""
Kafka 로 사용자 활동(User Activity) 로그를 발행한다.
Logstash 가 user-activity 토픽을 구독해 Elasticsearch(applog-kafka-*)에 저장한다.
"""
import json
import random
import uuid
from datetime import datetime, timezone

from kafka import KafkaProducer

TOPIC = "user-activity"

producer = KafkaProducer(
    bootstrap_servers=["localhost:9092"],   # 호스트에서 접속하는 리스너
    client_id="activity-producer",
    acks="all",                             # 브로커가 저장을 확인한 뒤 응답 (유실 방지)
    compression_type="gzip",
    key_serializer=lambda k: k.encode("utf-8"),
    value_serializer=lambda v: json.dumps(v, ensure_ascii=False).encode("utf-8"),
)

EVENT_TYPES = ["view_product", "add_to_cart", "begin_checkout", "purchase_complete", "search"]
PRODUCTS = [
    {"id": "1001", "name": "Wireless Mouse", "category": "electronics", "price": 35000},
    {"id": "1002", "name": "Keyboard", "category": "electronics", "price": 89000},
    {"id": "2001", "name": "T-shirt", "category": "clothing", "price": 19000},
]

for _ in range(20):
    user_id = f"user_{random.randint(1, 5):03d}"
    event = {
        "event_id": str(uuid.uuid4()),
        "timestamp": datetime.now(timezone.utc).isoformat(),
        "user_id": user_id,
        "session_id": f"session_{random.randint(1000, 1005)}",
        "event_type": random.choice(EVENT_TYPES),     # view_product, add_to_cart, purchase_complete ...
        "device": random.choice(["mobile", "desktop"]),
        "product": random.choice(PRODUCTS),
    }
    # key = user_id: 같은 사용자의 이벤트는 같은 파티션으로 들어가 순서가 보장된다
    producer.send(TOPIC, key=user_id, value=event)
    print("sent:", event["event_type"], event["user_id"])

producer.flush()
print("done")
