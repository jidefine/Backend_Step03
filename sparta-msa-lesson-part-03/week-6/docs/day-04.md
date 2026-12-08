# 4일차. **DB 락 메커니즘 이해와 실습**

### **이번에 배울 것**

<aside>
❗ 이번 학습에서는 데이터베이스 락의 개념과 이를 활용해 데이터 충돌을 방지하는 방법을 배웁니다. 

비관적 락(Pessimistic Lock)은 데이터를 선점해 충돌을 방지하는 방식이며, 낙관적 락(Optimistic Lock)은 충돌이 발생했을 때 버전 검사를 통해 문제를 해결합니다. 두 방식의 차이와 활용
사례를 살펴보고, Shared Lock과 Exclusive Lock, 테이블 레벨 락과 행(Row) 레벨 락의 특징을 통해 락의 다양한 종류를 이해합니다.

또한, 비관적 락을 활용한 재고 관리와 낙관적 락을 이용한 데이터 충돌 방지 실습을 통해 락을 효과적으로 적용하는 방법을 익힙니다.

</aside>

## **1. 락(Lock) 개념과 중요성**

### **1.1 락(Lock)의 개념**

락(Lock)은 데이터베이스에서 동시 실행되는 트랜잭션 간의 충돌을 방지하고, 데이터 정합성을 보장하기 위해 특정 자원(테이블, 행 등)에 대한 접근을 제어하는 메커니즘입니다.

- **기본 원리**: 트랜잭션이 데이터에 접근할 때 락을 걸어 다른 트랜잭션이 동일 데이터에 동시에 접근하지 못하도록 제한합니다. 이를 통해 데이터 손상이나 무결성 문제가 발생하는 것을 방지합니다.
- **필요성**: 데이터베이스는 다수의 사용자나 프로세스가 동시에 접근하는 환경에서 운영되므로, 특정 데이터에 대한 잘못된 읽기(Read)나 쓰기(Write)를 방지하기 위해 락이 필요합니다.

**예시**

여러 사용자가 동시에 상품을 주문하는 상황을 가정해봅시다.

- 사용자 A가 상품의 재고를 확인하고 감소시키는 트랜잭션을 실행하는 동안, 사용자 B가 같은 상품에 대한 접근을 시도하면 데이터 정합성이 깨질 수 있습니다.
- 이때 락을 걸어 사용자 A의 작업이 완료될 때까지 사용자 B가 해당 데이터에 접근하지 못하게 하면 데이터 충돌을 방지할 수 있습니다.

### **1.2 락의 중요성**

**1. 동시성 제어**

락은 여러 트랜잭션이 동시에 실행될 때 데이터의 일관성과 정확성을 보장합니다.

- **예시**: 한 트랜잭션이 데이터를 수정하는 동안 다른 트랜잭션이 동일 데이터를 읽거나 수정하지 못하도록 제한함으로써 데이터 손상을 방지합니다.

**2. 데이터 정합성 유지**

락을 통해 충돌 상황에서도 데이터가 항상 일관된 상태를 유지할 수 있습니다.

- **예시**: 은행 계좌 이체 시, 송금 계좌에서 금액이 감소하고 수신 계좌에서 금액이 증가하는 작업이 동시에 발생해야 하며, 락을 사용하면 두 작업이 안전하게 처리될 수 있습니다.

**3. 시스템 안정성 보장**

락은 트랜잭션의 원자성을 보장하여 작업 도중 발생할 수 있는 오류를 최소화합니다.

- **예시**: 트랜잭션 도중 시스템 오류가 발생하더라도 락을 통해 잘못된 상태로 데이터가 저장되지 않도록 보호합니다.

<aside>
💡

**1. S-Lock (Shared Lock, 공유 락)**

S-Lock은 데이터를 **읽을 때(Read)** 사용하는 락입니다.

- **특징:** 여러 트랜잭션이 동시에 한 데이터에 대해 S-Lock을 획득할 수 있습니다. 즉, "내가 읽는 동안 너도 읽는 건 괜찮아"라는 논리입니다.
- **제한:** 하지만 S-Lock이 걸려 있는 동안 다른 트랜잭션이 해당 데이터를 수정(Update/Delete)할 수는 없습니다.

**2. X-Lock (Exclusive Lock, 배타적 락)**

X-Lock은 데이터를 **쓸 때(Write)** 사용하는 락입니다.

- **특징:** 특정 트랜잭션이 X-Lock을 획득하면, 해당 트랜잭션이 끝날 때까지 다른 트랜잭션은 이 데이터에 접근(읽기/쓰기 모두)할 수 없습니다.
- **제한:** "내가 고치는 동안 아무도 건드리지 마"라는 독점적인 권한을 가집니다.

### [락 사이의 호환성]

| **구분**          | **S-Lock (요청)** | **X-Lock (요청)** |
|-----------------|-----------------|-----------------|
| **S-Lock (보유)** | 허용 (O)          | 차단 (X)          |
| **X-Lock (보유)** | 차단 (X)          | 차단 (X)          |

</aside>

### **1.3 MySQL Lock과 InnoDB Lock의 구분**

지금까지 본 S-Lock, X-Lock은 사실 **InnoDB 스토리지 엔진**이 제공하는 락입니다. 그런데 MySQL에는 스토리지 엔진과 무관하게 **서버 레벨**에서 동작하는 락도 따로 존재합니다. 이 둘을 구분하지 못하면, 운영 중에 "왜 DDL이 멈췄는지", "왜 특정 쿼리가 하염없이 대기하는지"를 엉뚱한 곳(행 락)에서 찾느라 시간을 낭비하게 됩니다.

**1. MySQL 서버 레벨 락 (스토리지 엔진과 무관하게 동작)**

- **글로벌 락 (Global Lock)**
    - `FLUSH TABLES WITH READ LOCK`으로 설정하며, 서버 전체 테이블을 읽기 전용 상태로 만듭니다. 모든 테이블의 쓰기(INSERT/UPDATE/DELETE)와 DDL이 차단됩니다.
    - **사용 사례**: `mysqldump` 같은 논리 백업 도중 데이터가 변경되어 백업 파일의 정합성이 깨지는 것을 막기 위해 사용됩니다.
    - **주의**: 영향 범위가 서버 전체이므로, 운영 중인 서비스에서는 매우 신중하게 사용해야 합니다.
- **테이블 락 (Table Lock)**
    - `LOCK TABLES products READ/WRITE`로 특정 테이블 단위에 거는 락입니다.
    - 행 단위 락을 지원하지 않는 스토리지 엔진(예: MyISAM)에서는 기본적인 동시성 제어 수단이지만, InnoDB에서는 명시적으로 요청하지 않는 한 거의 사용하지 않습니다.
- **메타데이터 락 (Metadata Lock, MDL)**
    - 테이블의 **구조(스키마)**를 보호하는 락으로, `ALTER TABLE` 같은 DDL이 진행되는 동안 다른 트랜잭션이 테이블 구조를 바꾸거나, 반대로 DDL이 진행 중인 테이블에 DML이 수행되는 것을 막습니다.
    - **실무 함정**: 트랜잭션이 커밋되지 않은 채 오래 열려 있으면, 그 트랜잭션이 조회한 테이블의 MDL이 계속 유지됩니다. 이 상태에서 다른 세션이 같은 테이블에 `ALTER TABLE`을 시도하면 DDL이 대기 상태(`SHOW PROCESSLIST`의 `Waiting for table metadata lock`)에 빠지고, 그 뒤로 들어오는 모든 쿼리까지 줄줄이 대기하게 됩니다.

**2. InnoDB 스토리지 엔진 레벨 락 (트랜잭션의 행 단위 동시성 제어)**

S-Lock, X-Lock은 InnoDB가 **행(Row) 단위**로 제공하는 락이며, InnoDB는 여기에 더해 Phantom Read를 막기 위한 락을 추가로 사용합니다.

| **락 종류**                 | **설명**                                                                                     |
|--------------------------|----------------------------------------------------------------------------------------------|
| **레코드 락 (Record Lock)**  | 인덱스에 존재하는 **특정 행 하나**에 거는 락. 일반적인 `UPDATE`, `DELETE`, `SELECT ... FOR UPDATE`에서 사용됩니다.         |
| **갭 락 (Gap Lock)**       | 레코드와 레코드 **사이의 간격(Gap)**에 거는 락. 그 간격에 새로운 행이 `INSERT`되는 것을 막아 Phantom Read를 방지합니다.          |
| **넥스트 키 락 (Next-Key Lock)** | **레코드 락 + 바로 앞 갭 락**을 합친 형태. `REPEATABLE READ` 격리 수준에서 InnoDB가 기본으로 사용하는 락입니다.              |
| **인텐션 락 (Intention Lock)** | 트랜잭션이 테이블 내 일부 행에 S-Lock/X-Lock을 걸 것이라고 **미리 선언**하는 테이블 수준의 락(IS, IX). 행 락과 테이블 락의 충돌 여부를 빠르게 판단하기 위한 보조 장치입니다. |

**3. 왜 구분해서 알아야 하는가?**

- **영향 범위가 다릅니다.** 서버 레벨 락(글로벌 락, 테이블 락, MDL)은 스토리지 엔진과 무관하게 걸리며 **테이블 전체 또는 서버 전체**에 영향을 줍니다. 반면 InnoDB 레벨 락은 트랜잭션 안에서 **행 단위**로 걸리므로 영향 범위가 훨씬 좁습니다.
- **원인 분석 방법이 달라집니다.** `SHOW PROCESSLIST`나 `SHOW ENGINE INNODB STATUS`로 대기(Lock Wait) 상황을 확인할 때, 대기 원인이 **메타데이터 락**인지 **InnoDB 레코드/갭 락**인지에 따라 해결 방법이 완전히 다릅니다. 전자는 오래 열려 있는 트랜잭션을 찾아 종료해야 하고, 후자는 트랜잭션 내 쿼리 순서나 인덱스 설계를 점검해야 합니다.
- **실무 예시**: 배포 중 운영 테이블에 컬럼을 추가(`ALTER TABLE`)하는 작업이 멈춰 있다면, 이는 S-Lock/X-Lock 같은 InnoDB 행 락 때문이 아니라 어딘가에 **커밋되지 않은 트랜잭션이 해당 테이블의 메타데이터 락을 선점**하고 있기 때문일 가능성이 높습니다.

### **1.4 Lost Update**

Lost Update(업데이트 손실)는 두 개 이상의 트랜잭션이 동일한 데이터를 동시에 업데이트하는 과정에서, 한 트랜잭션의 변경 내용이 다른 트랜잭션의 변경 내용에 의해 덮어씌워져 사라지는 문제를 말합니다. 이는
데이터 무결성과 일관성을 크게 저해할 수 있습니다.

**예시**

- 트랜잭션 A와 트랜잭션 B가 동시에 재고 수량을 각각 5와 3으로 감소시키려고 합니다.
- 트랜잭션 A가 5를 감소시킨 후, 아직 커밋하기 전에 트랜잭션 B가 3을 감소시키고 커밋합니다.
- 이후 트랜잭션 A가 커밋하면 트랜잭션 B의 변경이 유실되고 최종 재고 수량이 5만 감소된 값으로 기록됩니다.

```sql
트랜잭션 A: START TRANSACTION;
트랜잭션 A:
UPDATE products
SET stock = stock - 5
WHERE id = 1;

트랜잭션 B: START TRANSACTION;
트랜잭션 B:
UPDATE products
SET stock = stock - 3
WHERE id = 1;
트랜잭션 B:
COMMIT; -- 트랜잭션 B가 먼저 커밋

트랜잭션 A:
COMMIT; -- 트랜잭션 A가 마지막으로 커밋, 트랜잭션 B의 변경이 유실됨
```

**재현 시나리오**

1. **트랜잭션 A와 트랜잭션 B가 동일 데이터를 업데이트 시도.**
    - 트랜잭션 A는 재고 수량을 5 감소시키고, 트랜잭션 B는 재고 수량을 3 감소시키려 합니다.
2. **트랜잭션 B가 먼저 커밋.**
    - 트랜잭션 B가 3 감소시킨 값을 커밋합니다.
3. **트랜잭션 A가 나중에 커밋.**
    - 트랜잭션 A가 커밋하면서, 트랜잭션 B의 변경 내용이 사라지고 최종 재고는 트랜잭션 A의 결과만 반영됩니다.

**실행 단계**

```sql
SET GLOBAL TRANSACTION ISOLATION LEVEL READ COMMITTED;
```

1. **트랜잭션 A: 데이터 업데이트**

    ```sql
    -- 트랜잭션 A
    START TRANSACTION;
    UPDATE products SET stock = stock - 5 WHERE id = 1; -- 아직 커밋하지 않음
    ```

2. **트랜잭션 B: 동일 데이터 업데이트 및 커밋**

    ```sql
    -- 트랜잭션 B
    START TRANSACTION;
    UPDATE products SET stock = stock - 3 WHERE id = 1; -- 먼저 커밋
    COMMIT;
    ```

3. **트랜잭션 A: 나중에 커밋**

    ```sql
    -- 트랜잭션 A
    COMMIT;
    ```

**결과 확인**

- 초기 `stock` 값이 20이었다고 가정하면:
    1. 트랜잭션 B가 먼저 커밋하여 재고가 `20 - 3 = 17`로 변경됩니다.
    2. 트랜잭션 A가 나중에 커밋하면서 재고가 `20 - 5 = 15`로 덮어씌워집니다.
    3. 결과적으로 트랜잭션 B의 변경 내용은 유실되고, 최종 `stock` 값은 15로 기록됩니다.

**해결 방법**

Lost Update 문제를 방지하려면 트랜잭션 간의 동시성을 제어해야 합니다. 주로 **낙관적 잠금**(Optimistic Locking) 또는 **비관적 잠금**(Pessimistic Locking)을 통해
해결할 수 있습니다.

1. **비관적 잠금(Pessimistic Locking)**

- 데이터를 업데이트하기 전에 해당 행을 잠금(Lock) 처리하여 다른 트랜잭션이 접근하지 못하도록 합니다.

```sql
-- 트랜잭션 A
START TRANSACTION;
SELECT stock
FROM products
WHERE id = 1 FOR UPDATE; -- 행 잠금
UPDATE products
SET stock = stock - 5
WHERE id = 1;
COMMIT;
```

2. **낙관적 잠금(Optimistic Locking)**

- 데이터에 `version` 필드를 추가하고, 업데이트 시 조건으로 사용합니다.
- 트랜잭션이 변경한 데이터가 다른 트랜잭션에 의해 변경되었는지 확인하고, 충돌 시 롤백 처리합니다.

```sql
-- 데이터에 version 필드 추가 가정
-- 트랜잭션 A
START TRANSACTION;
UPDATE products
SET stock   = stock - 5,
    version = version + 1
WHERE id = 1
  AND version = 1; -- 현재 version 조건으로 충돌 확인
COMMIT;
```

Lost Update는 트랜잭션이 동일한 데이터를 동시에 업데이트하면서 발생하는 충돌로, 이를 방지하려면 적절한 동시성 제어 기법을 적용해야 합니다. **비관적 잠금**은 충돌을 예방하고, **낙관적 잠금**은
충돌을 감지 및 처리하는 데 유용합니다.

---

## **2. 비관적 락과 낙관적 락 비교**

### **2.1 비관적 락(Pessimistic Lock)**

비관적 락은 **데이터에 접근하기 전에 해당 자원을 선점하여 다른 트랜잭션이 접근하지 못하도록 차단하는 방식**입니다. 데이터를 보호하는 데 초점을 맞추며, 충돌 가능성이 높은 환경에서 주로 사용됩니다.

- 락을 통해 데이터에 대한 읽기/쓰기를 제한하여 동시성 문제를 예방합니다.
- 트랜잭션이 종료될 때까지 다른 트랜잭션은 해당 데이터에 접근할 수 없습니다.

**특징**

1. **안정성**
    - 데이터 손상 가능성이 높은 경우에 적합하며, 데이터를 보호하는 데 강력한 효과가 있습니다.
2. **구현 방식**
    - `SELECT ... FOR UPDATE`를 사용하여 데이터를 읽으면서 동시에 락을 걸어 수정이 완료될 때까지 접근을 차단합니다.
3. **단점**
    - 충돌 가능성이 낮은 환경에서는 불필요한 락으로 인해 성능 저하를 초래할 수 있습니다.
    - 데드락(Deadlock) 발생 위험이 있으며, 이는 서로 다른 트랜잭션이 상대방의 락 해제를 기다리며 교착 상태에 빠지는 상황입니다.

### **2.2 예제 : 비관적 락을 활용한 재고 관리**

**사용 시나리오**

비관적 락은 여러 사용자가 동시에 동일한 데이터를 수정하려고 시도할 때 데이터 정합성을 유지하는 데 적합합니다.

특히, 상품 재고를 관리하는 상황에서 여러 사용자가 동시에 상품을 주문하면, 비관적 락을 활용하여 재고 부족 문제를 방지할 수 있습니다.

**동작 원리**

- 데이터 수정 전에 `SELECT ... FOR UPDATE` 구문을 사용하여 데이터에 락을 걸어 다른 트랜잭션이 접근하지 못하도록 차단합니다.
- 락이 해제될 때까지 다른 트랜잭션은 대기하거나 실패합니다.

**예제: 재고 감소 시나리오**

1. 사용자가 상품을 주문하면 트랜잭션이 시작됩니다.
2. `SELECT ... FOR UPDATE`를 사용해 상품의 재고 정보를 읽고 락을 겁니다.
3. 재고를 감소시킨 후 트랜잭션을 커밋합니다.
4. 다른 트랜잭션은 락이 해제될 때까지 대기합니다.

```sql
-- 트랜잭션 A: 재고 감소 처리
START TRANSACTION;
SELECT stock
FROM products
WHERE id = 101 FOR UPDATE; -- 해당 행에 Exclusive Lock 적용
UPDATE products
SET stock = stock - 1
WHERE id = 101;
COMMIT;

-- 트랜잭션 B: 재고 접근 시도
START TRANSACTION;
SELECT stock
FROM products
WHERE id = 101 FOR UPDATE; -- 트랜잭션 A가 커밋될 때까지 대기
UPDATE products
SET stock = stock - 1
WHERE id = 101;
COMMIT;

```

**장점**

- 데이터 정합성을 강력히 보장하며, 충돌 상황에서도 안정적으로 작동합니다.

**단점**

- 다른 트랜잭션이 락 해제를 기다려야 하므로 대기 시간이 발생합니다.
- 충돌 가능성이 낮은 환경에서는 불필요한 자원 점유로 성능 저하를 초래할 수 있습니다.

### **2.3 낙관적 락(Optimistic Lock)**

낙관적 락은 데이터에 락을 걸지 않고 트랜잭션을 수행한 뒤, 충돌 여부를 확인하여 필요한 경우 작업을 다시 수행하는 방식입니다. 충돌이 드물다고 가정하는 환경에서 효율적으로 작동합니다.

- 데이터를 읽을 때는 락을 사용하지 않으며, 데이터를 수정할 때 버전 번호를 통해 충돌 여부를 판단합니다.
- 충돌 발생 시, 트랜잭션은 롤백되고 작업을 다시 시도해야 합니다.

**특징**

1. **효율성**
    - 자원을 점유하지 않으므로 성능이 뛰어나며, 충돌 가능성이 낮은 환경에서 유용합니다.
2. **구현 방식**
    - 데이터 테이블에 `version` 컬럼을 추가하고, 데이터 수정 시 현재 버전 값과 일치하는지 확인합니다.
    - 버전 값이 변경되었으면 충돌이 발생한 것으로 간주하고 작업을 롤백합니다.
3. **단점**
    - 충돌이 빈번한 환경에서는 재시도가 반복되어 오히려 성능 저하가 발생할 수 있습니다.

### **2.4 예제 : 낙관적 락을 활용한 데이터 충돌 해결**

**사용 시나리오**

낙관적 락은 데이터 수정 빈도가 낮고, 충돌 가능성이 적은 환경에서 주로 사용됩니다.

여러 사용자가 동시에 데이터를 수정하려고 해도 락을 걸지 않고 작업을 진행하며, 충돌 발생 시 버전 정보를 활용해 충돌을 감지하고 해결합니다.

**동작 원리**

1. 데이터를 읽을 때는 락을 사용하지 않습니다.
2. 데이터를 수정하기 전에 `version` 컬럼 값을 확인합니다.
3. 현재 `version` 값이 읽었던 값과 동일하면 업데이트를 수행하고, `version` 값을 증가시킵니다.
4. `version` 값이 다르면 충돌로 간주하고 작업을 롤백합니다.

**예제: 버전 컬럼을 활용한 충돌 해결**

1. **테이블에 버전 컬럼 추가**

   버전 번호를 관리하기 위해 테이블에 `version` 컬럼을 추가합니다.

    ```sql
    ALTER TABLE products ADD COLUMN version INT DEFAULT 0;
    ```

2. **트랜잭션 A: 데이터 수정**
    - 트랜잭션 A가 데이터를 읽고 `version` 값을 확인한 후 수정합니다.
    - 업데이트 시 `version` 값이 일치하면 수정에 성공하고, `version` 값을 증가시킵니다.

    ```sql
    START TRANSACTION;
    SELECT stock, version FROM products WHERE id = 101; -- stock: 10, version: 0
    
    UPDATE products 
    SET stock = stock - 1, version = version + 1 
    WHERE id = 101 AND version = 0;
    
    COMMIT;
    ```

3. **트랜잭션 B: 동일 데이터 수정 시도**
    - 트랜잭션 B가 동일 데이터를 수정하려 하지만, `version` 값이 변경되어 충돌이 발생합니다.
    - 작업은 롤백되고, 트랜잭션 B는 다시 데이터를 읽고 작업을 재시도해야 합니다.

    ```sql
    START TRANSACTION;
    SELECT stock, version FROM products WHERE id = 101; -- stock: 9, version: 0
    
    UPDATE products 
    SET stock = stock - 1, version = version + 1 
    WHERE id = 101 AND version = 0; -- 실패
    
    ROLLBACK;
    ```

**장점**

- 자원을 점유하지 않으므로 성능이 우수하며, 충돌 가능성이 낮은 환경에서 효율적입니다.

**단점**

- 충돌 발생 시 작업을 재시도해야 하므로 빈번한 충돌 환경에서는 오히려 성능이 저하될 수 있습니다.

| **구분**    | **비관적 락 (Pessimistic Lock)** | **낙관적 락 (Optimistic Lock)** |
|-----------|------------------------------|-----------------------------|
| **개념**    | 데이터를 선점하여 다른 트랜잭션의 접근을 차단    | 충돌 가능성을 가정하며 작업 후 충돌 여부를 판단 |
| **적용 환경** | 충돌 가능성이 높은 환경                | 충돌 가능성이 낮은 환경               |
| **장점**    | 데이터 손상을 방지하며 안정성이 높음         | 자원 점유 시간이 적고 성능이 뛰어남        |
| **단점**    | 데드락 위험과 성능 저하 발생 가능          | 충돌 발생 시 작업 재시도로 인해 성능 저하 가능 |
| **구현 방식** | `SELECT ... FOR UPDATE` 사용   | 버전 컬럼을 활용하여 충돌 여부 판단        |

비관적 락은 데이터 안정성이 중요한 환경에서, 낙관적 락은 충돌 가능성이 낮고 성능이 중요한 환경에서 적합하게 사용할 수 있습니다.

---

## **4. JPA에서의 락 종류와 사용 방법**

Spring Data JPA 또는 일반 JPA에서는 **비관적 락**과 **낙관적 락**을 지원하며, 두 가지 락의 종류는 데이터 정합성을 보장하기 위해 상황에 따라 다르게 사용됩니다.

### **4.1 비관적 락 (Pessimistic Lock)**

- **비관적 락**은 데이터를 수정할 때 **다른 트랜잭션이 동시에 해당 데이터에 접근하는 것을 막기 위해** 데이터베이스 수준에서 락을 겁니다.
- 주로 **동시성 충돌 가능성이 높은 환경**에서 사용합니다.

**비관적 락의 종류**

| **락 종류**                        | **설명**                                                                        | **SQL 문**            |
|---------------------------------|-------------------------------------------------------------------------------|----------------------|
| **PESSIMISTIC_READ**            | 다른 트랜잭션이 읽기는 허용하지만 **수정은 허용하지 않음**. `SELECT ... LOCK IN SHARE MODE`와 유사       | `LOCK IN SHARE MODE` |
| **PESSIMISTIC_WRITE**           | 읽기와 쓰기 모두 차단하여 **다른 트랜잭션이 해당 데이터에 접근하지 못하도록 막음**. `SELECT ... FOR UPDATE`와 유사 | `FOR UPDATE`         |
| **PESSIMISTIC_FORCE_INCREMENT** | 버전 필드를 강제로 증가시켜 **낙관적 락과 유사하게 버전 충돌을 유도**. 주로 버전 충돌 확인에 사용됨.                  | (DB에 따라 다름)          |

**비관적 락 사용 방법**

**예제: `PESSIMISTIC_WRITE` 사용**

```java
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findFirstByName(String name);
}
```

**설명**:

- `@Lock(LockModeType.PESSIMISTIC_WRITE)`는 **데이터를 읽는 순간에 다른 트랜잭션이 해당 데이터를 수정하거나 읽지 못하도록 락을 겁니다**.
- 이 설정은 내부적으로 **`SELECT ... FOR UPDATE`** 쿼리를 생성합니다.

### **4.2 낙관적 락 (Optimistic Lock)**

- **낙관적 락**은 데이터 충돌 가능성이 낮은 환경에서 사용되며, **버전 번호를 이용해 충돌을 감지**합니다.
- 트랜잭션이 데이터를 수정하기 전까지는 다른 트랜잭션의 접근을 제한하지 않습니다.
- 주로 **읽기 작업이 많고 쓰기 작업이 적은 시스템**에서 사용됩니다.

**낙관적 락의 종류**

| **락 종류**                       | **설명**                                                                  |
|--------------------------------|-------------------------------------------------------------------------|
| **OPTIMISTIC**                 | 트랜잭션이 커밋될 때 버전 필드를 확인하여 충돌 여부를 검사함. **기본적인 낙관적 락 방식**                   |
| **OPTIMISTIC_FORCE_INCREMENT** | 트랜잭션 시작 시 버전 필드를 강제로 증가시켜 이후 발생하는 모든 충돌을 감지함. 주로 **데이터 갱신 시 명시적 충돌** 확인 |
| **READ**                       | 데이터를 읽을 때 버전을 검사하여 충돌을 방지하는 읽기 전용 락 (낙관적 읽기 락)                          |

**낙관적 락 사용 방법**

**1. 엔티티에 `@Version` 필드 추가**

- JPA는 **`@Version` 필드를 이용해 버전을 관리**하며, 이 필드가 있어야 낙관적 락이 작동합니다.

```java
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private Integer stock;

    @Version  // 버전 필드 추가
    private Integer version;
}

```

**2. 낙관적 락 설정 (`@Lock`)**

```java
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Lock(LockModeType.OPTIMISTIC)
    Optional<Product> findFirstByNameOrderById(String name);

}
```

### **4.3 비관적 락 vs 낙관적 락 비교**

| **구분**       | **비관적 락 (Pessimistic Lock)**                      | **낙관적 락 (Optimistic Lock)**                     |
|--------------|---------------------------------------------------|-------------------------------------------------|
| **충돌 방지 방식** | **데이터베이스 수준에서 즉시 락을 걸어 충돌을 방지**                   | **버전 필드를 통해 충돌을 감지하고, 충돌 발생 시 예외를 던짐**          |
| **동시성 성능**   | **동시성 성능이 낮을 수 있음** (특히 트랜잭션이 길어질 경우)             | **동시성 성능이 더 우수** (충돌 발생 가능성이 낮은 환경에 적합)         |
| **사용 상황**    | **동시에 데이터를 수정하는 경우가 잦은 환경에서 사용**                  | **읽기 작업이 많고 쓰기 작업이 적은 환경에서 사용**                 |
| **예외 처리**    | 트랜잭션이 대기할 수 있음 (다른 트랜잭션이 락을 해제할 때까지 기다림)          | 버전 충돌 시 `OptimisticLockException`이 발생하며 재시도가 필요 |
| **주요 예제**    | **재고 관리, 은행 계좌 트랜잭션**                             | **상품 구매 시 재고 확인, 다수의 유저가 동시에 문서를 편집하는 경우**      |
| **SQL 쿼리**   | `SELECT ... FOR UPDATE`, `LOCK IN SHARE MODE`와 유사 | 내부적으로 **버전 필드에 대한 비교 연산**이 포함된 업데이트 쿼리 발생       |

### **4.4 비관적 락과 낙관적 락 선택 기준**

| **상황**                                 | **권장 락**            | **설명**                                        |
|----------------------------------------|---------------------|-----------------------------------------------|
| 동시에 다수의 트랜잭션이 데이터를 수정하는 경우             | 비관적 락 (Pessimistic) | 데이터 충돌 가능성이 높기 때문에 즉시 락을 걸어 충돌 방지             |
| 데이터 읽기 작업이 많고 쓰기 작업이 적은 경우             | 낙관적 락 (Optimistic)  | 충돌 가능성이 낮기 때문에 성능을 유지하면서 버전 관리를 통해 데이터 정합성 보장 |
| 트랜잭션 시간이 짧고 충돌 가능성이 거의 없는 경우           | 낙관적 락 (Optimistic)  | 충돌 가능성이 적기 때문에 굳이 락을 걸지 않아도 효율적으로 처리 가능       |
| 충돌 시 무조건 충돌을 피해야 하는 중요한 데이터 (예: 은행 계좌) | 비관적 락 (Pessimistic) | 무조건 데이터 충돌을 피해야 하기 때문에 즉각적인 데이터베이스 락이 필요함     |

- **비관적 락**: 즉시 데이터베이스에서 락을 걸어 다른 트랜잭션의 접근을 차단함으로써 충돌을 방지.
- **낙관적 락**: 데이터 수정 시점에 버전 필드를 비교하여 충돌을 감지하고, 충돌 발생 시 예외를 던져 재시도할 수 있도록 함.

**상황에 따라 적절한 락을 선택하여 성능과 데이터 정합성을 모두 만족하는 설계를 하는 것이 중요합니다.** 🚀

---

## **5. 실습 (Spring Boot)**

### **5.1 비관적 락 실습: SELECT ... FOR UPDATE**

비관적 락을 사용하여 동일한 데이터를 동시에 수정하려는 트랜잭션을 차단하고, 데이터 정합성을 유지합니다.

**실습 내용**

- 트랜잭션 A에서 `SELECT ... FOR UPDATE` 구문을 사용하여 특정 데이터에 락을 겁니다.
- 락이 걸린 동안 다른 트랜잭션은 해당 데이터에 접근할 수 없습니다.

**ProductRepository에서** `SELECT ... FOR UPDATE` **사용**

```java
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findFirstByName(String name);

}

```

**ProductService**

```java

@Service
@RequiredArgsConstructor
public class ProductLockService {

    private final ProductRepository productRepository;

    @Transactional
    public void updateStockWithPessimisticLock(Long productId, Integer quantity) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

        if (product.getStock() < quantity) {
            throw new DomainException(DomainExceptionCode.OUT_OF_STOCK_PRODUCT);
        }

        product.setStock(product.getStock() - quantity);
        productRepository.save(product);
    }
}
```

**ProductController**

```java

@PatchMapping("/{productId}/decrease")
public ApiResponse<Void> decreaseStock(@PathVariable Long productId,
                                       @RequestBody ProductDecreaseStockRequest request) {
    productLockService.updateStockWithPessimisticLock(productId, request.getDecreaseStock());
    return ApiResponse.ok();
}
```

```jsx
@ToString
@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public

class ProductDecreaseStockRequest {

    Integer
    decreaseStock;

}
```

**ProductPessimisticLockTest**

```java

@SpringBootTest
class ProductLockServiceTest {

    private static final Logger log = LoggerFactory.getLogger(ProductLockServiceTest.class);

    @Autowired
    private ProductLockService productLockService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    public void updateStockWithPessimisticLock() throws InterruptedException {
        //given
        Long productId = 1L;
        int threadCount = 2;

        Product firstProduct = productRepository.findById(productId).orElseThrow();

        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        //when
        for (int i = 0; i < threadCount; i++) {
            executorService.submit(() -> {
                try {
                    productLockService.updateStockWithPessimisticLock(productId, 1);
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();  // 모든 스레드가 작업을 마칠 때까지 대기

        //then
        Product product = productRepository.findById(productId).orElseThrow();
        Assertions.assertThat(product.getStock()).isEqualTo(firstProduct.getStock() - 2);
    }
```

1. **트랜잭션 A: 데이터 조회 및 수정**
    - 트랜잭션 A에서 데이터를 `SELECT ... FOR UPDATE`로 락 걸고 수정합니다.
2. **트랜잭션 B: 동일 데이터 접근 시도**
    - 트랜잭션 A가 커밋하기 전까지 트랜잭션 B는 대기 상태에 놓입니다.
    - 트랜잭션 A가 작업을 완료하고 커밋하면 트랜잭션 B가 실행됩니다.

### **5.2 낙관적 락 실습: 버전 컬럼 활용**

낙관적 락을 사용하여 충돌 발생 시 버전 검사를 통해 데이터를 안전하게 수정하고, 재시도를 통해 충돌을 해결합니다.

**실습 내용**

**테이블 구조 변경**

- 낙관적 락을 구현하기 위해 `version` 컬럼을 추가합니다.

```sql
ALTER TABLE product
    ADD COLUMN version INT DEFAULT 0;
```

**Product 엔티티에 버전 필드 추가**

```java
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private Integer stock;

    @Version  // 낙관적 락을 위한 버전 관리
    private Integer version;
}

```

**ProductOptimisticLockService**

```java

@Transactional
public void updateStockWithOptimisticLock(Long productId, int quantity) {
    Product product = productRepository.findByIdOrderById(productId)
            .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

    if (product.getStock() < quantity) {
        throw new DomainException(DomainExceptionCode.OUT_OF_STOCK_PRODUCT);
    }

    product.setStock(product.getStock() - quantity);
    productRepository.save(product);
}
```

**ProductOptimisticLockTest**

```java

@Test
public void updateStockWithOptimisticLock() throws InterruptedException {
    //given
    Long productId = 1L;
    int threadCount = 2;

    //테스트 시작 전의 초기 상태를 별도로 저장
    Product initialProduct = productRepository.findById(productId).orElseThrow();
    int initialStock = initialProduct.getStock();

    ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
    CountDownLatch latch = new CountDownLatch(threadCount);

    for (int i = 0; i < threadCount; i++) {
        executorService.submit(() -> {
            try {
                //Product의 name 대신 id를 넘겨주는 것이 더 명확합니다.
                productLockService.updateStockWithOptimisticLock(productId, 1);
            } catch (Exception e) {
                // OptimisticLockException 예외가 발생하여 하나의 스레드는 실패할 것으로 예상
                log.info("예상된 충돌 발생: " + e.getMessage());
            } finally {
                latch.countDown();
            }
        });
    }

    latch.await();

    // 새로운 트랜잭션에서 최종 결과를 조회
    Integer finalStock = transactionTemplate.execute(status -> {
        Product productAfterUpdate = productRepository.findById(productId).orElseThrow();
        return productAfterUpdate.getStock();
    });

    // then
    // 하나의 트랜잭션만 성공했으므로 재고는 1만 감소해야 함
    Assertions.assertThat(finalStock).isEqualTo(initialStock - 1);
}
```

1. **트랜잭션 A: 데이터 조회 및 수정**
    - 트랜잭션 A는 데이터를 읽고, 버전이 일치하는지 확인한 후 업데이트합니다.

**결과**

1. **비관적 락**: 트랜잭션 A가 `FOR UPDATE`로 락을 건 상태에서는 트랜잭션 B가 대기합니다.
2. **낙관적 락**: 트랜잭션 B는 버전 불일치로 인해 실패하고 재시도를 통해 정합성을 유지합니다.