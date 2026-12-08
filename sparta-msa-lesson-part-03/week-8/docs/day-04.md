# 4일차. **API 테스트 작성 연습**

### **이번에 배울 것**

<aside>
❗

이번 학습에서는 기능이 "동작하는 코드"를 넘어 "**안전한 코드**"를 만들기 위한 **백엔드 보안 점검**을 학습합니다. 먼저 보안 취약점의 개념과 **신뢰 경계, 동일 출처 정책(SOP)** 같은 기초를 이해하고, **AI 코딩 도구로 보안을 점검하는 플로우**와 AI와 사람의 역할 분담을 익힙니다.

이어서, 백엔드 개발자가 반드시 알아야 할 **SQL 인젝션, CSRF, CORS 설정 오류, 백도어**를 **실제 보안 사고 사례**와 함께 살펴보고, 같은 플로우로 우리 프로젝트의 **비밀키 노출, 비밀번호 평문 저장, 인가 누락** 등을 점검합니다.
마지막으로, 찾아낸 문제의 우선순위를 정하고 **3일차에 배운 테스트**로 수정 결과를 고정하는 종합 실습을 진행합니다.

</aside>

## 1. 백엔드 보안의 기초: 동작하는 코드 vs. 안전한 코드 🛡️

지금까지 우리는 기능이 **의도대로 동작하는지**를 테스트로 검증해 왔습니다. 하지만 기능이 완벽하게 동작한다고 해서 그 코드가 안전하다는 뜻은 아닙니다. 보안 점검은 "**이 기능을 의도하지 않은 방식으로 사용하면 어떻게 되는가?**"를 묻는 활동입니다.

### 보안 취약점이란 무엇인가?

- **보안 취약점(Vulnerability**)이란, 공격자가 시스템을 **설계자가 의도하지 않은 방식으로 사용**하여 데이터를 훔치거나, 변조하거나, 서비스를 마비시킬 수 있게 만드는 **코드나 설정의 약점**입니다.
- **핵심 포인트: "정상 동작"과 "안전"은 다르다**
    - 회원 삭제 API가 정상적으로 회원을 삭제한다면, 기능 테스트는 통과합니다.
    - 하지만 **로그인하지 않은 사람도, 남의 계정을** 삭제할 수 있다면 그 API는 취약합니다. 기능은 완벽하게 "동작"하고 있기 때문에 더 발견하기 어렵습니다.
- **취약점은 크게 두 곳에서 생깁니다.**
    - **코드의 약점**: 입력값을 검증하지 않거나, 권한을 확인하지 않는 등 로직을 잘못 작성한 경우입니다. (예: SQL 인젝션, 인가 누락)
    - **설정의 약점**: 코드는 올바르지만 프레임워크나 서버 설정이 너무 넓게 열려 있는 경우입니다. (예: CORS 와일드카드, Actuator 전체 노출)
    - 이번 강의에서는 두 가지를 모두 점검합니다. 특히 설정의 약점은 코드 리뷰에서 잘 보이지 않기 때문에 따로 체크리스트로 확인합니다.

<aside>
💡

건물 안전 점검에 비유해 봅시다.

- **기능 테스트**: 현관문이 잘 열리고 닫히는지 확인하는 것입니다. "문이 열린다"면 통과입니다.
- **보안 점검**: **열쇠를 가진 사람만** 문을 열 수 있는지 확인하는 것입니다. 창문은 잠겨 있는지, 비상구가 밖에서 열리지는 않는지, 누군가 몰래 만들어둔 뒷문은 없는지까지 살펴봅니다.
</aside>

### 왜 백엔드에서 보안 점검이 중요한가?

1. **데이터 유출의 마지막 방어선**: 프론트엔드의 검증은 사용자가 얼마든지 우회할 수 있습니다. 개인정보, 결제 정보, 비밀번호가 저장된 DB에 접근하는 마지막 관문은 **백엔드**입니다.
    - 예를 들어 화면에서 "수량은 1~10개만 입력 가능"하도록 막아두어도, Postman으로 `quantity: -100`을 직접 보내면 프론트엔드 검증은 아무 역할도 하지 못합니다. 프론트엔드 검증은 **사용자 편의**를 위한 것이고, **보안 검증은 반드시 백엔드**에서 해야 합니다.
2. **금전적 손실과 신뢰 하락**: 보안 사고는 과징금, 소송, 서비스 중단으로 이어지며, 무엇보다 **한 번 잃은 사용자의 신뢰는 회복하기 어렵습니다.**
3. **늦게 발견할수록 비싸진다**: 개발 단계에서는 코드 한 줄로 고칠 수 있는 문제가, 운영 중에 발견되면 데이터 복구, 키 교체, 사용자 공지까지 필요한 큰 사고가 됩니다.

### 기능 테스트 vs. 보안 점검: 무엇이 다른가?

| **구분** | **기능 테스트** | **보안 점검** |
| --- | --- | --- |
| **목적** | 기능이 **의도대로 동작**하는지 검증 | 기능이 **의도하지 않은 방식으로 악용**될 수 있는지 검증 |
| **관점** | 정상적인 사용자 | **악의적인 사용자 (공격자)** |
| **던지는 질문** | "주문하면 재고가 줄어드는가?" | "남의 계정으로 주문할 수 있는가?", "입력값으로 쿼리를 바꿀 수 있는가?" |
| **도구** | JUnit, Mockito, MockMvc | 코드 리뷰, 정적 분석, **AI 코딩 도구**, 보안 테스트 코드 |
- 두 활동은 대립하는 것이 아니라 **이어지는 것**입니다. 보안 점검으로 찾은 문제는 결국 3일차에 배운 **테스트 코드**로 고정합니다. "공격자의 요청을 보냈을 때 거부되어야 한다"는 것도 하나의 기대 동작이기 때문입니다.

### 신뢰 경계와 동일 출처 정책(SOP)

뒤에서 배울 CSRF와 CORS를 이해하려면, 먼저 "**누구를 믿을 것인가**"에 대한 두 가지 기초 개념을 알아야 합니다.

**1. 신뢰 경계(Trust Boundary)**

```
[브라우저 / 앱] ──요청──▶ [백엔드 서버] ──쿼리──▶ [DB]
   신뢰할 수 없음          신뢰 경계            신뢰 영역
```

- **신뢰할 수 없음 (클라이언트)**: 사용자의 기기에서 실행되는 영역입니다. 화면에서 버튼을 숨기거나 입력값을 검사해도, 사용자는 개발자 도구나 Postman으로 요청을 얼마든지 직접 만들 수 있습니다.
- **신뢰 경계 (백엔드 서버)**: 외부 요청이 내부로 들어오는 관문입니다. 이곳에서 **인증(누구인가)**, **인가(무엇을 할 수 있는가)**, **입력 검증(값이 올바른가)**을 모두 처리해야 합니다.
- **신뢰 영역 (DB, 내부 시스템)**: 신뢰 경계를 통과한 요청만 접근할 수 있는 영역입니다. 경계에서 걸러내지 못한 값은 그대로 이곳까지 들어옵니다.
- 클라이언트가 보내는 **모든 값(파라미터, Body, 헤더, 쿠키)은 조작될 수 있습니다.** Postman 하나만 있으면 누구든 원하는 요청을 만들 수 있다는 것을 2일차와 3일차에 직접 확인했습니다.
- 따라서 백엔드는 "**클라이언트가 보낸 값은 절대 그대로 믿지 않는다**"는 원칙으로 검증해야 합니다.

**2. 동일 출처 정책(Same-Origin Policy, SOP)**

- **출처(Origin**)란 **스킴(프로토콜) + 호스트 + 포트**의 조합입니다. 세 가지가 **모두 같아야** 같은 출처로 봅니다.
- **SOP**는 브라우저가 지키는 규칙으로, **다른 출처의 응답을 자바스크립트가 읽지 못하게** 막습니다. 악성 사이트의 스크립트가 우리 서버의 응답(개인정보 등)을 몰래 읽어가는 것을 방지합니다.
- **예시**: 사용자가 `https://evil.com`에 접속했을 때, 그 페이지의 스크립트가 `fetch('https://shop.com/api/users/me')`를 호출한다고 해봅시다. 요청 자체는 `shop.com`으로 전송되지만, 브라우저는 그 **응답을 `evil.com`의 스크립트에 넘겨주지 않습니다.** 그래서 공격자는 사용자의 정보를 읽을 수 없습니다.
- **주의할 점**: 브라우저는 요청을 보낼 때 해당 사이트의 **쿠키를 자동으로 함께 전송**합니다. SOP는 "응답을 읽는 것"을 막을 뿐, **"요청을 보내는 것" 자체는 막지 않습니다.** 이 틈을 노리는 공격이 바로 4장의 **CSRF**입니다.
- 또한 SOP는 **브라우저만 지키는 규칙**입니다. Postman, curl, 서버 간 호출에는 SOP가 적용되지 않으므로, SOP를 서버의 보안 장치로 생각해서는 안 됩니다.

### OWASP Top 10

**OWASP Top 10**은 웹 보안 커뮤니티(OWASP)가 발표하는 **가장 빈번하고 위험한 웹 취약점 목록**으로, 보안 점검의 기준표로 널리 쓰입니다. 이번에 다루는 주제를 OWASP Top 10(2021)에 대응시키면 다음과 같습니다.

| **OWASP Top 10 (2021)** | **이번 세션에서 다루는 내용** |
| --- | --- |
| **A01. 접근 제어 실패** | 7장 인가 누락과 IDOR, 5장 CORS 설정 오류 |
| **A02. 암호화 실패** | 7장 비밀번호 평문 저장 |
| **A03. 인젝션** | 3장 SQL 인젝션 |
| **A05. 보안 설정 오류** | 4장 CSRF 설정, 5장 CORS 설정, 7장 에러 노출·설정 점검 |
| **A06. 취약하고 오래된 구성요소** | 6장 의존성 백도어, 7장 패치되지 않은 라이브러리 |
| **A07. 식별 및 인증 실패** | 6장 하드코딩된 마스터 계정 |
| **A08. 소프트웨어 및 데이터 무결성 실패** | 6장 공급망 공격(악성 라이브러리) |
- AI에게 점검을 요청할 때 "OWASP A03 관점에서"처럼 **분류 번호를 함께 적으면**, AI가 어떤 유형의 문제를 찾아야 하는지 명확해집니다. 2장의 프롬프트 예시에서 이 방법을 사용합니다.
- 이번 강의에서 다루지 않는 A04(안전하지 않은 설계), A09(보안 로깅 및 모니터링 실패), A10(서버 측 요청 위조, SSRF)*도 실무에서 중요한 항목이므로, 이후 같은 플로우로 점검해 보기를 권장합니다.

---

## 2. AI 보안 검증 플로우: AI와 역할 나누기 🤖

AI 코딩 도구는 수백 개의 파일을 몇 초 만에 훑어보고 의심스러운 패턴을 찾아낼 수 있습니다. 하지만 AI가 찾은 결과를 **그대로 믿는 것은 또 다른 보안 위험**입니다. 이번 강의의 핵심은 AI에게 무엇을 맡기고, 무엇을 사람이 직접 확인해야 하는지 **역할을 명확히 나누는 것**입니다.

### AI가 잘하는 것 vs. 사람이 해야 하는 것

| **구분** | **AI가 잘하는 것** | **사람이 해야 하는 것** |
| --- | --- | --- |
| **탐지** | 코드베이스 전체에서 **패턴 기반으로 의심 코드를 빠르게 탐지** | 탐지 결과가 **실제로 공격 가능한지 재현** |
| **맥락** | 코드에 드러난 정보만으로 판단 | **비즈니스 맥락** 판단 (이 API는 원래 공개용인가?) |
| **판단** | 위험해 보이는 것을 넓게 보고 | **오탐(False Positive**)을 가려내고 **우선순위** 결정 |
| **수정** | 수정 코드 초안을 빠르게 작성 | 수정이 **기존 기능을 깨뜨리지 않는지** 테스트로 검증 |

AI의 점검 결과에는 두 종류의 오류가 섞여 있을 수 있습니다.

- **오탐(False Positive)**: 실제로는 안전한데 **위험하다고 표시**한 경우입니다. 그대로 믿고 고치면 불필요한 작업이 늘거나, 멀쩡한 코드를 망가뜨릴 수 있습니다.
- **미탐(False Negative)**: 실제로는 위험한데 **찾아내지 못한** 경우입니다. 더 위험한 쪽은 미탐입니다. **AI 결과에 없다고 해서 안전하다는 뜻이 아닙니다.** 특히 "이 사용자가 이 주문을 취소할 권한이 있는가" 같은 비즈니스 규칙의 허점은 코드 패턴만으로 드러나지 않아 놓치기 쉽습니다.

<aside>
💡

**AI는 금속 탐지기와 같습니다.**

해변을 빠르게 훑으며 금속이 있는 곳마다 "삑!" 소리를 냅니다. 사람이 손으로 모래를 뒤지는 것보다 훨씬 빠르죠. 하지만 그 소리가 **금반지인지 병뚜껑인지**는 직접 파보기 전엔 모릅니다(오탐). 그리고 금속 탐지기는 **금속이 아닌 보물(비즈니스 로직의 허점**)은 찾지 못합니다(미탐). 어디를 팔지는 결국 사람이 결정해야 합니다.

</aside>

### 5단계 보안 검증 플로우

3~7장은 모두 아래 플로우를 반복하며 진행됩니다.

| **단계** | **내용** | **주체** |
| --- | --- | --- |
| **① 개념 이해** | 공격이 **어떤 원리로 동작하는지** 먼저 이해합니다. 모르면 AI의 답을 검증할 수 없습니다. | 사람 |
| **② 범위 지정과 질문** | 점검할 **파일/계층, 위협 유형, 출력 형식**을 지정하여 AI에게 질문합니다. | 사람 → AI |
| **③ 점검 결과 받기** | AI가 **위치, 근거, 심각도, 수정안**을 제시합니다. | AI |
| **④ 검증** | 실제로 재현되는가? 오탐은 아닌가? 수정안이 기존 기능을 깨뜨리지 않는가? | 사람 |
| **⑤ 수정과 테스트 고정** | 코드를 수정하고, **MockMvc 테스트**로 같은 문제가 다시 생기지 않도록 고정합니다. | 사람 + AI |
- **①이 가장 먼저인 이유**: 원리를 모르는 상태에서 AI의 답을 받으면, 그 답이 맞는지 틀렸는지 판단할 기준이 없습니다. 3장의 QueryDSL 오탐 사례처럼, **동작 원리를 알아야 오탐을 가려낼 수 있습니다.**
- **④에서 "재현"이 중요한 이유**: 코드를 읽고 "위험해 보인다"는 것과 "실제로 공격이 성공한다"는 것은 다릅니다. Postman으로 공격 요청을 직접 보내 결과를 확인하면, 판단이 **추측이 아닌 사실**이 됩니다.
- **⑤에서 테스트로 고정하는 이유**: 수정한 코드는 나중에 다른 사람이나 AI가 다시 바꿀 수 있습니다. 테스트가 있으면 같은 취약점이 다시 생겼을 때 **빌드 단계에서 바로 실패**합니다.

### 보안 점검 프롬프트 구조

AI에게 좋은 답을 받으려면 질문이 구체적이어야 합니다. 보안 점검 프롬프트는 **역할, 범위, 기준, 출력 형식** 네 가지 요소로 구성합니다.

| **요소** | **역할** | **예시** |
| --- | --- | --- |
| **역할** | AI가 어떤 관점과 전문성으로 코드를 볼지 정합니다. | "너는 Spring Boot 백엔드 보안 점검 담당자야." |
| **범위** | 어떤 파일, 패키지, 계층을 볼지 좁힙니다. 범위가 넓을수록 AI가 놓치는 부분이 늘어납니다. | "repository 패키지와 JdbcTemplate을 사용하는 코드만" |
| **기준** | 무엇을 문제로 볼지 정합니다. 취약점 유형과 놓치기 쉬운 지점을 함께 적습니다. | "SQL 인젝션(OWASP A03), ORDER BY 포함" |
| **출력 형식** | 결과를 어떤 모양으로 받을지 정합니다. 형식이 정해져 있으면 ④ 검증 단계에서 하나씩 확인하기 쉽습니다. | "파일:라인 | 취약 코드 | 공격 예시 | 심각도 | 수정안" |
- **❌ 나쁜 프롬프트**

    ```
    우리 프로젝트에 보안 문제 있는지 찾아줘.
    ```

    - 범위가 너무 넓고 기준이 없어, AI가 일반론만 나열하거나 중요한 부분을 놓칩니다.
- **✅ 좋은 프롬프트**

    ```
    [역할] 너는 Spring Boot 백엔드 보안 점검 담당자야.
    [범위] src/main/java/**/repository 패키지와 JdbcTemplate, EntityManager를 사용하는 코드만 점검해.
    [기준] SQL 인젝션(OWASP A03) 관점에서, 사용자 입력이 쿼리 문자열에 직접 연결되는 곳을 찾아줘.
          ORDER BY 처럼 파라미터 바인딩이 불가능한 위치도 포함해.
    [출력] 표 형식으로 정리해줘: 파일:라인 | 취약 코드 | 공격 예시 입력 | 심각도(Critical/High/Medium/Low) | 수정안
          확실하지 않은 항목은 "확인 필요"로 따로 표시해.
    ```

    - **범위**를 좁히면 AI가 놓치는 부분이 줄어들고, **출력 형식**을 지정하면 결과를 검증(④단계)하기 쉬워집니다.
    - "**확실하지 않으면 따로 표시**"하도록 요청하면, AI가 근거 없이 단정하는 것을 줄일 수 있습니다.
    - **공격 예시 입력**을 함께 요구하면, 그 입력을 그대로 Postman에 넣어 바로 재현해 볼 수 있습니다.

### 보안 규칙을 문서로 남기기

점검은 코드가 작성된 **이후**의 일입니다. 더 좋은 방법은 AI가 코드를 **작성하는 순간부터** 보안 규칙을 지키게 하는 것입니다. 우리 프로젝트에서는 AI 에이전트용 규칙 파일인 `.clauderules`에 아래와 같이 보안 규칙을 정리해 둡니다.

- **규칙 파일이란?** AI 코딩 도구가 작업을 시작할 때마다 읽는 **프로젝트 전용 지침서**입니다. 팀의 코딩 컨벤션, 사용하는 라이브러리, 금지 사항 등을 적어두면 AI가 코드를 생성할 때 이를 참고합니다. 도구마다 파일 이름이 다르므로(예: Claude Code는 `CLAUDE.md`, Cursor는 `.cursor/rules`), 팀이 사용하는 도구에 맞는 위치에 작성합니다.

```yaml
security_rules:
  secrets:
    - "비밀번호, API 키, 시크릿 키를 코드나 application.yml에 직접 작성하지 않는다. 반드시 환경 변수(${...})로 주입한다."
  password:
    - "비밀번호는 반드시 PasswordEncoder(BCrypt)로 해시하여 저장하며, 평문 저장과 단방향 해시(SHA-256 등) 직접 사용을 금지한다."
  query:
    - "쿼리에 사용자 입력을 문자열 연결(+)로 넣지 않는다. 반드시 파라미터 바인딩을 사용하고, ORDER BY 컬럼은 화이트리스트로 검증한다."
  web:
    - "CSRF 보호를 비활성화할 때는 세션/쿠키 인증을 사용하지 않는다는 근거를 주석으로 남긴다."
    - "CORS 허용 Origin에 와일드카드(*)를 사용하지 않으며, allowCredentials(true)와 함께 쓰는 Origin은 명시적으로 나열한다."
  endpoint:
    - "API 명세에 없는 디버그/관리용 엔드포인트를 만들지 않는다."
  error:
    - "예외 응답에 ex.getMessage(), 스택 트레이스, SQL 등 내부 정보를 포함하지 않는다."
```

- **규칙 작성 팁**: "하지 않는다"만 적지 말고 "**대신 이렇게 한다**"를 함께 적어야 AI가 따르기 쉽습니다. 위 규칙도 "직접 작성하지 않는다 → 환경 변수로 주입한다"처럼 대안을 함께 적었습니다.
- **규칙 파일의 한계**: 규칙 파일은 AI가 규칙을 지키도록 **유도**할 뿐, **강제하지는 않습니다.** AI가 규칙을 놓치거나, 사람이 규칙을 무시하고 코드를 작성할 수도 있습니다. 그래서 규칙 파일과 함께 **점검과 테스트**가 반드시 필요합니다.

<aside>
💡

**AI를 보안 점검에 사용할 때 반드시 지켜야 할 것**

- **실제 비밀번호, API 키, 고객 개인정보를 AI에게 붙여넣지 마세요.** 질문에 포함된 데이터는 외부로 전송됩니다. 점검이 필요하면 값을 `***`로 가린 뒤 질문합니다.
- **AI는 확신에 차서 틀릴 수 있습니다.** "이 코드는 안전합니다"라는 답도 반드시 직접 확인해야 합니다. 이것이 플로우에 ④ 검증 단계가 있는 이유입니다.
- **AI가 만든 수정 코드도 리뷰 대상입니다.** 취약점 하나를 고치면서 다른 기능을 깨뜨리거나, 새로운 취약점을 만드는 경우도 있습니다. 수정 코드는 직접 읽고, 테스트를 통과하는지 확인한 뒤 반영합니다.
</aside>

---

## 3. SQL 인젝션: 입력값이 쿼리가 되는 순간 💉

### SQL 인젝션이란?

- **SQL 인젝션(SQL Injection**)이란, 사용자의 입력값이 **쿼리 문자열에 그대로 연결**될 때, 공격자가 입력값에 SQL 구문을 끼워 넣어 **쿼리의 의미 자체를 바꿔버리는 공격**입니다.
- 조회 조건을 무력화해 **모든 데이터를 조회**하거나, 다른 테이블의 데이터(회원 정보 등)를 **함께 빼내거나**, 심하면 데이터를 **변조·삭제**할 수도 있습니다.
- 근본 원인은 하나입니다. 데이터베이스가 **"개발자가 작성한 명령"과 "사용자가 입력한 값"을 구분하지 못하는 상태**로 쿼리를 받기 때문입니다. 문자열 연결로 만든 쿼리는 DB 입장에서 처음부터 끝까지 하나의 명령문일 뿐입니다.

<aside>
💡

**은행 창구에 비유해 봅시다.**

출금 신청서에 "홍길동 계좌에서 10만 원 출금"이라고 쓰는 칸이 있습니다. 그런데 창구 직원이 신청서에 적힌 내용을 **한 글자도 의심하지 않고 그대로 실행**한다면, 누군가 이름 칸에 "홍길동, 그리고 금고에 있는 돈 전부"라고 적어도 그대로 처리될 것입니다. SQL 인젝션은 **입력 칸에 명령을 적어 넣는 것**입니다.

</aside>

### 실제 사고 사례

- **TalkTalk 해킹 사건 (영국, 2015)**
    - 영국의 통신사 TalkTalk는 오래전 인수한 회사의 **방치된 웹 페이지**에 남아 있던 SQL 인젝션 취약점으로 공격을 받았습니다.
    - 약 **15만 7천 명**의 고객 정보가 유출되었고, 그중 일부는 은행 계좌 정보까지 포함되었습니다. 영국 정보보호위원회(ICO)는 **기본적인 보안 조치를 하지 않았다**며 당시 최대 규모인 40만 파운드의 과징금을 부과했습니다.
    - **교훈**: 지금 사용하는 기능뿐 아니라, **아무도 관리하지 않는 오래된 페이지와 API**도 공격 대상이 됩니다. 6장의 "명세에 없는 엔드포인트 점검"이 필요한 이유이기도 합니다.
- **MOVEit Transfer 대규모 유출 (2023, CVE-2023-34362)**
    - 기업용 파일 전송 솔루션 MOVEit Transfer의 SQL 인젝션 취약점을 랜섬웨어 조직이 악용했습니다.
    - 이 제품을 사용하던 **정부 기관, 은행, 대학 등 수천 개 조직**의 데이터가 유출되었으며, 하나의 SQL 인젝션 취약점이 **공급망 전체로 번질 수 있음**을 보여준 사례입니다.
    - **교훈**: SQL 인젝션은 오래된 공격 기법이지만, 2023년에도 대형 사고를 일으켰습니다. "요즘은 다 ORM을 쓰니까 괜찮다"고 생각하는 순간이 가장 위험합니다.

### 공격 원리: 쿼리의 의미가 바뀌는 과정

상품 이름으로 상품을 검색하는 기능을 `JdbcTemplate`으로 구현했다고 가정해 봅시다.

```java
@Repository
@RequiredArgsConstructor
public class ProductSearchRepository {

  private final JdbcTemplate jdbcTemplate;

  public List<ProductSearchResponse> searchByName(String name) {
    // ❌ 사용자 입력(name)을 쿼리 문자열에 그대로 연결
    String sql = "SELECT id, name, price FROM products WHERE name = '" + name + "'";
    return jdbcTemplate.query(sql, productRowMapper);
  }
}
```

| **입력값 (name)** | **실제로 실행되는 쿼리** | **결과** |
| --- | --- | --- |
| `노트북` | `... WHERE name = '노트북'` | 정상 조회 |
| `' OR '1'='1` | `... WHERE name = '' OR '1'='1'` | **모든 상품이 조회됨** |
| `' UNION SELECT id, email, password_hash FROM users --` | `... WHERE name = '' UNION SELECT id, email, password_hash FROM users -- '` | **회원 이메일과 비밀번호가 함께 조회됨** |
- `'`(작은따옴표)가 문자열을 **강제로 닫고**, 그 뒤의 입력이 **SQL 구문으로 해석**되는 것이 핵심입니다.
- **두 번째 입력**: `name = ''`은 거짓이지만, `OR '1'='1'`은 항상 참입니다. `OR`로 연결되었으므로 WHERE 조건 전체가 항상 참이 되어 모든 행이 조회됩니다.
- **세 번째 입력**: `UNION`은 두 SELECT의 결과를 합치는 구문입니다. 원래 쿼리가 3개의 컬럼(`id, name, price`)을 조회하므로, 공격자도 **같은 개수의 컬럼**(`id, email, password_hash`)을 맞춰 다른 테이블의 데이터를 상품 목록인 것처럼 끼워 넣습니다.
- `-`는 SQL의 주석 기호로, 원래 쿼리의 나머지 부분(뒤에 남은 `'`)을 무력화합니다. MySQL에서는 `-` 뒤에 **공백이 한 칸 있어야** 주석으로 인식되기 때문에, 공격 입력의 끝에 공백이 붙어 있습니다.

### Spring에서 자주 보이는 취약한 코드 3가지

**1. `JdbcTemplate` 문자열 연결**: 위의 예제와 같습니다.

**2. Native Query 문자열 연결**

```java
// ❌ EntityManager로 네이티브 쿼리를 문자열 연결로 조립
public List<Product> searchByKeyword(String keyword) {
  String sql = "SELECT * FROM products WHERE name LIKE '%" + keyword + "%'";
  return entityManager.createNativeQuery(sql, Product.class).getResultList();
}
```

- JPA를 사용하더라도 `createNativeQuery`나 `@Query(nativeQuery = true)`로 **직접 SQL을 작성하는 순간**, JdbcTemplate과 똑같은 위험이 생깁니다. "JPA를 쓰니까 안전하다"는 생각이 이 코드를 놓치게 만듭니다.

**3. 정렬 조건(`ORDER BY`)을 요청값 그대로 사용**

```java
// ❌ 정렬 컬럼을 요청 파라미터에서 그대로 받아 연결
public List<ProductSearchResponse> searchAll(String sort) {
  String sql = "SELECT id, name, price FROM products ORDER BY " + sort;
  return jdbcTemplate.query(sql, productRowMapper);
}
```

- `ORDER BY` 뒤의 **컬럼명은 파라미터 바인딩(`?`)을 사용할 수 없습니다.** 바인딩은 "값"에만 적용되기 때문입니다. 그래서 개발자가 무심코 문자열 연결을 사용하게 되는, **가장 놓치기 쉬운 지점**입니다.
- 테이블명, 컬럼명, `ASC`/`DESC` 같은 **SQL 키워드**도 모두 바인딩할 수 없는 위치입니다. 이런 값을 요청에서 받아야 한다면 반드시 아래의 화이트리스트 방식을 사용합니다.

### 안전한 코드: 파라미터 바인딩과 화이트리스트

```java
@Repository
@RequiredArgsConstructor
public class ProductSearchRepository {

  private static final Set<String> SORTABLE_COLUMNS = Set.of("name", "price", "created_at");

  private final JdbcTemplate jdbcTemplate;

  // ✅ 1, 2번 해결: 값은 반드시 파라미터 바인딩(?)으로 전달
  public List<ProductSearchResponse> searchByName(String name) {
    String sql = "SELECT id, name, price FROM products WHERE name = ?";
    return jdbcTemplate.query(sql, productRowMapper, name);
  }

  // ✅ 3번 해결: 바인딩할 수 없는 컬럼명은 허용 목록(화이트리스트)으로 검증
  public List<ProductSearchResponse> searchAll(String sort) {
    if (!SORTABLE_COLUMNS.contains(sort)) {
      throw new ServiceException(ServiceExceptionCode.INVALID_SORT_PARAMETER);
    }
    String sql = "SELECT id, name, price FROM products ORDER BY " + sort;
    return jdbcTemplate.query(sql, productRowMapper);
  }
}
```

- **파라미터 바인딩**을 사용하면, DB는 입력값을 **SQL 구문이 아닌 "하나의 값"으로만** 취급합니다. `' OR '1'='1`을 입력해도 "이름이 `' OR '1'='1`인 상품"을 찾을 뿐입니다.
- **왜 바인딩은 안전한가?** 바인딩을 사용하면 **쿼리의 구조(`WHERE name = ?`)가 먼저 확정**되고, 값은 그 뒤에 따로 전달됩니다. 구조가 이미 정해진 뒤에 들어온 값은 어떤 문자가 포함되어 있든 **구조를 바꿀 수 없습니다.** 입력값을 따옴표로 감싸거나 특수문자를 지우는 방식(이스케이프)보다 훨씬 확실한 방법입니다.
- **화이트리스트를 사용하는 이유**: "위험한 값을 막는 목록(블랙리스트)"은 공격자가 목록에 없는 새로운 우회 방법을 찾으면 뚫립니다. 반대로 "**허용할 값만 적어둔 목록(화이트리스트)**"은 목록에 없는 모든 값을 거부하므로 우회할 틈이 없습니다.
- **Spring Data JPA의 메서드 쿼리, JPQL의 `:param`, QueryDSL**은 내부적으로 파라미터 바인딩을 사용하므로 기본적으로 안전합니다. 단, **JPQL이나 네이티브 쿼리를 문자열 연결로 조립하면** 똑같이 위험해집니다.

2번 네이티브 쿼리도 같은 원리로 수정합니다. `LIKE` 검색의 `%` 와일드카드는 쿼리 문자열이 아니라 **값 쪽에 붙여서** 바인딩합니다.

```java
// ✅ 네이티브 쿼리도 파라미터 바인딩 사용 (%는 값에 붙인다)
public List<Product> searchByKeyword(String keyword) {
  String sql = "SELECT * FROM products WHERE name LIKE :keyword";
  return entityManager.createNativeQuery(sql, Product.class)
      .setParameter("keyword", "%" + keyword + "%")
      .getResultList();
}
```

- 정렬 방향(`ASC`/`DESC`)도 요청에서 받는다면, `"desc".equalsIgnoreCase(direction) ? "DESC" : "ASC"`처럼 **허용된 두 값 중 하나로만 변환**해서 사용합니다.
- 더 나아가, 요청 파라미터 이름과 실제 DB 컬럼명을 `Map.of("latest", "created_at", "price", "price")`처럼 **분리해서 매핑**하면, 클라이언트에 DB 구조를 노출하지 않는 장점도 얻을 수 있습니다.

### 입력 검증: 첫 번째 방어선

파라미터 바인딩이 "최후의 방어선"이라면, **입력 검증(`@Valid`**)은 이상한 값이 서비스 로직까지 들어오지 못하게 막는 **첫 번째 방어선**입니다. 우리 프로젝트의 회원가입 요청 DTO를 살펴봅시다.

```java
public class UserCreateRequest {

  @NotNull
  String name;

  @NotBlank
  @Email
  String email;

  // ❌ 비밀번호 정책이 "숫자 10자리"이고, 에러 메시지는 "전화번호"를 말하고 있다
  @Pattern(regexp = "^\\d{10}$", message = "Phone number must be 10 digits")
  String password;
}
```

- 비밀번호를 숫자 10자리로 제한하면 가능한 조합이 100억 개에 불과해, 해시가 유출되었을 때 **짧은 시간 안에 모든 경우를 대입**해볼 수 있습니다.
- 잘못된 에러 메시지는 사용자를 혼란스럽게 할 뿐 아니라, **코드가 다른 곳에서 복사되어 검토 없이 사용되었다**는 신호이기도 합니다.

```java
  // ✅ 길이와 문자 조합을 함께 검증하고, 메시지도 정책과 일치시킨다
  @NotBlank
  @Size(min = 8, max = 64, message = "비밀번호는 8자 이상 64자 이하여야 합니다.")
  @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "비밀번호는 영문과 숫자를 모두 포함해야 합니다.")
  String password;
```

- **정규식 해설**: `(?=.*[A-Za-z])`는 "어딘가에 영문자가 하나 이상 있어야 한다", `(?=.*\\d)`는 "어딘가에 숫자가 하나 이상 있어야 한다"는 조건입니다. 이처럼 `(?=...)`(전방 탐색)을 여러 개 이어 붙이면 **여러 조건을 동시에 만족하는지** 검사할 수 있습니다.
- **최대 길이(`max`)를 두는 이유**: 지나치게 긴 입력은 해시 계산에 불필요한 부하를 줍니다. 또한 7장에서 사용할 BCrypt는 **입력의 앞 72바이트까지만** 사용하므로, 너무 긴 비밀번호는 뒷부분이 무시될 수 있습니다.
- **`@Valid`가 동작하려면** Controller 메서드의 파라미터에 `@Valid @RequestBody UserCreateRequest request`처럼 붙여야 합니다. 어노테이션을 DTO에만 달고 Controller에서 `@Valid`를 빠뜨리면 **검증이 아예 실행되지 않습니다.** AI 점검 시 함께 확인할 항목입니다.
- **입력 검증은 바인딩을 대체하지 않습니다.** 검증 규칙은 기능마다 달라서 빠뜨리기 쉽고, 상품명처럼 `'` 문자를 허용해야 하는 입력도 있습니다. 두 가지를 **함께** 적용해야 합니다.

### AI로 검증하기

**② 범위 지정과 질문**

```
[역할] 너는 Spring Boot 백엔드 보안 점검 담당자야.
[범위] src/main/java 전체에서 JdbcTemplate, EntityManager.createNativeQuery, @Query(nativeQuery = true),
      QueryDSL을 사용하는 코드를 점검해.
[기준] 사용자 입력이 쿼리 문자열에 직접 연결되는 곳(OWASP A03). ORDER BY, LIMIT 등 바인딩이 불가능한 위치 포함.
[출력] 파일:라인 | 취약 코드 | 공격 예시 입력 | 심각도 | 수정안. 안전하다고 판단한 코드도 근거와 함께 따로 정리해줘.
```

- "안전하다고 판단한 코드도 근거와 함께" 요청하는 이유는, AI가 **무엇을 확인했고 무엇을 확인하지 않았는지** 알 수 있기 때문입니다. 목록에 아예 등장하지 않은 파일은 AI가 보지 않았을 가능성도 있습니다.

**③ 점검 결과 예시**

| **위치** | **취약 코드** | **공격 예시 입력** | **심각도** | **수정안** |
| --- | --- | --- | --- | --- |
| `ProductSearchRepository.java:18` | `"... WHERE name = '" + name + "'"` | `' OR '1'='1` | Critical | `?` 파라미터 바인딩 |
| `ProductSearchRepository.java:24` | `"... ORDER BY " + sort` | `price; SLEEP(5)` | High | 정렬 컬럼 화이트리스트 |
| `UserQueryRepository.java:54` | `user.email.contains(email)` | - | **확인 필요** | - |

**④ 사람이 검증하기**

- **1, 2번 항목**: Postman으로 `' OR '1'='1`을 넣어 요청해보고, 실제로 모든 상품이 조회되는지 **직접 재현**합니다. 재현되면 진짜 취약점입니다.
    - 2번 항목의 공격 예시는 그대로 재현되지 않을 수 있습니다. MySQL JDBC 드라이버는 기본적으로 `;`로 여러 문장을 이어 실행하는 것을 막기 때문입니다. 하지만 `IF(1=1, SLEEP(5), 0)`처럼 **ORDER BY 식 안에서 실행되는 입력**은 막지 못하므로, 응답이 늦어지는지 확인하면 취약점을 재현할 수 있습니다. 이처럼 **AI가 준 공격 예시가 틀렸다고 해서 취약점이 없는 것은 아닙니다.**
- **3번 항목**: QueryDSL의 `contains()`는 내부적으로 `LIKE ?` 형태의 **파라미터 바인딩**을 사용합니다. 따라서 SQL 인젝션은 불가능한 **오탐(False Positive**)입니다. 이처럼 AI는 "문자열 검색"이라는 패턴만 보고 위험하다고 표시할 수 있으므로, **동작 원리를 아는 사람이 최종 판단**해야 합니다.

**⑤ 수정과 테스트 고정**

```java
  @Test
  @DisplayName("상품명에 SQL 구문을 넣어도 전체 상품이 조회되지 않는다")
  void searchByName_should_returnEmpty_when_sqlInjectionInput() throws Exception {
    // Given: 쿼리 조건을 무력화하려는 악의적인 입력
    String maliciousInput = "' OR '1'='1";

    // When & Then: 입력값이 "값"으로만 취급되어 일치하는 상품이 없어야 한다
    mockMvc.perform(get("/api/products/search").param("name", maliciousInput))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").isEmpty());
  }

  @Test
  @DisplayName("허용되지 않은 정렬 컬럼을 요청하면 거부된다")
  void searchAll_should_reject_when_sortNotInWhitelist() throws Exception {
    // Given: 화이트리스트에 없는 정렬 값
    String maliciousSort = "IF(1=1, SLEEP(5), 0)";

    // When & Then: 쿼리를 실행하기 전에 예외로 거부되어야 한다
    mockMvc.perform(get("/api/products").param("sort", maliciousSort))
        .andExpect(jsonPath("$.error.errorCode").value("INVALID_SORT_PARAMETER"));
  }
```

- 첫 번째 테스트는 수정 전 코드에서는 **모든 상품이 조회되어 실패**하고, 수정 후에는 결과가 비어 있어 **통과**합니다. 이렇게 **수정 전에는 실패하고 수정 후에는 통과하는지** 확인해야 테스트가 정말 취약점을 검증하고 있다고 말할 수 있습니다.
- `$.message`, `$.error.errorCode`는 3일차에 사용한 `ApiResponse`의 응답 구조를 기준으로 작성했습니다. 프로젝트의 응답 형식이 다르다면 JSON 경로를 맞춰 수정합니다.

---

## 4. CSRF: 사용자가 모르게 보내지는 요청 🎭

### CSRF란?

- **CSRF(Cross-Site Request Forgery, 사이트 간 요청 위조**)란, 사용자가 **로그인된 상태**라는 점을 악용하여, 다른 사이트에서 사용자 몰래 **우리 서버로 요청을 보내게 만드는 공격**입니다.
- 1장에서 배운 것처럼 브라우저는 요청을 보낼 때 **쿠키를 자동으로 함께 전송**합니다. 서버 입장에서는 그 요청이 **사용자가 직접 누른 버튼에서 온 것인지, 악성 사이트가 몰래 보낸 것인지** 구분할 수 없습니다.
- CSRF의 핵심은 공격자가 사용자의 비밀번호나 쿠키를 **훔칠 필요가 없다**는 점입니다. 사용자의 브라우저가 알아서 쿠키를 붙여주기 때문에, 공격자는 **요청을 보내게 만들기만** 하면 됩니다.

<aside>
💡

**서류 결재에 비유해 봅시다.**

팀장님은 하루에 수십 장의 서류에 도장을 찍습니다. 누군가 결재 서류 더미 사이에 **"법인 카드 한도를 올려주세요"라는 위조 서류**를 몰래 끼워 넣으면, 팀장님은 평소처럼 도장을 찍게 됩니다. 도장(쿠키)은 진짜이지만, 서류(요청)는 팀장님이 의도한 것이 아닙니다. CSRF 토큰은 "**이 서류는 정말 우리 팀 양식이 맞는가**"를 확인하는 고유 일련번호와 같습니다.

</aside>

### 실제 사고 사례

- **ING Direct, YouTube 등 CSRF 취약점 (2008)**
    - 2008년 미국 프린스턴 대학교 연구팀은 여러 유명 사이트에서 CSRF 취약점을 발견해 발표했습니다.
    - 온라인 은행 **ING Direct**에서는 사용자가 로그인한 상태로 악성 페이지를 방문하기만 해도, **공격자가 지정한 계좌로 송금**이 가능한 취약점이 확인되었습니다.
    - **YouTube**에서는 사용자 몰래 영상을 즐겨찾기에 추가하거나 친구를 추가하는 등, **거의 모든 사용자 행동을 위조**할 수 있었습니다.
    - 두 사이트 모두 발표 전에 취약점을 수정했지만, **"로그인 쿠키만으로 요청을 신뢰"하는 설계가 얼마나 위험한지** 보여준 대표 사례입니다.

### 공격 시나리오: 악성 페이지 하나로 충분하다

사용자가 우리 쇼핑몰(`https://shop.com`)에 **세션 쿠키로 로그인한 상태**에서, 공격자가 만든 페이지(`https://evil.com`)를 방문했다고 가정합니다.

```html
<!-- https://evil.com/event.html : "이벤트 당첨!" 같은 미끼 페이지 -->
<form action="https://shop.com/api/users/me/email" method="POST">
  <input type="hidden" name="email" value="attacker@evil.com">
</form>
<script>
  document.forms[0].submit(); // 페이지가 열리자마자 자동 전송
</script>
```

1. 사용자가 미끼 페이지를 엽니다.
2. 숨겨진 폼이 자동으로 `shop.com`에 요청을 보냅니다. 이때 브라우저는 **`shop.com`의 세션 쿠키를 자동으로 첨부**합니다.
3. 서버는 정상적인 로그인 사용자의 요청으로 판단하고, **이메일을 공격자의 주소로 변경**합니다.
4. 공격자는 "비밀번호 찾기"로 계정을 탈취합니다.
- 공격자는 응답을 읽을 필요가 없습니다. **요청이 실행되는 것만으로 목적을 달성**합니다. 그래서 SOP만으로는 CSRF를 막을 수 없습니다.
- 이 예제는 **폼 형식(`application/x-www-form-urlencoded`)의 파라미터를 받는 API**를 가정합니다. `@RequestBody`로 JSON만 받는 API는 HTML 폼으로 그대로 위조하기는 어렵습니다. 하지만 이는 의도한 방어가 아니라 **우연히 막힌 것**일 뿐입니다. 컨텐츠 타입 처리 설정이 바뀌거나 폼 파라미터를 받는 API가 하나라도 추가되면 바로 뚫리므로, 이에 의존하지 말고 아래의 방어를 적용해야 합니다.

### Spring에서의 CSRF 방어

**1. Spring Security의 CSRF 보호는 기본으로 켜져 있다**

Spring Security는 기본적으로 `POST`, `PUT`, `DELETE` 등 **상태를 변경하는 요청에 CSRF 토큰을 요구**합니다. 서버가 발급한 토큰이 요청에 포함되지 않으면 `403 Forbidden`으로 거부합니다. 악성 사이트는 이 토큰 값을 알 수 없으므로 요청을 위조할 수 없습니다.

CSRF 토큰은 다음과 같은 순서로 동작합니다.

1. 서버가 사용자마다 **추측할 수 없는 무작위 토큰**을 만들어 세션에 저장하고, 화면(폼의 숨겨진 필드나 쿠키)을 통해 클라이언트에게 전달합니다.
2. 정상적인 화면은 상태를 변경하는 요청을 보낼 때 이 토큰을 **요청 파라미터나 헤더에 직접 담아** 보냅니다.
3. 서버는 요청에 담긴 토큰과 세션에 저장된 토큰이 **일치하는지** 비교하고, 다르거나 없으면 거부합니다.
- 쿠키는 브라우저가 자동으로 붙여주지만, **토큰은 우리 화면의 코드가 직접 넣어야** 합니다. 악성 사이트는 SOP 때문에 우리 화면의 토큰 값을 읽을 수 없으므로, 올바른 토큰을 담은 요청을 만들 수 없습니다. 이것이 CSRF 토큰이 동작하는 원리입니다.
- **프론트엔드가 SPA(React, Vue 등)라면** `CookieCsrfTokenRepository`로 토큰을 `XSRF-TOKEN` 쿠키에 담아 주고, 프론트엔드가 그 값을 읽어 `X-XSRF-TOKEN` 헤더로 보내는 방식을 주로 사용합니다. Spring Security 버전에 따라 세부 설정이 다르므로, 공식 문서의 "CSRF - Single-Page Applications" 항목을 참고합니다.

**2. 문제는 "습관적인" 비활성화**

```java
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
  http
      .csrf(AbstractHttpConfigurer::disable) // ❌ "API 서버니까" 라는 이유로 습관적으로 끔
      .formLogin(Customizer.withDefaults())  //    그런데 인증은 세션 쿠키 기반!
      .authorizeHttpRequests(auth -> auth
          .anyRequest().authenticated());
  return http.build();
}
```

- CSRF를 켜두면 Postman 테스트나 프론트엔드 연동 중에 `403` 에러가 자주 납니다. 이때 검색해서 나온 `.csrf(disable)` 한 줄로 에러를 없애는 경우가 많고, **AI도 403 에러 해결책으로 이 코드를 제안하는 경우가 많습니다.** 에러는 사라지지만 보호 장치도 함께 사라집니다.

CSRF 보호를 꺼도 되는지는 **인증 방식**에 따라 달라집니다.

| **인증 방식** | **브라우저가 자동으로 보내는가?** | **CSRF 위험** | **CSRF 보호 비활성화** |
| --- | --- | --- | --- |
| **세션 쿠키** (5주차 Spring Security 세션 인증) | ✅ 자동 전송 | **높음** | ❌ **비활성화하면 안 됨** |
| **쿠키에 저장한 JWT** | ✅ 자동 전송 | **높음** | ❌ 비활성화하면 안 됨 |
| **`Authorization` 헤더에 담은 토큰** | ❌ 직접 넣어야 함 | 낮음 | ⭕ 비활성화 가능 (근거를 주석으로 남길 것) |
- 핵심 기준은 "브라우저가 인증 정보를 자동으로 보내는가"입니다. JWT를 쓰더라도 쿠키에 저장하면 세션 쿠키와 똑같이 자동 전송되므로 CSRF 위험이 그대로 남습니다.
- 반대로 `Authorization` 헤더는 우리 화면의 자바스크립트가 **매 요청마다 직접 넣어야** 합니다. 악성 사이트는 토큰 값을 모르기 때문에 헤더를 채울 수 없고, 그래서 CSRF 위험이 낮습니다.
- 비활성화할 때는 다음 사람이(또는 AI가) 이유를 알 수 있도록 근거를 남깁니다.

    ```java
    // CSRF 비활성화 근거: 인증은 Authorization 헤더의 Bearer 토큰으로만 처리하며,
    // 세션과 인증 쿠키를 사용하지 않는다. (SessionCreationPolicy.STATELESS)
    .csrf(AbstractHttpConfigurer::disable)
    ```


**3. 함께 적용하는 추가 방어**

- **`SameSite` 쿠키 속성**: 다른 사이트에서 시작된 요청에 쿠키를 보내지 않도록 브라우저에 지시합니다.

    ```yaml
    server:
      servlet:
        session:
          cookie:
            same-site: lax   # 다른 사이트에서 오는 POST 요청에는 세션 쿠키를 보내지 않음
            http-only: true  # 자바스크립트에서 쿠키를 읽지 못하게 함
            secure: true     # HTTPS 연결에서만 쿠키 전송
    ```

  | **SameSite 값** | **동작** | **특징** |
      | --- | --- | --- |
  | **Strict** | 다른 사이트에서 시작된 모든 요청에 쿠키를 보내지 않음 | 가장 안전하지만, 외부 링크를 눌러 들어오면 로그인이 풀린 것처럼 보임 |
  | **Lax** | 다른 사이트에서의 POST, iframe, fetch 요청에는 보내지 않고, **링크 클릭 같은 페이지 이동(GET)에만** 보냄 | 보안과 편의의 균형. 일반적인 서비스에 권장 |
  | **None** | 항상 보냄 (`Secure` 필수) | 다른 사이트에 임베드되어야 하는 특수한 경우에만 사용 |
    - Chrome 등 일부 브라우저는 SameSite를 지정하지 않으면 `Lax`로 취급하지만, **브라우저마다 기본 동작이 다르므로** 서버에서 명시적으로 설정합니다.
    - SameSite는 CSRF 토큰을 **대체하지 않는 보조 방어**입니다. 예를 들어 `api.shop.com`과 `event.shop.com`은 출처는 다르지만 같은 "사이트"로 취급되므로, 하위 도메인 중 하나가 탈취되면 SameSite만으로는 막을 수 없습니다.

- **`GET` 요청으로 상태를 변경하지 않기**: `GET`은 `<img src="...">` 태그 하나로도 요청을 보낼 수 있어 가장 위조하기 쉽습니다. 또한 위 표처럼 `SameSite=Lax`는 페이지 이동(GET)에는 쿠키를 보내기 때문에, **GET으로 상태를 바꾸는 API는 SameSite로도 보호받지 못합니다.** Spring Security의 CSRF 보호도 GET 요청은 검사하지 않습니다.

    ```java
    // ❌ GET으로 삭제: <img src="https://shop.com/api/users/1/delete"> 만으로 공격 가능
    @GetMapping("/{userId}/delete")
    public ApiResponse<Void> delete(@PathVariable Long userId) { ... }
    
    // ✅ 상태 변경은 POST, PUT, DELETE로만
    @DeleteMapping("/{userId}")
    public ApiResponse<Void> delete(@PathVariable Long userId) { ... }
    ```


### AI로 검증하기

CSRF는 **설정 한 줄**보다 "**인증 방식과 CSRF 설정의 조합**"이 핵심이므로, AI에게도 조합을 함께 확인하도록 질문합니다.

```
[역할] 너는 Spring Security 설정을 점검하는 보안 담당자야.
[범위] SecurityFilterChain 설정 클래스, application.yml의 세션/쿠키 설정, 모든 Controller의 매핑 어노테이션.
[기준] 1) 인증 방식이 세션/쿠키 기반인지, 헤더 토큰 기반인지 먼저 판단해줘.
      2) 그 인증 방식에서 csrf 비활성화가 안전한지 판단해줘.
      3) @GetMapping 중 데이터를 생성/수정/삭제하는 메서드가 있는지 찾아줘.
[출력] 인증 방식 판단 근거 | CSRF 설정 위치 | 위험 여부 | 수정안
```

- **④ 검증 포인트**: AI가 "JWT를 사용하므로 안전하다"고 답했다면, **그 JWT가 헤더로 전달되는지, 쿠키로 전달되는지** 직접 확인해야 합니다. 쿠키로 전달된다면 판단이 완전히 바뀝니다.
    - 확인 방법: 브라우저 개발자 도구의 **Network 탭**에서 로그인 후 요청을 열어, 인증 정보가 `Cookie` 헤더에 있는지 `Authorization` 헤더에 있는지 직접 봅니다.
- **⑤ 테스트 고정**: `spring-security-test`의 `csrf()`를 사용하여, **토큰이 없는 요청은 거부되는지** 테스트로 고정합니다.

    ```java
    // build.gradle: testImplementation 'org.springframework.security:spring-security-test'
    
      @Test
      @DisplayName("CSRF 토큰 없이 상태 변경 요청을 보내면 403으로 거부된다")
      void updateEmail_should_return403_when_noCsrfToken() throws Exception {
        mockMvc.perform(post("/api/users/me/email")
                .with(user(loginUser)) // 로그인은 되어 있지만 (세션 쿠키는 있지만)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"attacker@evil.com\"}"))
            .andExpect(status().isForbidden());
      }
    
      @Test
      @DisplayName("CSRF 토큰을 포함하면 정상 처리된다")
      void updateEmail_should_succeed_when_csrfTokenIncluded() throws Exception {
        mockMvc.perform(post("/api/users/me/email")
                .with(user(loginUser))
                .with(csrf()) // 테스트용 유효한 CSRF 토큰 첨부
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"new@example.com\"}"))
            .andExpect(status().isOk());
      }
    ```

    - **`user(loginUser)`**: 실제 로그인 과정 없이, **지정한 사용자가 인증된 것처럼** 요청을 보냅니다. 컨트롤러가 `@AuthenticationPrincipal LoginUser`로 로그인 사용자를 받으므로, 테스트에서도 DB에 저장한 회원으로 만든 `LoginUser`를 넣어줍니다. 인증 실패(401)와 CSRF 거부(403)를 구분해서 검증하기 위해 필요합니다.
    - **`csrf()`**: `user()`와 함께 `SecurityMockMvcRequestPostProcessors`에서 static import하며, 요청에 **유효한 CSRF 토큰을 넣어줍니다.** 두 테스트를 함께 두면 "토큰이 없으면 거부, 있으면 통과"라는 동작이 모두 고정됩니다.
    - 이 테스트는 누군가 다시 `.csrf(disable)`을 추가하면 첫 번째 테스트가 **즉시 실패**하므로, 습관적인 비활성화를 막는 안전장치가 됩니다.

---

## 5. CORS: 열어준 만큼만 열려야 한다 🌐

### CORS란?

- **CORS(Cross-Origin Resource Sharing, 교차 출처 리소스 공유**)란, 1장에서 배운 **SOP의 제한을 "선택적으로 완화**"하는 규칙입니다.
- 프론트엔드(`https://shop.com`)와 API 서버(`https://api.shop.com`)는 출처가 다르기 때문에, 기본적으로 브라우저는 프론트엔드가 API 응답을 읽지 못하게 막습니다. 서버가 응답 헤더로 "**이 출처는 내 응답을 읽어도 된다**"고 허락해주는 것이 CORS입니다.

```
Access-Control-Allow-Origin: https://shop.com      ← 이 출처의 응답 읽기를 허용
Access-Control-Allow-Credentials: true             ← 쿠키를 포함한 요청의 응답도 허용
```

- **`Access-Control-Allow-Origin`**: 응답을 읽어도 되는 출처를 지정합니다. 브라우저는 요청을 보낸 페이지의 출처와 이 값이 일치할 때만 응답을 자바스크립트에 넘겨줍니다.
- **`Access-Control-Allow-Credentials`**: 쿠키를 포함한 요청(프론트엔드에서 `fetch(url, { credentials: 'include' })`로 보낸 요청)의 응답도 읽을 수 있게 허용합니다. 브라우저는 이 값이 `true`일 때 `Allow-Origin`이 인 응답을 **거부**합니다. "쿠키를 포함한 응답을 아무 사이트나 읽게 하는 것"은 너무 위험하기 때문입니다.
- **가장 중요한 오해**: CORS는 서버를 **지켜주는 방어막이 아닙니다.** 오히려 SOP라는 방어막에 **구멍을 뚫어주는 설정**입니다. 따라서 CORS 설정이 잘못되면, 브라우저가 원래 막아주던 공격이 **허용**되어 버립니다.
- 또한 CORS는 **브라우저만 확인하는 규칙**입니다. Postman이나 curl로 보내는 요청은 CORS 설정과 관계없이 그대로 처리됩니다. 따라서 CORS로 API 접근을 통제할 수 없으며, **인증과 인가는 별도로 반드시 필요**합니다.

<aside>
💡

아파트 출입 명단에 비유해 봅시다.

아파트 공동 현관(SOP)은 기본적으로 외부인의 출입을 막습니다. CORS는 경비실에 맡겨두는 "**출입 허용 명단**"입니다. 명단에 "택배 기사님", "가족"을 적어두면 그 사람들만 들어올 수 있습니다. 그런데 귀찮다고 명단에 "**누구든지(*)**"라고 적어둔다면, 공동 현관은 있으나 마나가 됩니다.

</aside>

### 단순 요청과 Preflight 요청

브라우저는 다른 출처로 요청을 보낼 때, 요청의 종류에 따라 두 가지 방식으로 동작합니다.

| **구분** | **조건** | **동작** |
| --- | --- | --- |
| **단순 요청 (Simple Request)** | `GET`, `HEAD`, `POST` 중 하나이고, `Content-Type`이 `application/x-www-form-urlencoded`, `multipart/form-data`, `text/plain` 중 하나 | 요청을 **바로 보내고**, 응답을 받은 뒤 CORS 헤더를 보고 읽을지 결정 |
| **Preflight 요청** | `PUT`, `DELETE`이거나, `Content-Type: application/json`이거나, `Authorization` 같은 커스텀 헤더가 있는 경우 | 본 요청 전에 `OPTIONS` 요청으로 **먼저 허락을 받고**, 허락되면 본 요청을 보냄 |
- 단순 요청은 **요청이 서버에 도착해 실행된 뒤**에 응답만 막힙니다. 4장의 CSRF 폼 공격이 CORS로 막히지 않는 이유가 바로 이것입니다. 폼 전송은 단순 요청이기 때문입니다.

### CSRF vs. CORS: 무엇이 다른가?

이름도 비슷하고 둘 다 "다른 출처"와 관련되어 있어 가장 많이 혼동하는 개념입니다.

| **구분** | **CSRF** | **CORS** |
| --- | --- | --- |
| **정체** | **공격** 기법 | 브라우저의 **보안 정책(을 완화하는 설정)** |
| **공격자의 목적** | 사용자 몰래 **요청을 실행**시키는 것 (응답은 필요 없음) | 다른 출처에서 **응답을 읽어가는 것** |
| **방어 수단** | CSRF 토큰, SameSite 쿠키 | **허용 Origin을 최소한으로 명시** |
| **잘못 설정하면** | CSRF 보호를 꺼서 요청 위조에 노출됨 | 허용 범위를 넓혀 **개인정보 응답이 유출**됨 |
| **관계** | CORS를 엄격하게 설정해도 **CSRF는 막을 수 없음** (폼 전송은 CORS 검사 대상이 아님) | CSRF 토큰이 있어도 **잘못된 CORS 설정의 응답 유출은 막을 수 없음** |
- 결론적으로, 두 가지는 **서로를 대체할 수 없으며 각각 설정해야 합니다.**
- 한 가지 더 주의할 점은, CORS가 너무 넓게 열려 있으면 **CSRF 토큰까지 위험해진다**는 것입니다. 공격자의 사이트가 우리 서버의 응답을 읽을 수 있다면, 응답에 담긴 CSRF 토큰도 읽어서 요청에 넣을 수 있기 때문입니다.

### 실제 사고 사례

- **비트코인 거래소의 CORS 설정 오류 (2016)**
    - 보안 연구원 James Kettle은 2016년 발표한 연구("Exploiting CORS Misconfigurations for Bitcoins and Bounties")에서, 여러 비트코인 거래소와 유명 서비스가 **요청의 `Origin` 헤더 값을 그대로 `Access-Control-Allow-Origin`에 복사해 돌려주고, 쿠키 포함 요청까지 허용**하고 있음을 밝혔습니다.
    - 이 설정에서는 공격자의 사이트에 방문하는 것만으로, 공격자의 스크립트가 **로그인된 사용자의 계정 정보와 API 키를 읽어갈 수 있었습니다.** 연구원은 일부 거래소에서 실제로 **사용자의 자산을 옮길 수 있는 수준의 정보**를 얻을 수 있음을 확인했습니다.
    - 개발자가 "모든 출처를 허용하고 싶은데 와 credentials를 함께 쓸 수 없으니, Origin을 그대로 돌려주자"는 **편의를 위한 우회**가 원인이었습니다.

### 취약한 설정 (Spring)

**1. 와일드카드 패턴 + credentials 허용**

```java
@Configuration
public class WebConfig implements WebMvcConfigurer {

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/**")
        .allowedOriginPatterns("*") // ❌ 모든 출처 허용
        .allowedMethods("*")
        .allowCredentials(true);    // ❌ 쿠키 포함 요청의 응답까지 모든 출처에 허용
  }
}
```

- Spring은 `allowedOrigins("*")`와 `allowCredentials(true)`를 함께 쓰면 **애플리케이션 실행 시 예외를 던져** 이 위험한 조합을 막아줍니다.
- 그런데 `allowedOriginPatterns("*")`는 이 검사를 통과합니다. 에러를 없애려고 검색해서 찾은 이 코드가, **사례의 "Origin 그대로 돌려주기"와 똑같은 효과**를 냅니다.
- `allowedOriginPatterns`는 원래 `https://*.shop.com`처럼 **우리 소유의 하위 도메인을 묶어서 허용**하기 위한 기능입니다. 패턴 자체가 나쁜 것이 아니라,  하나로 **모든 출처를 허용**하는 것이 문제입니다.

**2. Origin 헤더를 그대로 반사**

```java
// ❌ 직접 만든 필터에서 요청의 Origin을 검증 없이 응답에 복사
response.setHeader("Access-Control-Allow-Origin", request.getHeader("Origin"));
response.setHeader("Access-Control-Allow-Credentials", "true");
```

- 검증을 추가하더라도 **문자열 비교를 허술하게 하면** 같은 문제가 생깁니다. Kettle의 연구에서도 아래와 같은 실수가 함께 발견되었습니다.
    - `origin.endsWith("shop.com")` → 공격자가 `https://evilshop.com`을 등록하면 통과합니다.
    - `origin.contains("shop.com")` → `https://shop.com.evil.com`이 통과합니다.
    - `"null"` Origin 허용 → 샌드박스 iframe 등에서 보낸 요청은 `Origin: null`로 전송되므로, 공격자가 이를 이용할 수 있습니다.
- 그래서 허용 Origin은 **전체 문자열을 정확히 일치**시키는 목록 방식으로 관리하는 것이 가장 안전합니다.

### 안전한 설정

```java
@Configuration
public class WebConfig implements WebMvcConfigurer {

  // 환경(local, dev, prod)마다 허용할 출처가 다르므로 설정 파일에서 주입받는다
  @Value("${cors.allowed-origins}")
  private String[] allowedOrigins;

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/api/**")
        .allowedOrigins(allowedOrigins)                       // ✅ 허용할 출처를 명시적으로 나열
        .allowedMethods("GET", "POST", "PUT", "DELETE")       // ✅ 필요한 메서드만
        .allowCredentials(true)
        .maxAge(3600);                                        // Preflight 결과 캐시 시간(초)
  }
}
```

```yaml
# application-prod.yml
cors:
  allowed-origins: https://shop.com,https://admin.shop.com
```

- 쉼표로 구분한 값은 Spring이 `String[]`로 자동 변환해 줍니다. 로컬 개발용 `application-local.yml`에는 `http://localhost:3000`처럼 **개발 환경의 출처만** 적어두고, 운영 설정에는 절대 섞지 않습니다.
- **Preflight 요청**: 브라우저는 `PUT`, `DELETE`나 `Content-Type: application/json`처럼 "단순하지 않은" 요청을 보내기 전에, 먼저 `OPTIONS` 메서드로 **"이 요청 보내도 되나요?"라고 사전 확인**을 합니다. 서버의 CORS 설정이 이 사전 요청에 대한 허락 여부를 결정합니다. `maxAge(3600)`은 이 확인 결과를 1시간 동안 캐시하여, 매 요청마다 사전 요청이 발생하지 않도록 합니다.
- **Spring Security를 사용한다면** `http.cors(Customizer.withDefaults())`를 추가해야 Security 필터 단계에서도 CORS 설정이 적용됩니다. 설정이 **여러 곳에 흩어져 있으면 서로 충돌**할 수 있으므로, 한 곳에서 관리하는 것이 좋습니다.

Spring Security를 사용하는 프로젝트라면, 아래처럼 `CorsConfigurationSource` 빈 하나로 CORS 설정을 모으는 방법을 권장합니다.

```java
@Bean
public CorsConfigurationSource corsConfigurationSource() {
  CorsConfiguration config = new CorsConfiguration();
  config.setAllowedOrigins(List.of(allowedOrigins));                         // ✅ 정확히 일치하는 출처만
  config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
  config.setAllowedHeaders(List.of("Content-Type", "Authorization", "X-XSRF-TOKEN"));
  config.setAllowCredentials(true);
  config.setMaxAge(3600L);

  UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
  source.registerCorsConfiguration("/api/**", config);
  return source;
}

@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
  http.cors(Customizer.withDefaults()); // 위의 CorsConfigurationSource 빈을 사용
  // ...
  return http.build();
}
```

- `CorsConfiguration`을 직접 만들면 기본으로 허용되는 헤더가 없으므로, 프론트엔드가 보내는 헤더(`Content-Type`, `Authorization` 등)를 **`setAllowedHeaders`로 명시**해야 Preflight가 통과합니다.

### AI로 검증하기

CORS 설정은 `WebMvcConfigurer`, 컨트롤러의 `@CrossOrigin`, Spring Security 설정, 직접 만든 필터 등 **여러 곳에 흩어져 있을 수 있습니다.** AI의 강점인 "전체 코드 훑어보기"를 활용합니다.

```
[역할] 너는 Spring Boot CORS 설정을 점검하는 보안 담당자야.
[범위] 프로젝트 전체에서 CORS와 관련된 모든 설정 위치를 먼저 목록으로 찾아줘.
      (WebMvcConfigurer, @CrossOrigin, CorsConfigurationSource, Access-Control-* 헤더를 직접 다루는 코드, application*.yml)
[기준] 1) 허용 Origin에 *, 패턴, 요청 Origin 반사가 있는지
      2) allowCredentials(true)와 넓은 Origin 허용이 함께 쓰이는지
      3) 여러 설정이 충돌하지 않는지
[출력] 위치 | 현재 설정 | 위험 이유 | 수정안
```

- "먼저 목록으로 찾아줘"라고 요청하는 이유는, 설정 위치를 하나라도 놓치면 나머지를 아무리 잘 고쳐도 소용이 없기 때문입니다. 특히 컨트롤러 하나에만 붙어 있는 `@CrossOrigin(origins = "*")`는 눈에 잘 띄지 않습니다.
- **④ 검증 포인트**: AI가 찾은 설정 외에, Postman으로 `Origin: https://evil.com` 헤더를 붙여 요청을 보내고, 응답의 `Access-Control-Allow-Origin` 헤더를 **직접 확인**합니다.
    - 응답에 `Access-Control-Allow-Origin: https://evil.com`이 돌아온다면, 어딘가에서 Origin을 반사하고 있다는 뜻이므로 **취약점이 재현된 것**입니다.
    - 헤더가 없거나 `403`이 돌아온다면 안전하게 거부되고 있는 것입니다.
- **⑤ 테스트 고정**

    ```java
      @Test
      @DisplayName("허용되지 않은 출처의 Preflight 요청은 거부된다")
      void preflight_should_beRejected_when_originNotAllowed() throws Exception {
        mockMvc.perform(options("/api/orders")
                .header("Origin", "https://evil.com")
                .header("Access-Control-Request-Method", "POST"))
            .andExpect(status().isForbidden());
      }
    
      @Test
      @DisplayName("허용된 출처의 Preflight 요청은 해당 출처를 응답 헤더에 담아 허용한다")
      void preflight_should_beAllowed_when_originAllowed() throws Exception {
        mockMvc.perform(options("/api/orders")
                .header("Origin", "https://shop.com")
                .header("Access-Control-Request-Method", "POST"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "https://shop.com"));
      }
    ```

    - `options()`로 `Origin`과 `Access-Control-Request-Method` 헤더를 함께 보내면, 브라우저가 보내는 **Preflight 요청을 그대로 흉내** 낼 수 있습니다. Spring은 허용되지 않은 출처의 Preflight를 `403`으로 거부합니다.
    - 테스트 환경에서도 `cors.allowed-origins` 값이 필요하므로, `src/test/resources/application.yml`에 `https://shop.com`을 설정해 둡니다.

---

## 6. 백도어: 정문이 아닌 뒷문 🚪

### 백도어란?

- **백도어(Backdoor**)란, **정상적인 인증 절차를 우회하여 시스템에 접근할 수 있도록 숨겨진 통로**입니다.
- 개발 중 편의를 위해 만든 **디버그용 기능이 운영까지 남아 있는 경우**도 있고, **악의적으로 심어진 경우**도 있으며, 최근에는 우리가 사용하는 **외부 라이브러리를 통해 들어오는 경우(공급망 공격**)가 가장 위협적입니다.
- 백도어가 특히 위험한 이유는, 일반적인 취약점과 달리 **"정상 기능처럼 보이도록" 만들어져 있다**는 점입니다. 코드 리뷰나 기능 테스트로는 잘 드러나지 않습니다.

<aside>
💡

건물에 비유하면, 정문에는 최신 출입 통제 시스템과 경비원을 배치했는데, **공사 때 쓰던 뒷문이 잠기지 않은 채 남아 있는 것**과 같습니다. 정문 보안이 아무리 튼튼해도 뒷문 하나면 충분합니다. 더 무서운 경우는, 건물에 들여온 **가구 안에 누군가 몰래 출입 카드를 숨겨둔 경우**입니다. 우리가 직접 만든 것이 아니기 때문에 의심조차 하지 않습니다.

</aside>

### 실제 사고 사례

- **Juniper ScreenOS 하드코딩 비밀번호 (2015, CVE-2015-7755)**
    - 네트워크 보안 장비 업체 Juniper의 방화벽 운영체제 코드에서, **특정 비밀번호를 입력하면 어떤 계정으로든 관리자 로그인이 되는** 코드가 발견되었습니다.
    - 그 비밀번호는 디버그 메시지처럼 보이는 문자열로 위장되어 있었고, 소스 코드를 그냥 읽어서는 눈치채기 어려웠습니다. **보안 장비 자체에 백도어**가 있었다는 점에서 큰 충격을 주었습니다.
- **event-stream 악성 코드 삽입 (npm, 2018)**
    - 주간 다운로드가 수백만 건에 달하던 JavaScript 라이브러리 `event-stream`의 원작자가 관리를 넘기자, 새 관리자가 **악성 코드가 담긴 의존성을 추가**했습니다.
    - 이 코드는 특정 **비트코인 지갑 앱**에서만 동작하여 사용자의 지갑 정보를 탈취하도록 설계되어, 수개월 동안 발견되지 않았습니다.
    - 악성 코드는 `event-stream` 자체가 아니라 **그 라이브러리가 새로 추가한 하위 의존성**에 들어 있었습니다. 우리가 직접 추가하지 않은 **간접 의존성(Transitive Dependency)**도 점검 대상이라는 것을 보여준 사례입니다.
- **xz utils 백도어 (2024, CVE-2024-3094)**
    - 리눅스 시스템 대부분에 설치된 압축 라이브러리 `xz`에, 공격자가 **약 2년에 걸쳐 기여자로 신뢰를 쌓은 뒤** 백도어를 심었습니다. 이 백도어는 SSH 원격 접속 인증을 우회할 수 있도록 설계되었습니다.
    - 한 개발자가 **SSH 로그인이 평소보다 약 0.5초 느려진 것**을 이상하게 여겨 조사하다가 우연히 발견했고, 다행히 주요 리눅스 배포판의 정식 버전에 퍼지기 직전에 막을 수 있었습니다.

### 백엔드에서 마주치는 백도어 유형

**1. 명세에 없는 디버그/관리용 엔드포인트**

```java
@RestController
@RequiredArgsConstructor
public class DebugController {

  private final UserRepository userRepository;

  // ❌ "개발할 때만 쓰려고" 만든 API. API 명세서에는 없지만 운영 서버에서도 호출 가능
  @GetMapping("/internal/debug/users")
  public List<User> dumpAllUsers(@RequestParam String key) {
    if (!"sparta-debug-2026".equals(key)) {
      throw new ServiceException(ServiceExceptionCode.FORBIDDEN);
    }
    return userRepository.findAll(); // 엔티티 그대로 반환 → 비밀번호 해시까지 노출
  }
}
```

- **"키로 막았으니 괜찮다"는 생각이 함정입니다.**
    - 키가 **코드에 그대로 적혀 있어** 저장소에 접근할 수 있는 모든 사람이 알 수 있고, 빌드된 jar 파일을 디컴파일해도 보입니다.
    - 키가 **쿼리 파라미터(`?key=...`)로 전달**되므로 웹 서버 접근 로그, 프록시 로그, 브라우저 기록에 그대로 남습니다.
    - URL 경로가 `/internal/`이라도 **외부에서 호출이 막혀 있는 것은 아닙니다.** 이름만 internal일 뿐 다른 API와 똑같이 열려 있습니다.
- **조치**: 운영 코드에서 **삭제하는 것이 원칙**입니다. 관리 기능이 정말 필요하다면 명세에 정식으로 추가하고, **관리자 권한 인증**(7장)을 적용한 API로 만듭니다.

**2. 하드코딩된 마스터 계정**

```java
public boolean authenticate(String email, String rawPassword) {
  // ❌ "비밀번호를 잊어버렸을 때를 대비한" 마스터 비밀번호
  if ("Sparta!Master#2026".equals(rawPassword)) {
    return true;
  }
  User user = userRepository.findByEmail(email).orElseThrow(...);
  return passwordEncoder.matches(rawPassword, user.getPasswordHash());
}
```

- 이 비밀번호 하나로 **모든 사용자 계정에 로그인**할 수 있습니다. 비밀번호를 아무리 복잡하게 만들어도, 코드를 본 사람이라면 누구나 알 수 있으므로 의미가 없습니다.
- 사례의 Juniper 백도어와 같은 구조입니다. 이런 코드는 로그에도 남지 않아 **공격을 당해도 알아차리기 어렵습니다.**
- **조치**: 즉시 삭제합니다. 비밀번호를 잊어버린 경우를 대비해야 한다면, 이메일 인증을 거치는 **정식 비밀번호 재설정 기능**을 만들어야 합니다.

**3. 의심스러운 의존성과 AI가 만들어낸 가짜 패키지**

- `build.gradle`에 **목적을 알 수 없는 라이브러리**가 추가되어 있거나, 이름이 유명 라이브러리와 **한 글자만 다른 경우**(타이포스쿼팅)를 주의해야 합니다.
- **AI 시대의 새로운 위험**: AI 코딩 도구는 가끔 **존재하지 않는 라이브러리 이름을 그럴듯하게 만들어내기도** 합니다. 공격자는 AI가 자주 지어내는 이름을 미리 조사해 **그 이름으로 악성 패키지를 등록**해 둡니다. AI가 추천한 의존성을 확인 없이 추가하면, 공격자의 코드를 직접 설치하는 셈이 됩니다. 이 공격을 타이포스쿼팅에 빗대어 **슬롭스쿼팅(Slopsquatting)**이라고 부르기도 합니다.
- **간접 의존성도 확인합니다**: `build.gradle`에 적힌 라이브러리는 각자 또 다른 라이브러리를 끌어옵니다. `./gradlew dependencies` 명령으로 **실제로 설치되는 전체 의존성 트리**를 확인할 수 있습니다.
- **도구의 도움을 받습니다**: GitHub의 **Dependabot**은 알려진 취약점이 있는 의존성을 자동으로 알려주고, **OWASP Dependency-Check** Gradle 플러그인은 빌드 시 의존성의 알려진 취약점(CVE)을 검사합니다. AI 점검과 함께 사용하면 놓치는 부분을 줄일 수 있습니다.

### AI로 검증하기

백도어는 **"있어야 할 것"과 "실제로 있는 것"의 차이**에서 드러납니다. AI에게 전체 목록을 만들게 하고, 사람이 **명세와 비교**하는 방식이 효과적입니다.

**1. 엔드포인트 목록 vs. API 명세 비교**

```
[역할] 너는 Spring Boot 애플리케이션의 보안 감사 담당자야.
[범위] src/main/java 전체의 @RestController, @Controller 클래스.
[작업] 1) 모든 엔드포인트를 "HTTP 메서드 | URL | 컨트롤러.메서드 | 인증 필요 여부" 표로 정리해줘.
      2) 그 중 이름에 debug, internal, admin, test, temp가 들어가거나, 하드코딩된 키/비밀번호를 비교하는 코드를 따로 표시해줘.
      3) 코드 전체에서 비밀번호/토큰을 문자열 리터럴과 직접 비교하는 곳을 찾아줘.
```

- AI가 만든 목록을 **Swagger(API 명세)와 한 줄씩 비교**합니다. 명세에 없는 엔드포인트는 **누가, 왜 만들었는지** 반드시 확인합니다.
- 3번 요청처럼 "**문자열 리터럴과 직접 비교하는 곳**"을 찾게 하면, 이름으로 위장된 마스터 비밀번호도 찾아낼 수 있습니다. 이름(`debug`, `admin`)만으로 찾으면 Juniper 사례처럼 평범한 이름으로 숨겨둔 코드를 놓칩니다.

**2. 의존성 점검**

```
[범위] build.gradle의 dependencies 블록.
[작업] 각 의존성에 대해 "그룹:이름:버전 | 용도 | 프로젝트 코드에서 실제로 사용하는 곳" 을 정리하고,
      코드에서 사용하지 않는 의존성과 이름이 잘 알려진 라이브러리와 유사한 의존성을 표시해줘.
```

- **④ 검증 포인트**: AI가 "널리 쓰이는 라이브러리"라고 설명한 의존성도 **Maven Central에서 직접 검색**하여 실제로 존재하는지, 최근까지 관리되고 있는지 확인합니다. AI가 지어낸 이름일 수 있기 때문입니다.
    - Maven Central에서 확인할 것: **그룹 ID가 공식 조직의 것인지**, 최근 배포일, 사용하는 프로젝트 수, 공식 GitHub 저장소 링크가 있는지.
- **git 이력 활용**: `git log -p -- build.gradle`로 **의존성이 언제, 누구에 의해 추가되었는지** 확인할 수 있습니다. 리뷰 없이 추가된 의존성은 다시 검토합니다.
- **사용하지 않는 의존성은 제거합니다.** 쓰지 않는 라이브러리도 설치되어 있는 한 공격 경로가 될 수 있고, 업데이트 대상만 늘립니다.

---

## 7. 우리 프로젝트 점검하기: 실제 코드 속 취약점 🔍

이제 같은 플로우로 **우리 프로젝트의 실제 코드**를 점검합니다. 각 항목은 **실제 사고 사례 → AI 점검 프롬프트 → 발견된 코드 → 왜 위험한가 → 수정 코드** 순서로 살펴봅니다.

### 하드코딩된 비밀키

- **실제 사고 사례: Uber 데이터 유출 (2016)**
    - Uber 개발자들이 사용하던 GitHub 저장소에 **클라우드(AWS) 접속 키가 코드에 그대로 포함**되어 있었습니다. 공격자는 이 키로 클라우드 저장소에 접근해 **약 5,700만 명**의 승객과 운전자 정보를 빼냈습니다.
- **AI 점검 프롬프트**

    ```
    [범위] src/main/resources/application*.yml, src/main/java 전체.
    [기준] 비밀번호, API 키, 시크릿 키, 토큰이 환경 변수가 아닌 값으로 직접 작성된 곳을 찾아줘.
    [출력] 파일:라인 | 키 이름 | 값은 앞 4자리만 보여주고 나머지는 **** 처리 | 수정안
    ```

    - 출력에서 **값을 가리도록 요청**하는 이유는, AI의 응답이 대화 기록이나 화면 공유, 리포트를 통해 다시 노출되는 것을 막기 위해서입니다.
- **발견된 코드 (`application.yml`)**

    ```yaml
    spring:
      datasource:
        username: root
        password: root                  # ❌ DB 비밀번호가 코드 저장소에 그대로
    
    toss:
      payments:
        secret-key: test_sk_****        # ❌ 결제 시크릿 키가 코드 저장소에 그대로
    ```

- **왜 위험한가**: 코드 저장소에 접근할 수 있는 **모든 사람(퇴사자, 외주 인력, 유출된 저장소를 본 공격자**)이 결제 시스템과 DB에 접근할 수 있습니다.
    - `test_sk_`로 시작하는 테스트 키라도 안심할 수 없습니다. 테스트 키가 저장소에 있다는 것은 **운영 키도 같은 방식으로 관리될 가능성**이 높다는 신호이고, 테스트 환경의 결제 내역이나 가맹점 정보가 노출될 수도 있습니다.
- **수정 코드**

    ```yaml
    spring:
      datasource:
        username: ${DB_USERNAME}
        password: ${DB_PASSWORD}        # ✅ 실행 환경의 환경 변수에서 주입
    
    toss:
      payments:
        secret-key: ${TOSS_SECRET_KEY}
    ```

- **환경 변수는 어떻게 설정하나요?**
    - **로컬 개발**: IntelliJ의 Run Configuration에서 **Environment variables** 항목에 입력하거나, 터미널에서 `export DB_PASSWORD=...` 후 실행합니다. 값을 `.env` 파일에 모아 관리한다면 **반드시 `.gitignore`에 추가**합니다.
    - **운영 배포**: 서버의 환경 변수나 클라우드의 비밀 관리 서비스(AWS Secrets Manager 등), CI/CD의 Secrets 기능(GitHub Actions Secrets 등)으로 주입합니다.
    - `${DB_PASSWORD:root}`처럼 **기본값을 적어두면 결국 하드코딩과 같습니다.** 비밀 값에는 기본값을 두지 않아, 환경 변수가 없으면 애플리케이션이 실행되지 않도록 합니다.
- **커밋 전에 막는 방법**: **gitleaks** 같은 비밀키 탐지 도구를 커밋 전에 실행하거나, GitHub의 **Secret scanning / Push protection** 기능을 켜두면 비밀키가 포함된 커밋을 자동으로 잡아낼 수 있습니다.

<aside>
💡

**파일에서 지운다고 끝이 아닙니다.**

한 번 커밋된 비밀키는 **git 이력에 영원히 남아 있습니다.** `git log -p`만으로 누구든 과거의 키를 볼 수 있습니다. 비밀키가 커밋된 것을 발견했다면, 코드를 수정하는 것보다 먼저 **해당 키를 폐기하고 새로 발급**해야 합니다.

`git filter-repo` 같은 도구로 이력에서 키를 지울 수는 있지만, 이미 누군가 저장소를 복제(clone)했다면 그 복사본에는 키가 남아 있습니다. 그래서 이력 정리는 **키를 교체한 다음에 하는 보조 조치**입니다.

</aside>

### 비밀번호 평문 저장

- **실제 사고 사례: RockYou 유출 (2009)**
    - 소셜 게임 서비스 RockYou는 SQL 인젝션 공격으로 DB가 유출되었는데, **약 3,200만 개의 비밀번호가 암호화 없이 평문으로** 저장되어 있었습니다.
    - 이 비밀번호 목록은 지금도 **비밀번호 대입 공격(사전 공격)의 기본 사전**으로 쓰이고 있습니다. 사람들은 여러 사이트에 같은 비밀번호를 쓰기 때문에, 한 사이트의 유출이 **다른 사이트의 계정 탈취**로 이어집니다.
    - 이 사례는 **SQL 인젝션(3장)과 평문 저장이 결합**되어 피해가 커진 경우입니다. 하나의 취약점이 뚫려도 다음 방어선이 있었다면 피해를 크게 줄일 수 있었습니다.
- **AI 점검 프롬프트**

    ```
    [범위] User 엔티티, UserService, 비밀번호를 저장하거나 비교하는 모든 코드.
    [기준] 비밀번호가 평문으로 저장되거나, MD5/SHA-1/SHA-256 같은 빠른 해시를 직접 사용하거나, equals()로 비교하는 곳.
    ```

- **발견된 코드 (`UserService.java`)**

    ```java
      @Transactional
      public void create(UserCreateRequest request) {
        userRepository.save(User.builder()
            .name(request.getName())
            .email(request.getEmail())
            .passwordHash(request.getPassword()) // ❌ TODO: 패스워드 암호화 필요
            .build());
      }
    ```

- **왜 위험한가**: 필드 이름은 `passwordHash`이지만 **실제로는 평문**이 저장됩니다. DB가 한 번이라도 유출되면 모든 사용자의 비밀번호가 그대로 노출됩니다. **TODO 주석은 보안 조치가 아닙니다.**
- **왜 SHA-256 같은 해시도 안 되는가?** MD5, SHA-256은 원래 파일 무결성 확인처럼 **빠르게 계산하기 위해 만든** 함수입니다. 빠르다는 것은 공격자에게도 유리합니다. 최신 GPU는 이런 해시를 **초당 수십억 번** 계산할 수 있어, 3장에서 본 숫자 10자리 비밀번호(100억 개)는 금방 모두 대입해볼 수 있습니다. 또한 같은 비밀번호는 항상 같은 해시가 나오므로, 미리 계산해둔 해시 목록(레인보우 테이블)으로 바로 원래 비밀번호를 찾을 수도 있습니다.
- **수정 코드**: 5주차에서 배운 `BCryptPasswordEncoder`를 사용합니다. BCrypt는 **솔트(Salt**)를 자동으로 추가하고, **의도적으로 느리게** 동작하여 대입 공격을 어렵게 만듭니다.

    ```java
    @Configuration
    public class PasswordConfig {
    
      @Bean
      public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
      }
    }
    ```

    ```java
      @Transactional
      public void create(UserCreateRequest request) {
        userRepository.save(User.builder()
            .name(request.getName())
            .email(request.getEmail())
            .passwordHash(passwordEncoder.encode(request.getPassword())) // ✅ BCrypt 해시로 저장
            .build());
      }
    ```

- **BCrypt의 두 가지 핵심**
    - **솔트(Salt)**: 해시를 만들 때마다 **무작위 값을 섞습니다.** 그래서 같은 비밀번호 `password123`을 두 번 `encode()`해도 매번 다른 결과가 나오며, 미리 계산해둔 해시 목록이 쓸모없어집니다. 솔트는 결과 문자열 안에 함께 저장되므로 따로 관리할 필요가 없습니다.
    - **비용 계수(Cost Factor)**: 저장된 값은 `$2a$10$...` 형태인데, 여기서 `10`이 계산 난이도입니다. 값이 1 늘어날 때마다 계산 시간이 **2배**가 됩니다. 서버 성능이 좋아지면 이 값을 올려 공격자의 속도를 계속 늦출 수 있습니다.
- **함께 수정해야 하는 곳**
    - **로그인 로직**: 저장 방식이 바뀌었으므로, 로그인 시 비교도 `equals()`가 아니라 `passwordEncoder.matches(입력값, 저장된 해시)`로 바꿔야 합니다. 솔트 때문에 같은 비밀번호를 다시 `encode()`해서 비교하는 방식은 동작하지 않습니다.
    - **기존 데이터**: 이미 평문으로 저장된 사용자가 있다면, 일괄로 해시 값으로 변환하는 마이그레이션이 필요합니다. 수정 코드만 배포하면 **기존 사용자가 로그인하지 못하는** 문제가 생깁니다.

### 인가 누락과 IDOR

- **실제 사고 사례: First American Financial (2019)**
    - 미국의 대형 부동산 보험사 First American의 웹사이트에서, 문서 조회 URL의 **숫자(문서 번호)만 바꾸면 다른 사람의 문서를 볼 수 있는** 취약점이 발견되었습니다.
    - 로그인이나 권한 확인 없이 접근 가능했던 문서는 **약 8억 8,500만 건**으로, 은행 계좌 번호, 주민등록번호에 해당하는 사회보장번호 등이 포함되어 있었습니다.
    - 이처럼 **요청에 담긴 ID만 믿고 "이 사용자가 이 데이터에 접근할 권한이 있는가"를 확인하지 않는 취약점**을 **IDOR(Insecure Direct Object Reference**)라고 합니다.
- **인증과 인가는 다릅니다.**
    - **인증(Authentication)**: "당신은 **누구**인가?"를 확인합니다. 로그인이 대표적입니다.
    - **인가(Authorization)**: "당신은 이것을 **할 수 있는가**?"를 확인합니다. 로그인한 사용자라도 **남의 주문을 취소할 권한은 없습니다.**
    - IDOR는 인증은 되어 있지만 **인가가 빠진** 경우에 주로 발생합니다. "로그인한 사람만 호출할 수 있으니 안전하다"고 생각하기 쉽지만, 로그인한 공격자는 ID만 바꿔서 다른 사람의 데이터에 접근할 수 있습니다.
- **AI 점검 프롬프트**

    ```
    [범위] 모든 Controller와 해당 Service 메서드.
    [기준] 1) 인증 없이 호출 가능한 엔드포인트
          2) PathVariable 또는 RequestBody로 받은 사용자 ID/리소스 ID를 "로그인한 사용자 본인인지" 확인 없이 사용하는 곳
    [출력] HTTP 메서드 URL | 사용하는 ID 파라미터 | 소유자 확인 여부 | 수정안
    ```

- **발견된 코드**

    ```java
    // UserController: 누구나, 아무 회원이나 삭제 가능
    @DeleteMapping("{userId}")
    public ApiResponse<Void> delete(@PathVariable Long userId) { ... }
    
    // OrderRequest: 주문자 ID를 요청 Body에서 그대로 받음
    public class OrderRequest {
      @NotNull
      Long userId;   // ❌ 다른 사람의 ID를 넣으면 그 사람 이름으로 주문 가능
      ...
    }
    ```

- **왜 위험한가**: 3일차에 MockMvc로 작성한 주문 테스트를 떠올려 보세요. 요청 Body의 `userId`만 바꾸면 **다른 사용자의 이름으로 주문**이 생성됩니다. 클라이언트가 보낸 값은 절대 믿지 않는다는 **신뢰 경계 원칙**을 어긴 것입니다.
    - ID가 `1, 2, 3...`처럼 **순서대로 증가하는 숫자**라면, 공격자는 반복문 하나로 모든 사용자의 데이터를 차례로 시도해볼 수 있습니다. 사례의 First American도 문서 번호가 순차적이었습니다.
- **수정 코드**: "누구인가"는 요청 값이 아니라 **서버가 인증한 정보(SecurityContext**)에서 가져옵니다.

    ```java
    @PostMapping
    public ApiResponse<Void> order(
        @AuthenticationPrincipal LoginUser loginUser, // ✅ 서버가 인증한 사용자 정보
        @Valid @RequestBody OrderRequest request       // ✅ userId 필드 제거
    ) {
      orderService.order(loginUser.getId(), request);
      return ApiResponse.success();
    }
    ```

    - `@AuthenticationPrincipal`은 Spring Security가 로그인 시 저장해 둔 사용자 정보를 꺼내 줍니다. `LoginUser`는 5주차에 만든 `UserDetails` 구현 클래스를 가리키며, 프로젝트의 클래스 이름에 맞게 바꿔 사용합니다.

- **회원 삭제와 다른 리소스 접근도 같은 원칙으로 수정합니다.**

    ```java
    // ✅ 본인 탈퇴는 URL에서 ID를 받지 않고, 인증된 사용자 정보만 사용한다
    @DeleteMapping("/me")
    public ApiResponse<Void> deleteMe(@AuthenticationPrincipal LoginUser loginUser) {
      userService.delete(loginUser.getId());
      return ApiResponse.success();
    }
    ```

    ```java
    // ✅ 주문처럼 ID로 리소스를 다룰 때는, 서비스에서 소유자가 맞는지 확인한다
    @Transactional
    public void cancel(Long loginUserId, Long orderId) {
      Order order = orderRepository.findById(orderId)
          .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_ORDER));
    
      if (!order.getUser().getId().equals(loginUserId)) {
        throw new ServiceException(ServiceExceptionCode.FORBIDDEN); // 남의 주문이면 거부
      }
      order.cancel();
    }
    ```

    - **관리자만 다른 회원을 삭제할 수 있어야 한다면**, `@EnableMethodSecurity`를 설정하고 메서드에 `@PreAuthorize("hasRole('ADMIN')")`를 붙여 **역할 기반으로 제한**합니다.
    - 남의 리소스에 접근했을 때 `403` 대신 `404`를 반환하는 방법도 있습니다. "그런 주문은 존재한다"는 사실 자체를 공격자에게 알려주지 않기 위해서입니다. 팀의 에러 응답 정책에 맞춰 선택합니다.

### 에러 응답을 통한 정보 노출

- **AI 점검 프롬프트**

    ```
    [범위] @RestControllerAdvice, @ExceptionHandler가 있는 클래스.
    [기준] 클라이언트 응답에 ex.getMessage(), 스택 트레이스, SQL, 클래스명, 라이브러리 버전 등 내부 정보가 포함되는지.
    ```

- **발견된 코드 (`GlobalExceptionHandler.java`)**

    ```java
      @ExceptionHandler(Exception.class)
      public ResponseEntity<?> serverException(Exception ex) {
        return ApiResponse.serverError(SERVER_ERROR, ex.getMessage()); // ❌ 예외 메시지를 그대로 응답
      }
    ```

- **왜 위험한가**: 예상하지 못한 예외의 메시지에는 **테이블명, 컬럼명, 실행된 SQL, 내부 클래스 경로** 등이 포함될 수 있습니다. 공격자는 일부러 잘못된 요청을 보내 에러 메시지를 수집하고, 이를 **SQL 인젝션이나 알려진 취약점 공격의 지도**로 활용합니다.
    - 예를 들어 DB 제약 조건 위반 예외의 메시지에는 `Duplicate entry 'test@example.com' for key 'users.email'`처럼 **테이블과 컬럼 이름이 그대로** 담겨 있습니다. 3장의 `UNION` 공격에 필요한 테이블명과 컬럼명을 공격자에게 알려주는 셈입니다.
- **수정 코드**: 클라이언트에게는 **일반적인 메시지**만, 상세 내용은 **서버 로그**에만 남깁니다.

    ```java
      @ExceptionHandler(Exception.class)
      public ResponseEntity<?> serverException(Exception ex) {
        log.error("Unhandled exception", ex); // ✅ 상세 정보는 서버 로그에만
        return ApiResponse.serverError(SERVER_ERROR, "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해주세요.");
      }
    ```

- **예상한 예외와 예상하지 못한 예외를 구분합니다.**
    - `ServiceException`처럼 **우리가 직접 정의한 비즈니스 예외**는 `OUT_OF_STOCK_PRODUCT` 같은 에러 코드와, 사용자에게 보여주기 위해 작성한 메시지를 그대로 응답해도 됩니다.
    - `NullPointerException`, DB 예외처럼 **예상하지 못한 예외**는 메시지 내용을 통제할 수 없으므로, 위처럼 일반 메시지로 바꿔서 응답합니다.
- **디버깅이 어려워지지 않을까?** 응답과 로그에 같은 **오류 ID(trace ID)**를 함께 남겨두면, 사용자가 문의할 때 그 ID로 서버 로그에서 상세 내용을 바로 찾을 수 있습니다. 내부 정보는 숨기면서도 원인 추적은 가능해집니다.

### 설정 점검 체크리스트

코드가 안전해도 **설정 하나**로 문이 열릴 수 있습니다. 운영 배포 전 아래 항목을 AI와 함께 점검합니다.

| **점검 항목** | **위험한 설정** | **안전한 설정 (운영 환경)** |
| --- | --- | --- |
| **Actuator 노출** | `management.endpoints.web.exposure.include: "*"` | `health`, `info`만 노출. `heapdump`, `env`는 메모리 속 비밀키까지 노출됨 |
| **Swagger 노출** | `springdoc.swagger-ui.enabled: true` | 운영 프로필에서 `false`. 공격자에게 API 지도를 제공하지 않음 |
| **DB 연결 암호화** | `useSSL=false` | 운영 DB 연결은 `useSSL=true` |
| **에러 상세 노출** | `server.error.include-stacktrace: always` | `never` (기본값 유지) |
| **오래된 라이브러리** | 수년간 업데이트하지 않은 의존성 | 정기적으로 보안 패치 버전 확인 및 업데이트 |
- **Actuator**: 애플리케이션의 상태를 확인하는 관리용 엔드포인트입니다. 그중 `heapdump`는 **메모리 전체를 파일로 내려받게** 해주는데, 메모리에는 DB 비밀번호, API 키, 사용자 세션 정보가 들어 있습니다. `env`는 설정 값을 보여주며, Spring Boot 3부터는 값이 기본으로 가려지지만 설정을 바꾸면 그대로 노출됩니다. 운영에서는 `health`, `info`만 열어두고, 그 외 엔드포인트가 필요하면 **관리자 인증을 적용하거나 별도 포트로 분리**합니다.
- **Swagger**: 개발 중에는 편리하지만, 운영에서 열어두면 **모든 API의 URL, 파라미터, 응답 구조**를 공격자에게 친절하게 알려주게 됩니다.
- **DB 연결 암호화**: 암호화되지 않은 연결에서는 애플리케이션과 DB 사이를 오가는 쿼리와 결과가 네트워크에서 그대로 보입니다. MySQL Connector/J 8 이상에서는 `useSSL` 대신 `sslMode=REQUIRED` 같은 옵션을 사용합니다.
- **설정은 프로필로 나눠 관리합니다**: 개발용 설정은 `application-local.yml`, 운영용 설정은 `application-prod.yml`에 따로 두고, 운영 서버는 `spring.profiles.active=prod`로 실행합니다. 이렇게 하면 개발 편의를 위한 설정(Swagger 활성화 등)이 **운영에 섞여 들어가는 것**을 막을 수 있습니다.
- **실제 사고 사례: Equifax (2017)**
    - 미국 신용평가회사 Equifax는 웹 프레임워크 **Apache Struts의 알려진 취약점(CVE-2017-5638**)에 대한 보안 패치가 공개된 지 두 달이 지나도록 적용하지 않았고, 이 취약점을 통해 약 **1억 4,700만 명**의 개인정보가 유출되었습니다.
    - **취약점은 이미 알려져 있었고, 해결책도 있었습니다.** 문제는 "업데이트를 미룬 것"이었습니다. 의존성 점검은 한 번이 아니라 **주기적으로** 해야 하는 이유입니다.

---

## 8. 점검 결과 검증하고 우선순위 정하기 ⚖️

AI는 짧은 시간에 많은 결과를 내놓습니다. 모든 것을 한 번에 고칠 수는 없으므로, **진짜 문제를 가려내고 급한 것부터** 처리해야 합니다.

### 심각도 분류

심각도는 "**얼마나 쉽게 공격할 수 있는가(가능성)**"와 "**공격에 성공하면 피해가 얼마나 큰가(영향)**" 두 가지를 함께 보고 판단합니다. 업계에서는 이를 점수로 계산하는 **CVSS**라는 기준을 사용하기도 합니다. 이번 강의에서는 아래 4단계로 단순화하여 사용합니다.

| **심각도** | **기준** | **우리 프로젝트의 예** | **조치 시점** |
| --- | --- | --- | --- |
| **Critical** | 인증 없이 **원격에서 즉시** 데이터 유출·변조 가능 | SQL 인젝션, 하드코딩된 결제 시크릿 키, 디버그 엔드포인트 | **즉시** (배포 중단) |
| **High** | 조건이 필요하지만 **피해가 큰** 경우 | 비밀번호 평문 저장, IDOR, CORS 와일드카드 + credentials | 다음 배포 전 |
| **Medium** | 다른 취약점과 **결합되면 위험**해지는 경우 | 에러 메시지 노출, Swagger 운영 노출, 약한 비밀번호 정책 | 이번 스프린트 내 |
| **Low** | 직접적인 피해는 적지만 **개선이 필요한** 경우 | 잘못된 에러 메시지 문구, 사용하지 않는 의존성 | 백로그에 등록 |
- **같은 취약점도 맥락에 따라 심각도가 달라집니다.** 예를 들어 위 표의 SQL 인젝션이 Critical인 이유는 **누구나 호출할 수 있는 상품 검색 API**에 있기 때문입니다. 같은 코드가 관리자만 접근할 수 있는 API에 있다면 High로 판단할 수도 있습니다. 그래서 AI가 매긴 심각도는 참고만 하고, **최종 판단은 서비스 구조를 아는 사람**이 합니다.
- **Medium이라고 미뤄도 되는 것은 아닙니다.** 에러 메시지 노출은 단독으로는 피해가 작지만, SQL 인젝션과 결합되면 공격자에게 테이블 구조를 알려주는 역할을 합니다. 7장의 RockYou 사례처럼 **취약점은 서로 결합될 때 피해가 커집니다.**

### 오탐(False Positive) 가려내기

AI가 "위험"이라고 표시했지만 실제로는 안전한 경우를 판단하는 것이 사람의 중요한 역할입니다.

| **AI의 지적** | **실제 판단** | **판단 근거** |
| --- | --- | --- |
| "QueryDSL `contains()`에 SQL 인젝션 위험" | ✅ **오탐** | 내부적으로 `LIKE ?` 파라미터 바인딩 사용 |
| "`csrf().disable()`은 항상 위험" | ⚠️ **인증 방식에 따라 다름** | 헤더 토큰 인증이면 안전, 세션/쿠키 인증이면 위험 |
| "`@GetMapping("/api/products")` 인증 없음" | ✅ **의도된 설계** | 상품 목록은 비로그인 사용자도 볼 수 있어야 하는 공개 API |
| "테스트 코드의 `password: \"1234567890\"`이 하드코딩" | ✅ **오탐** | 테스트용 가짜 데이터로, 실제 비밀번호가 아님 |
- 오탐을 그냥 무시하지 말고, **왜 안전한지 근거를 기록**해 두면 다음 점검 때 같은 판단을 반복하지 않아도 됩니다.
    - 근거는 점검 리포트(9장 시나리오 4.4)에 남기고, 필요하면 해당 코드 옆에 `// 보안 검토 완료: 공개 API로 인증 불필요`처럼 **주석으로도 남깁니다.** 다음에 AI가 점검할 때 이 주석을 맥락으로 활용할 수 있습니다.
- **"확인 필요"로 표시된 항목**은 오탐도 취약점도 아닌 **아직 모르는 상태**입니다. 원리를 확인하거나 직접 재현해 보고, 둘 중 하나로 판단이 끝날 때까지 목록에서 지우지 않습니다.
- **판단이 애매할 때는 위험한 쪽으로 판단합니다.** 오탐을 실제 취약점으로 잘못 판단하면 작업이 조금 늘어날 뿐이지만, 실제 취약점을 오탐으로 판단하면 그대로 공격에 노출됩니다.

### 수정 후 테스트로 못 박기

보안 수정은 **나중에 누군가(또는 AI가) 다시 되돌릴 수 있습니다.** "CORS 에러가 나서 `*`로 바꿨어요" 같은 일은 생각보다 자주 일어납니다. 3일차에 배운 MockMvc로 **보안 회귀 테스트**를 작성해 두면, 같은 취약점이 다시 생겼을 때 **빌드 단계에서 즉시 발견**할 수 있습니다.

- 보안 테스트도 3일차의 네이밍 규칙을 따릅니다. `updateEmail_should_return403_when_noCsrfToken`처럼 이름만 보고도 **어떤 공격을 막는 테스트인지** 알 수 있어야, 나중에 누군가 테스트를 지우려 할 때 그 의미를 이해할 수 있습니다.
- **비밀번호 해시 저장 테스트 예시**: 웹 계층이 필요 없는 로직이므로, 3일차의 Mockito 단위 테스트 방식으로 작성합니다. `ArgumentCaptor`로 `save()`에 전달된 `User`를 붙잡아, 저장된 값이 평문이 아닌지 확인합니다.

    ```java
    @ExtendWith(MockitoExtension.class)
    class UserServiceTest {
    
      @InjectMocks
      private UserService userService;
    
      @Mock
      private UserRepository userRepository;
    
      @Spy
      private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(); // 실제 BCrypt 사용
    
      @Test
      @DisplayName("회원가입 시 비밀번호는 평문이 아닌 BCrypt 해시로 저장된다")
      void create_should_saveHashedPassword_when_signUp() {
        // Given
        UserCreateRequest request = new UserCreateRequest();
        ReflectionTestUtils.setField(request, "name", "테스트사용자");
        ReflectionTestUtils.setField(request, "email", "test@example.com");
        ReflectionTestUtils.setField(request, "password", "password123");
    
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    
        // When
        userService.create(request);
    
        // Then: save()에 전달된 User를 꺼내 저장된 비밀번호 값을 검증
        verify(userRepository).save(userCaptor.capture());
        String savedHash = userCaptor.getValue().getPasswordHash();
    
        assertThat(savedHash).isNotEqualTo("password123");                     // 평문이 아니어야 함
        assertThat(passwordEncoder.matches("password123", savedHash)).isTrue(); // 원래 비밀번호로 검증 가능해야 함
      }
    }
    ```

    - **`@Spy`**: 가짜 객체(`@Mock`)와 달리 **실제 객체의 동작을 그대로 사용**합니다. 해시가 실제로 만들어지는지 확인해야 하므로, `PasswordEncoder`는 Mock이 아닌 실제 `BCryptPasswordEncoder`를 주입합니다.
    - **`ArgumentCaptor`**: Mock 메서드에 **어떤 인자가 전달되었는지 붙잡아 검증**하는 도구입니다. `save()`가 호출되었다는 사실뿐 아니라, **무엇을 저장했는지**까지 확인할 수 있습니다.
    - 누군가 `passwordEncoder.encode()`를 지우고 다시 평문 저장으로 되돌리면, 첫 번째 단정문에서 테스트가 **즉시 실패**합니다.

이처럼 **AI로 빠르게 찾고, 사람이 정확하게 판단하고, 테스트로 단단하게 고정**하는 것이 AI 시대의 보안 점검 플로우입니다.

---

## 9. 실습: AI로 우리 프로젝트 보안 점검하고 수정하기 🧪

1. **AI 보안 검증 플로우(①~⑤**)에 따라 의도적으로 심어둔 취약점을 찾아낼 수 있다.
2. AI의 점검 결과에서 **실제 취약점과 오탐을 구분**하고, 심각도에 따라 우선순위를 정할 수 있다.
3. 취약점을 수정한 뒤, **MockMvc 보안 회귀 테스트**로 수정 결과를 고정할 수 있다.

**실습 진행 방법**

- 각 시나리오는 **① 개념 확인 → ② 프롬프트 작성 → ③ 결과 기록 → ④ 재현과 판단 → ⑤ 수정과 테스트** 순서로 진행합니다. 3~7장의 프롬프트를 그대로 쓰지 말고, **우리 프로젝트의 실제 패키지 경로와 클래스 이름**에 맞게 범위를 수정해서 사용합니다.
- AI의 점검 결과는 바로 고치지 말고, **먼저 리포트(시나리오 4.4)에 기록**한 뒤 하나씩 검증합니다. 그래야 어떤 항목을 확인했고, 어떤 항목이 남았는지 놓치지 않습니다.
- 보안 테스트는 **수정 전에 먼저 작성**해 보는 것을 권장합니다. 수정 전에 실패하고, 수정 후에 통과하는 것을 확인해야 테스트가 정말 취약점을 검증하고 있다고 말할 수 있습니다.

### SQL 인젝션 점검

**시나리오 1.1: 문자열 연결 쿼리 찾기**

- **검증 목표**: AI에게 Repository 계층을 점검하게 하여, 상품 검색 기능에서 사용자 입력이 쿼리 문자열에 직접 연결되는 곳을 찾아냅니다. 찾아낸 결과를 Postman으로 `' OR '1'='1`을 입력해 **직접 재현**합니다.
- **힌트**: 검색어 없이 요청했을 때와 `' OR '1'='1`을 넣었을 때의 **결과 개수를 비교**하면 재현 여부를 쉽게 판단할 수 있습니다. 정렬 파라미터가 있다면 `IF(1=1, SLEEP(5), 0)`을 넣어 **응답 시간**도 확인해 봅니다.

**시나리오 1.2: 파라미터 바인딩으로 수정하고 테스트로 고정**

- **검증 목표**: 값은 파라미터 바인딩으로, 정렬 컬럼은 화이트리스트로 수정한 뒤, 악의적인 입력을 넣어도 전체 데이터가 조회되지 않는다는 것을 MockMvc 테스트로 검증합니다.
- **힌트**: 수정 후에는 공격 입력뿐 아니라 `노트북` 같은 **정상 검색도 여전히 동작하는지** 함께 확인합니다. 보안 수정이 기존 기능을 깨뜨리지 않았는지 보는 것도 ④ 검증의 일부입니다.

### CSRF·CORS 점검

**시나리오 2.1: 인증 방식과 CSRF 설정 조합 점검**

- **검증 목표**: AI에게 인증 방식과 CSRF 설정을 함께 점검하게 하여, **세션 인증을 사용하면서 CSRF 보호를 비활성화한 설정**을 찾아냅니다. CSRF 보호를 다시 활성화한 뒤, 토큰 없는 요청이 `403`으로 거부되는지 테스트로 검증합니다.
- **힌트**: CSRF를 다시 켜면 기존 MockMvc 테스트 중 `POST`, `PUT`, `DELETE` 요청을 보내는 테스트가 `403`으로 실패할 수 있습니다. 해당 테스트에 `.with(csrf())`를 추가해 **정상 요청이라는 것을 명시**합니다.

**시나리오 2.2: CORS 와일드카드 설정 찾기**

- **검증 목표**: 프로젝트 전체의 CORS 설정 위치를 AI로 수집하고, `allowedOriginPatterns("*")`와 `allowCredentials(true)`가 함께 사용된 설정을 찾아 **허용 Origin 목록 방식**으로 수정합니다.
- **힌트**: `WebMvcConfigurer`뿐 아니라 컨트롤러의 `@CrossOrigin`, Security 설정, 직접 만든 필터까지 모두 확인합니다. 설정이 여러 곳에 있다면 **한 곳으로 모은 뒤** 나머지는 삭제합니다.

**시나리오 2.3: 허용되지 않은 Origin 거부 확인**

- **검증 목표**: `Origin: https://evil.com` 헤더를 담은 Preflight 요청이 거부되고, 허용된 Origin의 요청은 정상 처리되는지 MockMvc 테스트로 검증합니다.
- **힌트**: `https://evilshop.com`, `https://shop.com.evil.com`처럼 **허용 출처와 비슷한 이름**도 테스트에 추가해 보면, 문자열 비교가 허술하지 않은지 함께 확인할 수 있습니다.

### 백도어 점검

**시나리오 3.1: 명세에 없는 엔드포인트 찾기**

- **검증 목표**: AI로 전체 엔드포인트 목록을 만들고 Swagger 명세와 비교하여, **명세에 없는 디버그용 엔드포인트와 하드코딩된 키 비교 코드**를 찾아 제거합니다.
- **힌트**: 엔드포인트를 삭제하기 전에 `git log`로 **누가, 언제, 왜** 추가했는지 확인합니다. 정말 필요한 기능이라면 삭제 대신 명세에 정식으로 추가하고 관리자 인증을 적용합니다.

**시나리오 3.2: 의존성 목록 점검**

- **검증 목표**: AI로 `build.gradle`의 의존성별 용도와 실제 사용처를 정리하고, 사용하지 않거나 출처가 의심스러운 의존성을 **Maven Central에서 직접 확인**하여 판단합니다.
- **힌트**: 의존성을 제거한 뒤에는 반드시 **빌드와 전체 테스트를 실행**해, 실제로는 사용 중이던 라이브러리를 지우지 않았는지 확인합니다.

### 프로젝트 취약점 점검

**시나리오 4.1: 비밀키를 환경 변수로 분리**

- **검증 목표**: `application.yml`에 하드코딩된 DB 비밀번호와 결제 시크릿 키를 `${...}` 환경 변수 방식으로 바꾸고, 환경 변수를 설정한 상태에서 애플리케이션이 정상적으로 실행되는지 확인합니다.
- **힌트**: 환경 변수를 **설정하지 않은 상태**로도 한 번 실행해 보세요. 애플리케이션이 실행에 실패해야 정상입니다. 실행된다면 어딘가에 기본값이나 하드코딩된 값이 남아 있다는 뜻입니다.

**시나리오 4.2: 비밀번호 해시 저장 확인**

- **검증 목표**: 회원가입 시 `PasswordEncoder`로 비밀번호를 해시하여 저장하도록 수정하고, 저장된 값이 입력한 비밀번호와 **다르며** `passwordEncoder.matches()`로는 **일치**하는지 테스트로 검증합니다.
- **힌트**: 8장의 `UserServiceTest` 예시를 참고합니다. 저장 로직뿐 아니라 **로그인 시 비밀번호를 비교하는 로직**도 `matches()`로 바뀌었는지 함께 확인합니다.

**시나리오 4.3: 에러 응답 정보 노출 차단**

- **검증 목표**: 예상하지 못한 예외가 발생했을 때, 응답 Body에 예외 메시지나 내부 클래스명이 포함되지 않고 **일반적인 안내 메시지**만 반환되는지 테스트로 검증합니다.
- **힌트**: 테스트에서는 Service를 Mock으로 바꿔 `RuntimeException("SELECT * FROM users ...")`처럼 **내부 정보가 담긴 예외**를 던지게 만든 뒤, 응답 Body에 그 문자열이 포함되지 않는지 확인합니다. 동시에 서버 로그에는 상세 내용이 남는지도 확인합니다.

**시나리오 4.4: 점검 리포트 작성**

- **검증 목표**: 시나리오 1~4에서 발견한 항목을 **위치 | 취약점 유형 | 심각도 | 오탐 여부와 근거 | 조치 내용 | 고정한 테스트** 형식의 리포트로 정리합니다. 리포트 초안은 AI에게 작성하게 하되, 심각도와 오탐 판단은 직접 검토하여 확정합니다.
- **리포트 작성 예시**

| **위치** | **취약점 유형** | **심각도** | **오탐 여부와 근거** | **조치 내용** | **고정한 테스트** |
| --- | --- | --- | --- | --- | --- |
| `ProductSearchRepository.java:18` | SQL 인젝션 (A03) | Critical | 실제 취약점. Postman에서 `' OR '1'='1` 입력 시 전체 상품 조회 재현 | `?` 파라미터 바인딩으로 변경 | `searchByName_should_returnEmpty_when_sqlInjectionInput` |
| `UserQueryRepository.java:54` | SQL 인젝션 (A03) | - | 오탐. QueryDSL `contains()`는 `LIKE ?` 바인딩 사용 | 조치 없음 (근거 주석 추가) | - |
- **힌트**: 리포트는 이번 실습으로 끝나는 문서가 아니라, **다음 점검의 출발점**입니다. 오탐 근거와 조치 내용을 남겨두면, 다음 점검 때 AI에게 이 리포트를 함께 주어 **이미 판단한 항목을 다시 검토하지 않도록** 할 수 있습니다.