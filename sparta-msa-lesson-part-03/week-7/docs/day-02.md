# 2일차. **페이징 처리 및 최적화 사례 실습**

### **이번에 배울 것**

<aside>
❗ 이번 학습에서는 데이터베이스에서 효율적으로 페이징을 처리하는 방법을 배웁니다. 

OFFSET과 LIMIT의 동작 원리를 이해하고, 대규모 데이터에서 발생하는 성능 저하의 원인을 분석합니다. 특히, OFFSET이 큰 경우 성능이 저하되는 이유를 파악하고, 이를 해결하기 위한 Keyset
Pagination(커서 기반 페이징)과 인덱스를 활용한 최적화 방법을 익힙니다.

실습에서는 대량 데이터를 대상으로 OFFSET/LIMIT 방식과 Keyset Pagination 방식을 비교하여 실행 속도를 분석하고, 필요한 데이터만 가져오는 최적화된 페이징 설계 방법을 학습합니다. 이를 통해
실제 프로젝트에서 효율적인 데이터 처리를 설계하는 방법을 체득합니다.

</aside>

## **1. 페이징 처리 기본 개념**

### **1.1 페이징의 정의와 사용 목적**

- 페이징(Pagination)은 대량의 데이터를 일정한 단위로 나누어 클라이언트에게 제공하는 방법입니다. 이를 통해 사용자는 필요한 데이터만 한 번에 조회할 수 있으며, 전체 데이터를 나누어 제공함으로써 성능을
  최적화할 수 있습니다.

**페이징의 주요 목적**

1. **사용자 인터페이스(UI) 가독성 개선**:
    - 한 번에 너무 많은 데이터를 보여주면 사용자는 데이터를 탐색하기 어렵습니다.
    - 페이징은 데이터를 보기 좋은 단위로 나누어, 사용자가 정보를 더 쉽게 이해하도록 돕습니다.
2. **서버 부하 감소**:
    - 클라이언트가 필요한 데이터만 요청하도록 제한하여, 한 번의 요청으로 처리해야 할 데이터 양을 줄입니다.
    - 네트워크 대역폭 절약과 함께 데이터베이스의 부하를 최소화할 수 있습니다.
3. **데이터 처리 성능 향상**:
    - 데이터베이스는 전체 데이터를 반환하지 않고, 필요한 데이터만 쿼리하기 때문에 성능이 크게 개선됩니다.

**사용 사례**

- **전자상거래 사이트**:
    - 상품 목록을 페이지 단위로 나누어 제공.
- **소셜 미디어 플랫폼**:
    - 사용자 게시물이나 댓글을 스크롤 기반으로 페이징 처리.
- **관리자 대시보드**:
    - 대량의 유저 데이터를 페이지별로 구분하여 조회.

### **1.2 OFFSET과 LIMIT의 동작 원리**

- **OFFSET**:
    - 데이터베이스에서 결과 집합의 **시작 위치**를 지정합니다.
    - 예: `OFFSET 10`은 11번째 행부터 결과를 반환.
- **LIMIT**:
    - 결과 집합에서 반환할 **최대 행 수**를 지정합니다.
    - 예: `LIMIT 10`은 10개의 결과를 반환합니다.

**OFFSET과 LIMIT 쿼리 예제**

```sql
SELECT *
FROM products
ORDER BY id LIMIT 10
OFFSET 20;
```

- **동작 설명**:
    1. `ORDER BY id`로 데이터를 정렬.
    2. `OFFSET 20`으로 21번째 행부터 시작.
    3. `LIMIT 10`으로 10개의 데이터를 반환.

**주의사항**

- OFFSET 값이 커질수록 쿼리 성능이 저하됩니다. 이는 데이터베이스가 불필요한 데이터를 스캔하고 버리는 작업을 수행하기 때문입니다.

---

## **2. 페이징 처리의 한계**

### **2.1 OFFSET이 큰 경우 성능 저하 발생 이유**

- **문제 발생 원리**:
    - 데이터베이스는 OFFSET 위치로 바로 이동하지 못합니다. 정렬 순서대로 OFFSET만큼 행(또는 인덱스 항목)을 **실제로 읽은 뒤 버리고(Discard)**, 그다음 행부터 반환합니다.
    - OFFSET의 값이 커질수록 건너뛰어야 하는 데이터가 많아지고, 이로 인해 쿼리 처리 시간이 급격히 증가합니다.
- **예시**:

    ```sql
    SELECT *
    FROM products
    ORDER BY id
    LIMIT 10 OFFSET 100000;
    ```

    - 이 쿼리는 처음 100,000개의 데이터를 스캔하여 버린 후, 100,001번째 데이터부터 반환합니다.
    - 데이터베이스는 필요 없는 100,000개의 데이터를 읽은 후 버리므로 CPU와 I/O를 낭비하게 됩니다. 정렬에 인덱스를 쓰지 못하면 전체를 정렬하는 비용까지 더해집니다.
- **결과**:
    1. 대규모 데이터베이스에서 OFFSET 값이 커질수록 쿼리 응답 시간이 길어짐.
    2. 시스템 자원 사용량이 증가하여 데이터베이스의 다른 작업에도 영향을 미칠 수 있음.

### **2.2 데이터 양에 따른 성능 차이 분석**

- **소규모 데이터**:
    - OFFSET을 사용하는 페이징은 데이터 양이 적을 때 성능 문제가 거의 발생하지 않음.
    - 사용자가 페이지 이동을 하더라도 결과가 빠르게 반환.
- **대규모 데이터**:
    - 데이터 양이 많아질수록 OFFSET 기반의 페이징은 점점 비효율적이 됨.
    - 예를 들어, 페이지당 10건일 때 10,000번째 페이지를 요청하면 데이터베이스는 99,990개의 데이터를 스캔 후 폐기해야 하므로 성능이 급격히 저하.
- **측정 예시** (10만 건, 페이지당 10건, `ORDER BY id DESC`, MySQL 로컬 환경의 `EXPLAIN ANALYZE` 값):

  | **요청 페이지** | **OFFSET** | **결과 반환 시간(ms)** |
      | --- | --- | --- |
  | 1 | 0 | 0.02 |
  | 101 | 1,000 | 0.18 |
  | 1,001 | 10,000 | 1.65 |
  | 5,001 | 50,000 | 7.12 |
  | 10,000 | 99,990 | 13.2 |
    - PK 인덱스로 정렬하는 가장 유리한 조건에서도 OFFSET에 **비례해** 시간이 늘어납니다. 데이터가 수백만 건이 되거나, 보조 인덱스로 정렬해 행마다 테이블을 다시 읽어야 하면 차이는 훨씬 커집니다.

- **결론**:
    - 소규모 데이터베이스에서는 OFFSET 기반 페이징을 사용할 수 있지만, 대규모 데이터베이스에서는 성능 최적화가 필요합니다.
    - 이를 해결하기 위해 **Keyset Pagination** 또는 **인덱스를 활용한 최적화 전략**을 도입해야 합니다.

---

## **3. 페이징 최적화 전략**

### **3.1 Keyset Pagination (커서 기반 페이징)**

- **Keyset Pagination**은 OFFSET을 사용하지 않고, 이전 요청의 마지막 데이터 값을 기준으로 다음 데이터를 가져오는 방식입니다.
- **작동 방식**:
    - 특정 정렬 기준(Key)을 사용하여 이전 요청의 마지막 데이터를 기준으로 이후 데이터를 가져옵니다.
    - OFFSET이 필요하지 않아 불필요한 데이터 스캔을 방지.
- **장점**:
    - 대규모 데이터에서도 일정한 성능 유지.
    - 고정된 Key를 기반으로 필요한 데이터만 조회 가능.
- **단점**:
    - 정렬 기준(Key) 설정이 복잡할 수 있으며, 페이지 번호 기반 탐색이 어려움.

**SQL 예제**

```sql
-- 첫 번째 페이지 요청
SELECT id, name, price, created_at
FROM products
ORDER BY id DESC LIMIT 10;
```

- 이전 요청의 마지막 데이터인 `id`를 기준으로 다음 데이터를 가져옵니다.

```sql
-- 다음 페이지 요청
SELECT id, name, price, created_at
FROM products
WHERE id < 마지막_id값
ORDER BY id DESC LIMIT 10;
```

**활용 사례**

1. **SNS 피드**:
    - 마지막 게시물을 기준으로 이후 게시물 조회.
2. **이커머스 상품 조회**:
    - 특정 상품의 마지막 조회 시간 또는 ID를 기준으로 페이징.

### **3.2 인덱스를 활용한 페이징 성능 개선**

- 정렬 및 검색 조건에 맞는 인덱스를 설계하여 페이징 성능을 최적화합니다.
- 복합 인덱스를 활용하면 쿼리의 검색과 정렬 성능을 대폭 개선할 수 있습니다.

**복합 인덱스를 활용한 쿼리**

- 특정 `category_id`를 기준으로 최신 데이터를 가져옵니다.
- 데이터를 내림차순 정렬 후 페이징 처리합니다.

```sql
CREATE INDEX idx_category_created_at ON products (category_id, created_at);
```

```sql
SELECT id, name, price, created_at
FROM products
WHERE category_id = 100
ORDER BY created_at DESC LIMIT 10
OFFSET 0;
```

**복합 인덱스**:

- `category_id`와 `created_at`에 대한 복합 인덱스를 생성하면, 검색 조건 (`WHERE`)과 정렬 조건 (`ORDER BY`)을 인덱스가 모두 활용할 수 있습니다.
- 이를 통해 **테이블 스캔** 대신 **인덱스 범위 스캔**으로 검색 성능이 향상됩니다.

**LIMIT과 OFFSET**:

- `LIMIT`은 한 번에 가져올 데이터의 수를 제한하며, `OFFSET`은 결과의 시작 지점을 지정합니다.
- 인덱스가 있으면 정렬 비용이 사라져 앞쪽 페이지는 매우 빠릅니다. 하지만 **OFFSET만큼 인덱스를 읽고 버리는 비용은 그대로**이므로, 뒤쪽 페이지까지 빠르게 하려면 이 인덱스를 Keyset
  Pagination과 함께 사용해야 합니다. (3.4 참고)

<aside>
💡

MySQL에서는 `LIMIT 10 OFFSET 0` 또는 `LIMIT 0, 10` 순서로 작성해야 합니다. `OFFSET 0 LIMIT 10`처럼 OFFSET을 먼저 쓰면 문법 오류가 발생합니다. (
PostgreSQL은 두 순서를 모두 허용합니다.)

</aside>

### **3.3 필요한 데이터만 가져오는 최적화 기법**

**1. 불필요한 컬럼 제외**

- 조회 시 필요한 컬럼만 SELECT하여 네트워크와 메모리 사용량을 줄입니다.
- **예제**:

```sql
-- 모든 컬럼을 조회하는 비효율적인 쿼리
SELECT *
FROM products
WHERE category_id = 100
ORDER BY created_at DESC LIMIT 10
OFFSET 0;

-- 필요한 컬럼만 조회하여 최적화
SELECT id, name, price, created_at
FROM products
WHERE category_id = 100
ORDER BY created_at DESC LIMIT 10
OFFSET 0;
```

**2. 페이징 최적화의 중요성**

1. **응답 시간 감소**:
    - 불필요한 데이터 조회를 방지하고 필요한 데이터만 반환.
2. **서버 부하 감소**:
    - 적절한 인덱스와 최적화된 쿼리를 통해 리소스 사용을 최소화.
3. **사용자 경험 향상**:
    - 대규모 데이터에서도 부드럽고 빠른 페이지 전환 제공.

### **3.4 정렬 키가 중복될 때의 Keyset Pagination**

3.1의 예제는 `id`로 정렬했습니다. `id`는 값이 **절대 중복되지 않기 때문에** `WHERE id < 마지막_id` 하나로 충분했습니다. 하지만 실제 서비스의 목록은 대부분 "최신순(
`created_at DESC`)"으로 정렬하고, `created_at`은 같은 시각에 여러 행이 생길 수 있습니다.

**문제: 중복 값이 페이지 경계에 걸리면 데이터가 사라진다**

`created_at`만 기준으로 다음 페이지를 가져온다고 해봅시다.

```sql
-- 이전 페이지의 마지막 행: created_at = '2025-08-08 07:41:00', id = 43424
SELECT id, name, price, created_at
FROM products
WHERE created_at < '2025-08-08 07:41:00'
ORDER BY created_at DESC LIMIT 10;
```

| 정렬 순서 | id        | created_at              | 어느 페이지?                       |
|-------|-----------|-------------------------|-------------------------------|
| ...   | ...       | ...                     |                               |
| 10번째  | 43424     | 2025-08-08 07:41:00     | 이전 페이지의 마지막 행                 |
| 11번째  | **41547** | **2025-08-08 07:41:00** | **다음 페이지 첫 행이어야 하지만 조회되지 않음** |
| 12번째  | 77869     | 2025-08-08 07:36:00     | 다음 페이지                        |

`created_at < '07:41:00'` 조건은 **같은 시각(07:41:00)에 생성된 나머지 행(id 41547)** 까지 제외해 버립니다. 사용자는 이 상품을 어느 페이지에서도 볼 수 없습니다. 반대로
`<=`를 쓰면 이전 페이지의 행이 다음 페이지에 또 나옵니다.

**해결: 고유한 컬럼을 정렬 키에 추가한다**

정렬 기준에 고유한 `id`를 **보조 정렬 키(tie-breaker)** 로 추가하면, `(created_at, id)` 조합은 절대 중복되지 않습니다. 커서도 두 값을 함께 전달합니다.

```sql
-- 1) 정렬 순서와 같은 복합 인덱스
CREATE INDEX idx_created_at_id ON products (created_at, id);

-- 2) 다음 페이지: "created_at이 더 이전이거나, 같은 시각이면 id가 더 작은 행"
SELECT id, name, price, created_at
FROM products
WHERE created_at < '2025-08-08 07:41:00'
   OR (created_at = '2025-08-08 07:41:00' AND id < 43424)
ORDER BY created_at DESC, id DESC LIMIT 10;
```

- `ORDER BY`에도 반드시 `id DESC`를 추가해야 합니다. 정렬 순서와 커서 조건이 일치해야 누락이나 중복이 생기지 않습니다.
- 복합 인덱스 `(created_at, id)`의 순서가 `ORDER BY created_at, id`와 같으므로, MySQL은 인덱스를 거꾸로 읽어(`Backward index scan`) 정렬 없이 10건만
  읽고 멈춥니다.

| id | select_type | table    | type  | key               | rows  | Extra                                      |
|----|-------------|----------|-------|-------------------|-------|--------------------------------------------|
| 1  | SIMPLE      | products | range | idx_created_at_id | 49782 | Using index condition; Backward index scan |

`rows`는 조건에 맞는 전체 행의 추정치이고, 실제로는 `LIMIT 10`에 도달하면 바로 멈춥니다.

**⚠️ 주의: 행 생성자(Row Constructor) 비교는 MySQL에서 느릴 수 있다**

같은 조건을 더 짧게 쓸 수 있는 문법이 있습니다.

```sql
WHERE
    (created_at, id)
    <
    ('2025-08-08 07:41:00', 43424)
```

결과는 같지만, MySQL 8.0은 이 형태를 **범위(range) 스캔으로 최적화하지 못합니다.** 실행 계획의 `type`이 `index`로 바뀌고, 인덱스를 처음부터 읽으며 조건을 하나씩 검사합니다.

| 조건 형태 | type | 실행 시간
(10만 건, 약 4만 번째 행 이후 조회) |
| --- | --- | --- |
| `created_at < ? OR (created_at = ? AND id < ?)` | range | **0.20ms** |
| `(created_at, id) < (?, ?)` | index | 16.4ms |
| (비교) `LIMIT 10 OFFSET 40010` | index | 27.2ms |

그래서 MySQL에서는 조건을 `OR`로 풀어서 작성합니다. (PostgreSQL은 행 생성자 비교도 인덱스 범위 스캔으로 처리합니다.)

---

## **4. 페이징 실습**

### **4.1 대량 데이터에 OFFSET/LIMIT 적용**

**1. 목표**

- OFFSET/LIMIT 방식을 사용하여 `products` 테이블에서 페이징 실행 시간을 측정하고, 성능 한계를 확인합니다.

**2. 실습 SQL**

```sql
-- OFFSET을 사용한 페이징 쿼리
EXPLAIN ANALYZE
SELECT id, name, price, created_at
FROM products
ORDER BY id DESC
LIMIT 10 OFFSET 10000;
```

- `EXPLAIN ANALYZE`는 쿼리를 **실제로 실행**하고 단계별 실행 시간을 보여줍니다(MySQL 8.0.18 이상). 첫 줄의 `actual time=A..B`에서 `B`가 전체 실행 시간(ms)입니다.

    ```
    -> Limit/Offset: 10/10000 row(s)  (cost=... rows=10) (actual time=1.64..1.65 rows=10 loops=1)
    ```

**3. 실습 절차**

1. `products` 테이블에 10만 건의 데이터를 삽입합니다. 재귀 CTE로 1부터 100,000까지의 숫자를 만들어 한 번에 넣습니다. (MySQL 8.0 이상)

    ```sql
    SET SESSION cte_max_recursion_depth = 1000000;

    INSERT INTO products (name, description, price, stock, category_id, created_at, updated_at)
    WITH RECURSIVE seq (n) AS (SELECT 1
                               UNION ALL
                               SELECT n + 1 FROM seq WHERE n < 100000)
    SELECT CONCAT('Product ', n),
           CONCAT('Description for product ', n),
           ROUND(RAND() * 1000, 2),
           FLOOR(RAND() * 100),
           FLOOR(1 + RAND() * 1000),
           DATE_ADD('2025-01-01', INTERVAL FLOOR(RAND() * 365 * 24 * 60) MINUTE),
           DATE_ADD('2025-01-01', INTERVAL FLOOR(RAND() * 365 * 24 * 60) MINUTE)
    FROM seq;

    SELECT COUNT(*) FROM products; -- 100000 (기존 데이터가 있다면 그만큼 더 많음)
    ```

    - 재귀 깊이 기본값(1,000)을 넘기므로 `cte_max_recursion_depth`를 먼저 늘립니다.

2. OFFSET 값을 증가시키며 여러 차례 쿼리를 실행합니다:
    - OFFSET 0, 1000, 10000, 50000, 99990
3. 각 실행 시간을 기록합니다. 첫 실행은 디스크에서 데이터를 읽느라 느릴 수 있으므로, 같은 쿼리를 2~3번 실행한 뒤의 값을 기록합니다.

<aside>
💡

`INSERT ... SELECT ... FROM information_schema.tables LIMIT 100000`처럼 시스템 테이블을 행 생성기로 쓰는 예제가 자주 보이지만, 이 테이블의 행은 보통 수백 개뿐이라 **그 수만큼만 삽입됩니다.** 원하는 건수를 정확히 만들려면 재귀 CTE를 사용하세요.

</aside>

**4. 결과 분석**

- **실행 시간 증가 원인**:
    - OFFSET 값만큼의 데이터를 스캔한 후 필요한 데이터만 반환.
    - OFFSET 값이 커질수록 스캔해야 할 데이터 양이 증가합니다.
    - 예를 들어, OFFSET 10000은 처음 10,000개의 데이터를 읽고 버린 후 10,001번째 데이터부터 반환.

### **4.2 Keyset Pagination을 사용해 최적화된 페이징 구현**

**1. 목표**

- Keyset Pagination(커서 기반 페이징)을 사용하여 일정한 성능으로 페이징을 구현합니다.

**2. 실습 SQL**

```sql
-- 첫 번째 요청: 최신 데이터 가져오기
SELECT id, name, price, created_at
FROM products
ORDER BY id DESC
LIMIT 10;

-- 다음 요청: 이전 요청의 마지막 id를 기준으로 데이터 가져오기
SELECT id, name, price, created_at
FROM products
WHERE id < 99991
ORDER BY id DESC
LIMIT 10;
```

**3. 실습 절차**

1. 첫 번째 요청에서 가장 최신 데이터를 가져옵니다:

    ```sql
    SELECT id, name, price, created_at
    FROM products
    ORDER BY id DESC
    LIMIT 10;
    ```

2. 결과의 **마지막 행의 `id`** 를 확인합니다. 빈 테이블에 4.1의 10만 건을 넣었다면 첫 페이지는 id 100000 ~ 99991이므로 마지막 `id`는 `99991`입니다. (기존 데이터가 있었다면 직접 확인한 값을 사용합니다)
3. 두 번째 요청에서는 이전 요청의 마지막 `id`보다 작은 데이터를 가져옵니다:

    ```sql
    SELECT id, name, price, created_at
    FROM products
    WHERE id < 99991
    ORDER BY id DESC
    LIMIT 10;
    ```

4. 결과의 마지막 `id`를 다음 요청에 넣는 과정을 반복하며 응답 시간을 측정합니다. 뒤쪽 페이지를 바로 확인하려면 `WHERE id < 11`처럼 작은 값을 넣어 보세요.

### **4.3 성능 비교 및 실행 시간 분석**

**1. 목표**

- OFFSET/LIMIT 방식과 Keyset Pagination 방식의 성능을 비교하여, 뒤쪽 페이지로 갈수록 Keyset Pagination의 장점을 확인합니다.

**2. 실험 조건**

- **데이터셋**: 4.1에서 준비한 10만 건의 `products` 테이블
- **비교 쿼리**: 두 방식 모두 **같은 정렬 기준(`id DESC`)** 으로, **같은 위치**의 10건을 조회합니다.
    - **OFFSET/LIMIT 방식** (50,001번째 행부터):

        ```sql
        SELECT id, name, price, created_at
        FROM products
        ORDER BY id DESC
        LIMIT 10 OFFSET 50000;
        ```

    - **Keyset Pagination 방식** (같은 위치: 50,001번째 행부터):

        ```sql
        SELECT id, name, price, created_at
        FROM products
        WHERE id < 50001
        ORDER BY id DESC
        LIMIT 10;
        ```

    - 두 쿼리가 같은 행(id 50000 ~ 49991)을 반환하는지 먼저 확인한 뒤, 각각 `EXPLAIN ANALYZE`로 시간을 측정합니다. 다른 위치도 같은 방식으로 비교합니다(`OFFSET N` ↔ `WHERE id < 100001 - N`).

<aside>
⚠️

**비교할 때는 정렬 기준을 같게 맞춰야 합니다.** 예를 들어 OFFSET 쿼리는 인덱스가 없는 `created_at`으로 정렬하고 Keyset 쿼리는 `id`로 정렬하면, 측정되는 차이는 OFFSET 비용이 아니라 **정렬(filesort) 비용**입니다. 실제로 인덱스 없이 `ORDER BY created_at DESC`로 조회하면 10만 건 전체를 정렬해야 하므로 **OFFSET 0에서도 약 15ms**가 걸립니다.

</aside>

**3. 측정 결과** (10만 건, 페이지당 10건, MySQL 8.0 로컬 환경의 `EXPLAIN ANALYZE` 값. 환경에 따라 절대값은 달라집니다)

| 조회 위치 (몇 번째 행부터) | OFFSET/LIMIT | Keyset Pagination |
|---------------------|--------------|-------------------|
| 1                   | 0.02ms       | 0.04ms            |
| 1,001               | 0.18ms       | 0.04ms            |
| 10,001              | 1.65ms       | 0.04ms            |
| 50,001              | 7.12ms       | 0.04ms            |
| 99,991              | 13.2ms       | 0.01ms            |

**4. 결과 분석**

- **OFFSET/LIMIT**:
    - OFFSET 값에 **비례하여** 실행 시간이 증가합니다. 마지막 페이지는 첫 페이지보다 약 600배 느립니다.
    - PK 인덱스로 정렬하는 가장 유리한 조건에서도 이렇게 늘어나며, 데이터가 많아질수록 차이는 더 커집니다.
- **Keyset Pagination**:
    - PK 인덱스에서 커서 위치로 바로 이동해 10건만 읽으므로, 몇 번째 페이지든 일정한 응답 시간을 유지합니다.

**결론**

- **OFFSET/LIMIT** 방식은 간단하지만 대량 데이터에서는 비효율적입니다.
- **Keyset Pagination**은 일정한 성능으로 안정적인 페이징을 제공하며 대규모 데이터에 적합합니다.

---

## **5. 다중 JOIN 목록 쿼리의 실행 계획 분석과 최적화**

"목록 API가 느리다"는 문제의 대부분은 **여러 테이블을 JOIN하고, 정렬한 뒤, 일부만 잘라내는(LIMIT)** 쿼리에서 발생합니다. 이런 쿼리를 EXPLAIN으로 분석하고 단계적으로 최적화합니다.

<aside>
💡

실행 계획과 실행 시간은 아래 준비 스크립트로 만든 데이터를 MySQL 8.0 로컬 환경에서 측정한 값입니다. 데이터가 무작위로 생성되므로 `rows` 추정치와 시간은 조금씩 다를 수 있지만, **조인
순서와 `type`, `Extra`의 변화는 같게 나타납니다.**

</aside>

### **5.1 실습 환경 준비**

4장의 `products`와 구조가 다른 테이블을 사용하므로, 별도의 스키마에서 실습합니다.

**1. 테이블 구조**

```sql
CREATE DATABASE join_lab;
USE join_lab;

-- 카테고리: 대분류(parent_id = NULL)와 소분류(parent_id = 대분류 id)
CREATE TABLE categories
(
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    parent_id BIGINT,
    name      VARCHAR(100) NOT NULL
);

CREATE TABLE sellers
(
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL
);

CREATE TABLE products
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT         NOT NULL, -- 소분류 id
    seller_id   BIGINT         NOT NULL,
    name        VARCHAR(200)   NOT NULL,
    price       DECIMAL(19, 2) NOT NULL,
    created_at  DATETIME       NOT NULL
);

CREATE TABLE reviews
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT   NOT NULL,
    rating     TINYINT  NOT NULL,
    content    VARCHAR(500),
    created_at DATETIME NOT NULL
);
```

- 처음에는 **PK 외에 인덱스를 만들지 않습니다.** 외래 키 컬럼에 인덱스가 없는 상태에서 시작해, 실행 계획을 보며 하나씩 추가합니다.

**2. 벌크 데이터 삽입**

재귀 CTE로 숫자 시퀀스를 만들고, `INSERT ... SELECT`로 한 번에 넣습니다. 행을 하나씩 INSERT하는 것보다 훨씬 빠릅니다(로컬 기준 전체 약 1~2초).

```sql
SET SESSION cte_max_recursion_depth = 1000000;

-- 대분류 100개 (id 1~100)
INSERT INTO categories (parent_id, name)
WITH RECURSIVE seq (n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 100)
SELECT NULL, CONCAT('대분류 ', n)
FROM seq;

-- 소분류 1,000개 (id 101~1100), 대분류마다 10개씩
INSERT INTO categories (parent_id, name)
WITH RECURSIVE seq (n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 1000)
SELECT (n - 1) DIV 10 + 1, CONCAT('소분류 ', n)
FROM seq;

-- 판매자 1,000명
INSERT INTO sellers (name)
WITH RECURSIVE seq (n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 1000)
SELECT CONCAT('판매자 ', n)
FROM seq;

-- 상품 10만 건: 소분류와 판매자에 무작위 배정
INSERT INTO products (category_id, seller_id, name, price, created_at)
WITH RECURSIVE seq (n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 100000)
SELECT FLOOR(101 + RAND() * 1000),
       FLOOR(1 + RAND() * 1000),
       CONCAT('상품 ', n),
       ROUND(1000 + RAND() * 99000, -2),
       DATE_ADD('2025-01-01', INTERVAL FLOOR(RAND() * 365 * 24 * 60) MINUTE)
FROM seq;

-- 리뷰 50만 건: 상품당 평균 5개
INSERT INTO reviews (product_id, rating, content, created_at)
WITH RECURSIVE seq (n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 500000)
SELECT FLOOR(1 + RAND() * 100000),
       FLOOR(1 + RAND() * 5),
       CONCAT('리뷰 내용 ', n),
       DATE_ADD('2025-01-01', INTERVAL FLOOR(RAND() * 365 * 24 * 60) MINUTE)
FROM seq;

-- 옵티마이저가 최신 통계를 사용하도록 갱신
ANALYZE TABLE categories, sellers, products, reviews;

SELECT (SELECT COUNT(*) FROM categories) AS categories, -- 1100
       (SELECT COUNT(*) FROM sellers)    AS sellers,    -- 1000
       (SELECT COUNT(*) FROM products)   AS products,   -- 100000
       (SELECT COUNT(*) FROM reviews)    AS reviews; -- 500000
```

- 대량 삽입 직후에는 테이블 통계가 실제와 다를 수 있습니다. `ANALYZE TABLE`로 통계를 갱신해야 옵티마이저가 올바른 실행 계획을 세웁니다.

### **5.2 분석할 쿼리: 카테고리별 상품 목록**

"대분류 10번에 속한 상품을 최신순으로 20개, 카테고리명·판매자명·리뷰 수와 함께" 보여주는 목록 API의 쿼리입니다.

```sql
SELECT p.id,
       p.name,
       p.price,
       p.created_at,
       c.name      AS category_name,
       s.name      AS seller_name,
       COUNT(r.id) AS review_count
FROM products p
         JOIN categories c ON c.id = p.category_id
         JOIN sellers s ON s.id = p.seller_id
         LEFT JOIN reviews r ON r.product_id = p.id
WHERE c.parent_id = 10
GROUP BY p.id
ORDER BY p.created_at DESC, p.id DESC LIMIT 20;
```

- `ORDER BY`에 `p.id DESC`를 추가한 이유는 3.4와 같습니다. `created_at`이 같은 행의 순서를 고정해야 페이지 결과가 매번 같습니다.
- 대분류 10번의 소분류는 10개이고, 여기에 속한 상품은 약 1,000건(전체의 1%)입니다.

### **5.3 1단계: 실행 계획 읽기**

```sql
EXPLAIN
SELECT
...; -- 5.2의 쿼리
```

| id | select_type | table | type   | key     | ref           | rows   | Extra                                      |
|----|-------------|-------|--------|---------|---------------|--------|--------------------------------------------|
| 1  | SIMPLE      | p     | ALL    | NULL    | NULL          | 99694  | Using temporary; Using filesort            |
| 1  | SIMPLE      | s     | eq_ref | PRIMARY | p.seller_id   | 1      | NULL                                       |
| 1  | SIMPLE      | c     | eq_ref | PRIMARY | p.category_id | 1      | Using where                                |
| 1  | SIMPLE      | r     | ALL    | NULL    | NULL          | 497488 | Using where; Using join buffer (hash join) |

**여러 줄로 나온 실행 계획 읽는 법**

- `id`가 같은 줄들은 하나의 JOIN으로 묶여 있고, **위에서 아래 순서로 조인**합니다. 맨 위 테이블(`p`)이 **드라이빙 테이블**(가장 먼저 읽는 테이블)입니다.
- MySQL은 기본적으로 **Nested Loop Join**을 사용합니다. 드라이빙 테이블의 행 하나마다 아래 테이블을 찾아 붙입니다. 그래서 대략적인 비용은 **위 테이블의 rows × 아래 테이블의 rows
  **로 추정할 수 있습니다.
- `Extra`의 `Using temporary; Using filesort`가 **첫 줄에** 붙어 있으면, 조인 결과 전체를 임시 테이블에 모은 뒤 정렬한다는 뜻입니다.

**병목 찾기**

1. **`p`가 `ALL`로 드라이빙 테이블입니다.** 조건(`c.parent_id = 10`)은 `c`에 있는데, `c.parent_id`와 `p.category_id`에 인덱스가 없어서 상품 10만 건을 모두
   읽습니다.
2. **필터보다 판매자 조인(`s`)이 먼저 옵니다.** 10만 건 모두에 대해 판매자를 찾은 뒤에야 `c`에서 카테고리 조건으로 걸러냅니다.
3. **`r`이 `ALL` + `hash join`입니다.** `reviews.product_id`에 인덱스가 없어서 리뷰 50만 건 전체로 해시 테이블을 만듭니다.

**`EXPLAIN ANALYZE`로 실제 수치 확인하기**

`EXPLAIN`의 `rows`는 추정치입니다. `EXPLAIN ANALYZE`는 쿼리를 실제로 실행해서, 단계별로 **실제로 읽은 행 수(`rows`)와 반복 횟수(`loops`)** 를 보여줍니다. 트리는 *
*가장 안쪽(들여쓰기가 깊은 줄)부터** 실행됩니다.

```
-> Limit: 20 row(s)  (actual time=158..158 rows=20 loops=1)
    -> Sort: p.created_at DESC, p.id DESC ...
        -> Aggregate using temporary table  (actual time=158..158 rows=1012 loops=1)
            -> Left hash join (r.product_id = p.id)  (actual time=61.7..156 rows=5005 loops=1)
                -> Nested loop inner join  (actual time=0.173..73.7 rows=1012 loops=1)
                    -> Nested loop inner join  (actual time=0.0557..37.4 rows=100000 loops=1)
                        -> Table scan on p  (actual time=0.0488..10.9 rows=100000 loops=1)
                        -> Single-row index lookup on s using PRIMARY  (... loops=100000)
                    -> Filter: (c.parent_id = 10)  (... rows=0.0101 loops=100000)
                        -> Single-row index lookup on c using PRIMARY  (... loops=100000)
                -> Hash
                    -> Table scan on r  (actual time=0.347..34 rows=500000 loops=1)
```

- `Table scan on p ... rows=100000`, `lookup on s ... loops=100000`: 상품 10만 건을 읽고 판매자를 10만 번 찾습니다.
- `Filter: (c.parent_id = 10) ... rows=0.0101`: 그중 **1%만** 조건을 통과합니다. 99%의 작업이 버려지는 셈입니다.
- `Table scan on r ... rows=500000`: 1,012건에 붙일 리뷰를 찾으려고 50만 건을 읽습니다.
- 최종 결과는 20건인데 **전체 실행 시간은 158ms**입니다.

### **5.4 2단계: 조인·조건 컬럼에 인덱스 추가**

WHERE 조건 컬럼과 JOIN에 쓰이는 외래 키 컬럼에 인덱스를 추가합니다.

```sql
CREATE INDEX idx_categories_parent_id ON categories (parent_id);
CREATE INDEX idx_products_category_id ON products (category_id);
CREATE INDEX idx_reviews_product_id ON reviews (product_id);

ANALYZE TABLE categories, products, reviews;
```

| id | select_type | table | type   | key                      | ref         | rows | Extra                           |
|----|-------------|-------|--------|--------------------------|-------------|------|---------------------------------|
| 1  | SIMPLE      | c     | ref    | idx_categories_parent_id | const       | 10   | Using temporary; Using filesort |
| 1  | SIMPLE      | p     | ref    | idx_products_category_id | c.id        | 99   | NULL                            |
| 1  | SIMPLE      | s     | eq_ref | PRIMARY                  | p.seller_id | 1    | NULL                            |
| 1  | SIMPLE      | r     | ref    | idx_reviews_product_id   | p.id        | 4    | Using index                     |

- **드라이빙 테이블이 `c`로 바뀌었습니다.** 조건에 맞는 소분류 10개를 먼저 찾고, 각 소분류의 상품(약 100건씩)만 인덱스로 찾습니다. 옵티마이저가 인덱스를 보고 **더 적게 읽는 순서**를 스스로
  선택한 것입니다.
- `r`은 `ref` + `Using index`로, 상품마다 리뷰 인덱스만 읽어 개수를 셉니다(커버링 인덱스).
- 예상 비용: 10 × 99 × 1 × 4 ≈ 4,000행. 이전(10만 × 50만 해시 조인)과 비교할 수 없이 작습니다.

**실행 시간: 158ms → 4.79ms**

**남은 문제**

```
-> Aggregate using temporary table  (actual time=4.65..4.65 rows=1012 loops=1)
    -> Nested loop left join  (actual time=0.0413..3.2 rows=5005 loops=1)
```

화면에 필요한 것은 20건인데, **1,012건 모두에** 판매자를 조인하고 리뷰를 센 뒤 정렬해서 20건만 남깁니다. 조건에 맞는 상품이 많아질수록 이 낭비도 커집니다. 대분류 50개(
`c.parent_id <= 50`, 상품 약 5만 건)로 넓히면 **326ms**가 걸립니다.

### **5.5 3단계: 지연 조인(Deferred Join)**

**"먼저 20건을 고르고, 그 20건에만 JOIN한다"** 는 방식입니다. 정렬과 LIMIT에 필요한 최소한의 컬럼(`id`)만으로 페이지를 먼저 확정하고, 나머지 정보는 나중에 붙입니다.

```sql
SELECT p.id,
       p.name,
       p.price,
       p.created_at,
       c.name                                                     AS category_name,
       s.name                                                     AS seller_name,
       (SELECT COUNT(*) FROM reviews r WHERE r.product_id = p.id) AS review_count
FROM (
         -- ① 페이지에 들어갈 상품 id 20개만 먼저 확정
         SELECT p.id
         FROM products p
                  JOIN categories c ON c.id = p.category_id
         WHERE c.parent_id = 10
         ORDER BY p.created_at DESC, p.id DESC LIMIT 20) AS page
         -- ② 확정된 20건에만 나머지 정보를 조인
         JOIN products p
ON p.id = page.id
    JOIN categories c ON c.id = p.category_id
    JOIN sellers s ON s.id = p.seller_id
ORDER BY p.created_at DESC, p.id DESC;
```

| id | select_type        | table        | type   | key                      | ref           | rows | Extra                                        |
|----|--------------------|--------------|--------|--------------------------|---------------|------|----------------------------------------------|
| 1  | PRIMARY            | `<derived3>` | ALL    | NULL                     | NULL          | 20   | Using temporary; Using filesort              |
| 1  | PRIMARY            | p            | eq_ref | PRIMARY                  | page.id       | 1    | Using where                                  |
| 1  | PRIMARY            | c            | eq_ref | PRIMARY                  | p.category_id | 1    | NULL                                         |
| 1  | PRIMARY            | s            | eq_ref | PRIMARY                  | p.seller_id   | 1    | NULL                                         |
| 3  | DERIVED            | c            | ref    | idx_categories_parent_id | const         | 10   | Using index; Using temporary; Using filesort |
| 3  | DERIVED            | p            | ref    | idx_products_category_id | c.id          | 100  | NULL                                         |
| 2  | DEPENDENT SUBQUERY | r            | ref    | idx_reviews_product_id   | p.id          | 4    | Using index                                  |

**실행 계획 읽기**

- `id`가 다른 줄은 **별도의 쿼리 블록**입니다.
    - `id = 3, DERIVED`: FROM 절의 서브쿼리(①)입니다. 먼저 실행되어 `<derived3>`라는 임시 결과(20행)를 만듭니다.
    - `id = 1, PRIMARY`: 바깥 쿼리(②)입니다. `<derived3>`의 **20행만** 드라이빙해서 `p`, `c`, `s`를 PK로(`eq_ref`) 붙입니다.
    - `id = 2, DEPENDENT SUBQUERY`: SELECT 절의 리뷰 수 서브쿼리입니다. 바깥 행마다(20번) 실행됩니다.
- 판매자 조인과 리뷰 집계가 1,012번에서 **20번**으로 줄었습니다.
- 리뷰 수를 `LEFT JOIN + GROUP BY` 대신 **스칼라 서브쿼리**로 바꿨습니다. 20건에 대해서만 세면 되므로 `GROUP BY`와 그에 따른 임시 테이블이 필요 없습니다.

**실행 시간**

| 조건                              | 2단계 (인덱스만) | 3단계 (지연 조인) |
|---------------------------------|------------|-------------|
| `c.parent_id = 10` (상품 약 1천 건)  | 4.86ms     | **1.11ms**  |
| `c.parent_id <= 50` (상품 약 5만 건) | 326ms      | **24.1ms**  |

두 쿼리의 결과는 **완전히 같습니다.** 쿼리 구조만 바꿔서 조건 범위가 넓을 때 약 13배 빨라졌습니다.

### **5.6 4단계: 커버링 인덱스로 서브쿼리 마무리**

①의 서브쿼리는 `p.id`를 고르기 위해 `p.created_at`으로 정렬합니다. 그런데 `idx_products_category_id`에는 `created_at`이 없어서, 1,012건마다 *
*테이블에서 `created_at`을 다시 읽어야** 합니다(`Extra`가 `NULL`).

정렬 컬럼까지 포함한 복합 인덱스를 만들면, 서브쿼리가 **테이블을 전혀 읽지 않고 인덱스만으로** 처리됩니다.

```sql
CREATE INDEX idx_products_category_created ON products (category_id, created_at);
```

| id | select_type | table | type | key                           | ref  | rows | Extra           |
|----|-------------|-------|------|-------------------------------|------|------|-----------------|
| 3  | DERIVED     | p     | ref  | idx_products_category_created | c.id | 101  | **Using index** |

- InnoDB의 보조 인덱스에는 **PK(`id`)가 자동으로 포함**됩니다. 그래서 `(category_id, created_at)` 인덱스만으로 `category_id` 조건, `created_at` 정렬,
  `id` 반환이 모두 가능합니다.
- `EXPLAIN ANALYZE`에서도 `Covering index lookup on p using idx_products_category_created`로 표시됩니다.

**실행 시간**

| 조건                  | 3단계 (지연 조인) | 4단계 (+ 커버링 인덱스) |
|---------------------|-------------|-----------------|
| `c.parent_id = 10`  | 1.11ms      | **0.41ms**      |
| `c.parent_id <= 50` | 24.1ms      | **20.8ms**      |

<aside>
💡

`idx_products_category_created (category_id, created_at)`는 `category_id`로 시작하므로, 기존
`idx_products_category_id (category_id)`의 역할을 모두 대신할 수 있습니다(인덱스의 왼쪽 접두사 규칙). 사용하지 않는 인덱스는 INSERT·UPDATE 비용만 늘리므로 삭제하는 것이
좋습니다.

```sql
DROP INDEX idx_products_category_id ON products;
```

</aside>
### **5.7 최적화 결과 정리**

| 단계 | 핵심 변경        | 실행 계획의 변화                       | `parent_id = 10` | `parent_id <= 50` |
|----|--------------|---------------------------------|------------------|-------------------|
| 1  | (기준)         | `p` ALL 드라이빙, `r` ALL 해시 조인     | 158ms            | -                 |
| 2  | 조건·조인 컬럼 인덱스 | 드라이빙 `c`로 변경, 전부 `ref`/`eq_ref` | 4.79ms           | 326ms             |
| 3  | 지연 조인        | 조인·집계 대상 1,012건 → 20건           | 1.11ms           | 24.1ms            |
| 4  | 커버링 인덱스      | 서브쿼리 `Using index`              | **0.41ms**       | **20.8ms**        |

**다중 JOIN 쿼리 점검 순서**

1. `EXPLAIN`의 **첫 줄(드라이빙 테이블)** 이 조건으로 가장 많이 걸러지는 테이블인지 확인합니다.
2. `type`이 `ALL`인 테이블과 `Using join buffer (hash join)`이 있는지 찾습니다. 대부분 조인·조건 컬럼의 인덱스 누락입니다.
3. `EXPLAIN ANALYZE`에서 **`loops`와 `rows`가 큰 단계**를 찾습니다. 최종 결과 수에 비해 크게 많은 행을 처리하고 있다면 낭비입니다.
4. JOIN + GROUP BY + ORDER BY + LIMIT 조합이면 **지연 조인**으로 페이지를 먼저 확정할 수 있는지 검토합니다.
5. 페이지를 고르는 서브쿼리가 `Using index`(커버링)가 되도록 **조건 컬럼 + 정렬 컬럼** 순서의 복합 인덱스를 검토합니다.