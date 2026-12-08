# Python 으로 Kafka 에 사용자 활동 로그 발행하기

## 방법 1. venv (Python 기본 기능)

```shell
cd week-12/day-03/python
python3 -m venv .venv
source .venv/bin/activate          # Windows: .venv\Scripts\activate
pip install -r requirements.txt

python kafka-python.py
```

## 방법 2. pipenv

```shell
cd week-12/day-03/python
pipenv install
pipenv run python kafka-python.py
```

## 확인

```shell
# Kafka 토픽에 메시지가 들어왔는지
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic user-activity --from-beginning --max-messages 3

# Logstash 를 거쳐 Elasticsearch 에 저장되었는지
curl "http://localhost:9200/_cat/indices/applog-*?v"
curl "http://localhost:9200/applog-kafka-*/_count?pretty"
```
