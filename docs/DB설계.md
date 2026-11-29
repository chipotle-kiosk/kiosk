# DB 설계 — 치폴레 주문 키오스크

- 작성: 소프트웨어공학(캡스톤디자인) 6조 치폴레
- 작성일: 2026-11-29
- DBMS: MySQL 8.0.16 이상 (CHECK 제약 적용을 위한 전제. 6.2 가정 참조)

## 1. 개요

### 1.1 기준 문서

| 문서 | 작성일 | 우선순위 |
|---|---|---|
| 시스템 설계 문서 | 2026-11-10 | 높음. 두 문서가 충돌하면 이 문서를 따른다 |
| 요구 분석 명세서 (3.3 로컬 DB 요구 사항) | 2026-10-09 | 참고 |

### 1.2 설계 원칙

1. 메뉴·재료·가격·추천 조합은 코드가 아니라 DB 데이터로 관리한다. 가격이나 선택 규칙이 바뀌어도 코드를 수정하지 않는다. (요구 분석 3.4)
2. 카드번호, 유효기간, 비밀번호는 어떤 테이블에도 저장하지 않는다. (요구 분석 2.4, 3.3)
3. 주문과 결제는 1:N이다. 한 주문에 결제 시도가 여러 번 있을 수 있고 모두 `payment`에 기록한다.
4. 재료와 재료그룹은 별도 테이블이다. 최소·최대 선택 개수는 재료그룹의 속성이다.
5. 추천 조합의 가격은 저장하지 않고 구성 재료로 계산한다.
6. 주문 저장(`PENDING`)과 결제 결과 반영(결제 이력 기록, 상태 변경, 주문번호 부여)은 각각 하나의 트랜잭션으로 처리한다. (요구 분석 3.5, 5.4)
7. 모든 SQL은 Prepared Statement(파라미터 바인딩)로 작성한다. (요구 분석 3.5)
8. 금액은 원 단위 정수(`INT`)로 저장한다. 문자 집합은 `utf8mb4`, 엔진은 InnoDB를 쓴다.
9. 장바구니는 DB 테이블로 두지 않는다. 장바구니는 화면(클라이언트) 상태이고, 결제를 위해 주문이 생성될 때 `order_item`으로 저장된다. (가정: 요구 분석 3.3 테이블 목록에 장바구니가 없고, 120초 무입력 초기화도 화면에서 처리한다고 봄)

## 2. ERD

```mermaid
erDiagram
    ingredient_group ||--o{ ingredient : "그룹에 속함"
    recommended_combo ||--o{ recommended_combo_ingredient : "구성"
    ingredient ||--o{ recommended_combo_ingredient : "조합에 포함"
    member |o--o{ orders : "주문(선택 연결)"
    orders ||--o{ order_item : "항목"
    side_menu |o--o{ order_item : "사이드·음료 항목"
    order_item ||--o{ order_item_ingredient : "선택 재료"
    ingredient ||--o{ order_item_ingredient : "선택됨"
    orders ||--o{ payment : "결제 시도(1:N)"

    ingredient_group {
        bigint group_id PK
        varchar name
        tinyint step_order UK "1형태 2밥 3콩 4프로틴 5살사 6토핑"
        tinyint min_select
        tinyint max_select
    }

    ingredient {
        bigint ingredient_id PK
        bigint group_id FK
        varchar name
        int extra_price "프로틴 단계는 기본 가격"
        boolean available
    }

    recommended_combo {
        bigint combo_id PK
        varchar name
        varchar description
        int display_rank "추천 순위, 작을수록 상위"
        varchar image_url
    }

    recommended_combo_ingredient {
        bigint combo_ingredient_id PK
        bigint combo_id FK
        bigint ingredient_id FK
    }

    side_menu {
        bigint side_menu_id PK
        varchar category "SIDE, DRINK"
        varchar name
        varchar description
        int price
        varchar image_url
        boolean available
    }

    member {
        bigint member_id PK
        varchar member_no UK "8자리 숫자"
        varchar nickname
        int points
    }

    orders {
        bigint order_id PK
        date order_date "생성일 저장 후 승인일로 갱신, UK 복합"
        varchar order_no "NULL 허용, 결제 승인 시 부여, UK 복합"
        varchar order_type "DINE_IN, TAKEOUT"
        varchar status "5단계"
        int total_amount
        bigint member_id FK "NULL 허용"
        datetime created_at
        datetime updated_at
    }

    order_item {
        bigint order_item_id PK
        bigint order_id FK
        varchar item_type "CUSTOM, SIDE"
        bigint side_menu_id FK "SIDE만 값 존재"
        varchar item_name
        tinyint quantity "1~10"
        int unit_price
        int subtotal
    }

    order_item_ingredient {
        bigint order_item_ingredient_id PK
        bigint order_item_id FK
        bigint ingredient_id FK
        varchar ingredient_name
        tinyint step_order
        int price
    }

    payment {
        bigint payment_id PK
        bigint order_id FK
        varchar method "CARD, EASY_PAY"
        int amount
        varchar result "APPROVED, DECLINED, UNKNOWN"
        varchar decline_reason
        datetime attempted_at
        bigint approved_order_id UK "생성 컬럼"
    }
```

## 3. 테이블 정의서

표기: PK 기본키, FK 외래키, UK 유일키. 제약 열의 "NN"은 NOT NULL이다. 기본키는 모두 `BIGINT AUTO_INCREMENT`이다.

### 3.1 ingredient_group (재료그룹)

재료를 형태·밥·콩·프로틴·살사·토핑 6단계로 묶고, 단계별 선택 개수 규칙을 가진다.

| 컬럼 | 타입 | 키 | 제약 | 설명 |
|---|---|---|---|---|
| group_id | BIGINT | PK | AUTO_INCREMENT | 재료그룹 ID |
| name | VARCHAR(30) | UK | NN | 그룹명 (형태, 밥, 콩, 프로틴, 살사, 토핑) |
| step_order | TINYINT | UK | NN, CHECK 1~6 | 선택 단계 순서. 1 형태, 2 밥, 3 콩, 4 프로틴, 5 살사, 6 토핑 |
| min_select | TINYINT | | NN, CHECK ≥ 0 | 최소 선택 개수. 0이면 선택 그룹, 1 이상이면 필수 단계 |
| max_select | TINYINT | | NN, CHECK ≥ 1 | 최대 선택 개수 |

CHECK 제약 (MySQL 8.0.16 이상에서 적용된다):

```sql
CONSTRAINT ck_ig_step_order    CHECK (step_order BETWEEN 1 AND 6),
CONSTRAINT ck_ig_min_select    CHECK (min_select >= 0),
CONSTRAINT ck_ig_max_select    CHECK (max_select >= 1),
CONSTRAINT ck_ig_min_le_max    CHECK (min_select <= max_select),
CONSTRAINT ck_ig_form_required CHECK (step_order <> 1 OR min_select >= 1),
CONSTRAINT ck_ig_protein_1_1   CHECK (step_order <> 4 OR (min_select = 1 AND max_select = 1))
```

| 제약 | 의미 | 근거 |
|---|---|---|
| `ck_ig_min_select` | `min_select = 0`인 선택 그룹을 허용한다 | UI-05 (필수는 형태·프로틴만) |
| `ck_ig_min_le_max` | 최소 선택 개수가 최대 선택 개수를 넘을 수 없다 | SR-03 |
| `ck_ig_protein_1_1` | 프로틴 그룹(`step_order = 4`)만 `(min_select, max_select) = (1, 1)`로 고정한다. 다른 그룹에는 이 값을 강제하지 않는다 | UI-05, SR-03, 추천 조합 규칙 |
| `ck_ig_form_required` | 형태 그룹(`step_order = 1`)은 필수이다 | UI-05, SR-03 (6.2의 11) |

- 필수 여부 전용 컬럼은 두지 않는다. `min_select >= 1`이 필수를 뜻한다.
- 밥·콩·살사·토핑의 `min_select`, `max_select` 값은 시드 데이터로 확정한다. (미결 6.3의 3)

### 3.2 ingredient (재료)

| 컬럼 | 타입 | 키 | 제약 | 설명 |
|---|---|---|---|---|
| ingredient_id | BIGINT | PK | AUTO_INCREMENT | 재료 ID |
| group_id | BIGINT | FK → ingredient_group | NN | 소속 재료그룹 |
| name | VARCHAR(50) | | NN | 재료명 |
| extra_price | INT | | NN, DEFAULT 0, CHECK ≥ 0 | 가격. 프로틴 단계(step_order = 4)는 "기본 가격", 그 외 단계는 "추가 요금" |
| available | BOOLEAN | | NN, DEFAULT TRUE | 판매 가능 여부. FALSE이면 품절이며 선택할 수 없다 |

- UK: `(group_id, name)`
- 인덱스: `group_id`
- 프로틴 여부는 소속 그룹의 `step_order = 4`로 판별한다. 별도 구분 컬럼은 만들지 않는다.
- 재료는 삭제하지 않고 `available = FALSE`로 품절 처리한다. 삭제 시 FK가 막는다(RESTRICT).

### 3.3 recommended_combo (추천 조합)

| 컬럼 | 타입 | 키 | 제약 | 설명 |
|---|---|---|---|---|
| combo_id | BIGINT | PK | AUTO_INCREMENT | 추천 조합 ID |
| name | VARCHAR(50) | UK | NN | 조합명 |
| description | VARCHAR(200) | | NULL 허용 | 조합 설명 |
| display_rank | INT | | NN, CHECK ≥ 1 | 추천 순위. 1이 최상위. (`rank`는 MySQL 8 예약어라 사용하지 않음) |
| image_url | VARCHAR(500) | | NULL 허용 | 조합 사진 URL |

- **가격 컬럼은 없다.** 가격은 구성 재료의 `extra_price` 합계로 계산한다. (5.1)
- 인덱스: `display_rank`. UI-03은 `ORDER BY display_rank LIMIT 6`으로 상위 6개를 조회한다.
- 순위는 팀이 정해 DB에 넣은 값이다. 순위를 자동 산정하지 않는다. (가정)
- 판매 가능 여부 컬럼은 없다. 구성 재료 중 `available = FALSE`가 하나라도 있으면 품절로 취급한다. (UI-04)

### 3.4 recommended_combo_ingredient (추천 조합 구성 재료)

추천 조합과 재료의 N:M 연결 테이블이다.

| 컬럼 | 타입 | 키 | 제약 | 설명 |
|---|---|---|---|---|
| combo_ingredient_id | BIGINT | PK | AUTO_INCREMENT | 구성 ID |
| combo_id | BIGINT | FK → recommended_combo | NN, ON DELETE CASCADE | 추천 조합 |
| ingredient_id | BIGINT | FK → ingredient | NN | 구성 재료 |

- UK: `(combo_id, ingredient_id)`. 같은 재료를 한 조합에 중복 등록할 수 없다.
- 인덱스: `ingredient_id`
- **프로틴 정확히 1개 규칙**: 조합의 구성 재료 중 `step_order = 4`인 재료는 정확히 1개여야 한다.
  - DB 제약으로 막지 않는다. 조합과 재료를 한 행씩 넣는 중간 상태가 항상 위반처럼 보이기 때문에 트리거나 CHECK로 표현하기 어렵다.
  - 등록·수정 시 서버가 검증하고, 시드 적재 후 아래 점검 쿼리가 0행이어야 한다.

```sql
-- 프로틴이 정확히 1개가 아닌 추천 조합 점검 (결과가 0행이어야 정상)
SELECT c.combo_id, COUNT(p.ingredient_id) AS protein_cnt
FROM recommended_combo c
LEFT JOIN (
    SELECT ci.combo_id, ci.ingredient_id
    FROM recommended_combo_ingredient ci
    JOIN ingredient i       ON i.ingredient_id = ci.ingredient_id
    JOIN ingredient_group g ON g.group_id = i.group_id AND g.step_order = 4
) p ON p.combo_id = c.combo_id
GROUP BY c.combo_id
HAVING COUNT(p.ingredient_id) <> 1;
```

- 조합 전체가 재료그룹의 최소·최대 선택 규칙을 만족하는지도 `toCustomMenu()` 변환 후 `validate()`로 검증한다. (가정: 시스템 설계 5.1의 변환·검증 흐름 기준)

### 3.5 side_menu (사이드·음료)

UI-03의 "사이드·음료" 탭과 SR-01의 카테고리 조회를 위한 테이블이다. 요구 분석 3.3에 없는 테이블이며 확정된 결정에 따라 추가했다.

| 컬럼 | 타입 | 키 | 제약 | 설명 |
|---|---|---|---|---|
| side_menu_id | BIGINT | PK | AUTO_INCREMENT | 사이드·음료 ID |
| category | VARCHAR(10) | | NN, CHECK IN ('SIDE','DRINK') | 사이드 / 음료 |
| name | VARCHAR(50) | UK | NN | 메뉴명 |
| description | VARCHAR(200) | | NULL 허용 | 설명 |
| price | INT | | NN, CHECK ≥ 0 | 판매 가격 |
| image_url | VARCHAR(500) | | NULL 허용 | 사진 URL |
| available | BOOLEAN | | NN, DEFAULT TRUE | 판매 가능 여부. FALSE이면 품절 |

- 인덱스: `category`

### 3.6 member (회원)

테스트 데이터만 저장한다. 실제 고객 개인정보는 저장하지 않는다. (요구 분석 1.2, 2.4)

| 컬럼 | 타입 | 키 | 제약 | 설명 |
|---|---|---|---|---|
| member_id | BIGINT | PK | AUTO_INCREMENT | 회원 ID (내부용) |
| member_no | VARCHAR(8) | UK | NN, CHECK REGEXP '^[0-9]{8}$' | 멤버십 번호 8자리 숫자 문자열. 앞자리 0을 보존하려고 문자열로 저장 |
| nickname | VARCHAR(20) | | NN | 닉네임 |
| points | INT | | NN, DEFAULT 0, CHECK ≥ 0 | 보유 포인트 |

- 마스킹(`•••• 5678`)은 화면 표시용이며 서버 응답 단계에서 적용한다. DB에는 원본 번호를 저장한다. (테스트 데이터이므로)
- 회원가입, 포인트 사용·적립 규칙은 요구사항에 없다. 이 테이블은 조회 전용이다. (UI-07)

### 3.7 orders (주문)

`order`는 SQL 예약어라 테이블명을 `orders`로 한다.

| 컬럼 | 타입 | 키 | 제약 | 설명 |
|---|---|---|---|---|
| order_id | BIGINT | PK | AUTO_INCREMENT | 주문 ID (내부용) |
| order_date | DATE | UK(복합) | NN | 주문일. 주문 생성 시 서버가 생성일(Asia/Seoul 기준)을 넣고, 주문번호를 부여하는 결제 승인 시 승인일로 갱신한다. 주문번호의 "하루" 기준이 된다 |
| order_no | VARCHAR(4) | UK(복합) | **NULL 허용**, CHECK REGEXP '^A[0-9]{3}$' | 주문번호. `A` + 3자리 일련번호(A001~A999), 매일 A001부터 시작. **결제 승인 시 부여**하므로 `PENDING` 주문은 NULL이다 |
| order_type | VARCHAR(10) | | NN, CHECK IN ('DINE_IN','TAKEOUT') | 주문 유형. 매장 / 포장 |
| status | VARCHAR(15) | | NN, DEFAULT 'PENDING', CHECK IN 5단계 | 주문 상태 (4장 참조) |
| total_amount | INT | | NN, CHECK ≥ 0 | 합계 금액 = Σ(order_item.subtotal) |
| member_id | BIGINT | FK → member | NULL 허용 | 연결된 회원. NULL이면 비회원 주문 |
| created_at | DATETIME | | NN, DEFAULT CURRENT_TIMESTAMP | 주문 생성 시각 |
| updated_at | DATETIME | | NN, DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | 마지막 변경 시각 |

```sql
CONSTRAINT ck_orders_order_no     CHECK (order_no REGEXP '^A[0-9]{3}$'),
CONSTRAINT ck_orders_type         CHECK (order_type IN ('DINE_IN','TAKEOUT')),
CONSTRAINT ck_orders_status       CHECK (status IN ('PENDING','PAID','COOKING','READY','PICKED_UP')),
CONSTRAINT ck_orders_no_by_status CHECK ((status = 'PENDING' AND order_no IS NULL)
                                      OR (status <> 'PENDING' AND order_no IS NOT NULL)),
UNIQUE KEY uk_orders_date_no (order_date, order_no)
```

- `ck_orders_order_no`는 `order_no`가 NULL이면 평가 결과가 NULL이라 통과한다. NULL 여부는 `ck_orders_no_by_status`가 상태와 묶어서 검증한다. (6.2의 12)
- MySQL의 UNIQUE 인덱스는 NULL을 여러 개 허용한다. 따라서 `(order_date, order_no)` UNIQUE는 `PENDING` 주문이 여러 건 있어도 충돌하지 않고, 번호가 부여된 주문끼리만 중복을 막는다.
- 인덱스: `(status, created_at)`: 직원 화면의 목록 조회용. `member_id`
- 직원 화면(UI-10)은 `status <> 'PENDING'`인 주문, 즉 결제완료 이후 주문만 조회한다. `PENDING` 주문은 삭제하지 않고 이 조회 조건으로만 제외한다. (5.5)
- 주문번호 부여 방식은 5.3에 있다.

### 3.8 order_item (주문 항목)

한 행은 장바구니의 한 줄이다. "직접 만든 메뉴(추천 조합 포함)"와 "사이드·음료"를 `item_type`으로 구분한다.

| 컬럼 | 타입 | 키 | 제약 | 설명 |
|---|---|---|---|---|
| order_item_id | BIGINT | PK | AUTO_INCREMENT | 주문 항목 ID |
| order_id | BIGINT | FK → orders | NN | 소속 주문 |
| item_type | VARCHAR(10) | | NN, CHECK IN ('CUSTOM','SIDE') | CUSTOM 재료를 선택해 구성한 메뉴, SIDE 사이드·음료 |
| side_menu_id | BIGINT | FK → side_menu | NULL 허용 | `item_type = 'SIDE'`일 때만 값이 있다 |
| item_name | VARCHAR(100) | | NN | 주문 당시 메뉴명 스냅샷 |
| quantity | TINYINT | | NN, CHECK 1~10 | 수량 (UI-06, SR-05) |
| unit_price | INT | | NN, CHECK ≥ 0 | 주문 당시 단가 스냅샷 |
| subtotal | INT | | NN, CHECK ≥ 0 | `unit_price × quantity` |

- `CHECK ((item_type = 'CUSTOM' AND side_menu_id IS NULL) OR (item_type = 'SIDE' AND side_menu_id IS NOT NULL))`
- `CUSTOM` 항목은 `order_item_ingredient`에 선택 재료를 가진다. `SIDE` 항목은 선택 재료가 없다.
- 인덱스: `order_id`, `side_menu_id`
- 이름·단가를 스냅샷으로 저장하는 이유는 마스터 가격이 바뀌어도 과거 주문 금액이 변하지 않게 하기 위해서이다.
- `item_name`은 서버가 만든다. 선택 재료가 어떤 추천 조합과 정확히 같으면 그 조합명, 아니면 `직접 만든 {형태 재료명}`이다. (API명세 3.5, 6.3의 4 해결)

### 3.9 order_item_ingredient (주문 항목 선택 재료)

`CUSTOM` 항목에서 고객이 선택한 재료이다. 재료당 수량은 1로 본다. (UI-05는 선택·해제만 제공)

| 컬럼 | 타입 | 키 | 제약 | 설명 |
|---|---|---|---|---|
| order_item_ingredient_id | BIGINT | PK | AUTO_INCREMENT | ID |
| order_item_id | BIGINT | FK → order_item | NN, ON DELETE CASCADE | 소속 주문 항목 |
| ingredient_id | BIGINT | FK → ingredient | NN | 선택한 재료 |
| ingredient_name | VARCHAR(50) | | NN | 주문 당시 재료명 스냅샷 |
| step_order | TINYINT | | NN, CHECK 1~6 | 주문 당시 단계 스냅샷 |
| price | INT | | NN, CHECK ≥ 0 | 주문 당시 반영 가격 스냅샷. 프로틴이면 기본 가격, 그 외는 추가 요금 |

- UK: `(order_item_id, ingredient_id)`
- 인덱스: `ingredient_id`
- `order_item.unit_price = Σ(price)` 이어야 한다. (서버가 계산하고 저장 전에 검증)

### 3.10 payment (결제 이력)

주문 한 건에 결제 시도가 여러 번 있을 수 있고, 모든 시도를 한 행씩 기록한다. (UI-08 "모든 결제 시도 결과는 기록한다")

| 컬럼 | 타입 | 키 | 제약 | 설명 |
|---|---|---|---|---|
| payment_id | BIGINT | PK | AUTO_INCREMENT | 결제 시도 ID |
| order_id | BIGINT | FK → orders | NN, ON DELETE RESTRICT, ON UPDATE RESTRICT | 대상 주문 (주문 : 결제 = 1 : N) |
| method | VARCHAR(20) | | NN, CHECK IN ('CARD','EASY_PAY') | 결제 수단. 카드 / 간편결제 (UI-08에 있는 수단만 정의) |
| amount | INT | | NN, CHECK ≥ 0 | 결제 요청 금액. `orders.total_amount`와 같아야 한다(서버 검증) |
| result | VARCHAR(10) | | NN, CHECK IN ('APPROVED','DECLINED','UNKNOWN') | 결과. 승인 / 거절 / 결과 불명확 (모의 결제 결과를 받지 못한 시도) |
| decline_reason | VARCHAR(100) | | NULL 허용 | 거절 사유. `DECLINED`일 때만 기록하고, `APPROVED`와 `UNKNOWN`은 NULL |
| attempted_at | DATETIME | | NN, DEFAULT CURRENT_TIMESTAMP | 결제 시도 시각 |
| approved_order_id | BIGINT | UK | 생성 컬럼(STORED) | `IF(result = 'APPROVED', order_id, NULL)`. UNIQUE로 한 주문에 승인 결제가 두 건 생기는 것(중복 클릭 등)을 막는다 |

```sql
approved_order_id BIGINT GENERATED ALWAYS AS (IF(result = 'APPROVED', order_id, NULL)) STORED,
UNIQUE KEY uk_payment_approved_order (approved_order_id),
CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES orders (order_id)
    ON DELETE RESTRICT ON UPDATE RESTRICT
```

- 인덱스: `(order_id, attempted_at)`
- **카드번호, 유효기간, 비밀번호, 카드 토큰을 저장하는 컬럼은 없다.**
- 생성 컬럼과 `order_id` FK의 충돌 여부는 6.2의 6에 있다.

## 4. 값 정의 (enum)

DB에는 영문 코드를 저장하고, 화면에는 한글 표시명을 쓴다. 영문 코드 사용은 승인되었고, 개별 코드 표기는 API명세 단계에서 최종 확정한다.

### 4.1 orders.status (주문 상태)

| 코드 | 표시명 | 설명 | 노출 대상 |
|---|---|---|---|
| PENDING | 결제대기 | 주문 저장 후 결제 전 (SR-07). `order_no`가 NULL이다 | 직원 화면에 표시하지 않음 |
| PAID | 결제완료 | 모의 결제 승인. 이 전환에서 `order_no`를 부여한다 | 직원 화면 |
| COOKING | 조리중 | [조리 시작] | 직원 화면 |
| READY | 준비완료 | [준비 완료] | 직원 화면 |
| PICKED_UP | 수령완료 | [수령 완료] | 직원 화면 |

허용 전이는 아래 순서뿐이다. 건너뛰기와 되돌리기는 허용하지 않는다.

```
PENDING → PAID → COOKING → READY → PICKED_UP
```

- `결제거절` 상태는 만들지 않는다. 거절은 `payment.result = 'DECLINED'`에만 기록하고, 주문은 `PENDING`으로 남는다.
- 전이 검증은 서버가 한다. 동시 변경을 막기 위해 `UPDATE orders SET status = :next WHERE order_id = :id AND status = :current`로 갱신하고, 영향 행이 0이면 다른 직원이 먼저 변경한 것으로 본다. (UI-10)
- `PENDING → PAID` 전환은 모의 결제 승인 결과 반영, 주문번호 부여와 같은 트랜잭션에서 처리한다. (5.3, 5.4)

### 4.2 orders.order_type

| 코드 | 표시명 |
|---|---|
| DINE_IN | 매장 |
| TAKEOUT | 포장 |

### 4.3 order_item.item_type

| 코드 | 설명 |
|---|---|
| CUSTOM | 재료를 선택해 구성한 메뉴. 추천 조합을 그대로 담은 것과 재료를 바꿔 담은 것 모두 포함 |
| SIDE | 사이드·음료 |

### 4.4 payment.result

| 코드 | 표시명 |
|---|---|
| APPROVED | 승인 |
| DECLINED | 거절 |
| UNKNOWN | 결과 불명확. 서버가 모의 결제 결과를 받지 못한 시도 (타임아웃, 예외 등). 주문은 `PENDING`으로 남는다 |

### 4.5 side_menu.category

| 코드 | 표시명 |
|---|---|
| SIDE | 사이드 |
| DRINK | 음료 |

### 4.6 payment.method

UI-08 화면에 있는 결제 수단만 정의한다. 수단을 추가하려면 이 표와 `payment.method`의 CHECK 제약을 함께 수정한다.

| 코드 | 표시명 | UI-08 문구 |
|---|---|---|
| CARD | 카드 | 카드 · 모의 결제 |
| EASY_PAY | 간편결제 | 간편결제 · 모의 결제 |

## 5. 핵심 규칙

### 5.1 가격 계산 (서버가 수행)

| 대상 | 계산식 | 근거 |
|---|---|---|
| 직접 만든 메뉴 단가 | `Σ ingredient.extra_price` (선택한 모든 재료). 프로틴 단계는 기본 가격, 그 외 단계는 추가 요금이다 | SR-04, UI-05 |
| 추천 조합 가격 | 구성 재료의 `extra_price` 합계. 저장하지 않고 조회 시 계산 | 확정 결정 |
| 사이드·음료 단가 | `side_menu.price` | |
| 항목 소계 | `unit_price × quantity` | UI-06 |
| 주문 합계 | `Σ subtotal` | SR-04 |

```sql
-- 추천 조합 가격 계산 (Prepared Statement 사용)
SELECT c.combo_id, c.name, SUM(i.extra_price) AS price
FROM recommended_combo c
JOIN recommended_combo_ingredient ci ON ci.combo_id = c.combo_id
JOIN ingredient i                    ON i.ingredient_id = ci.ingredient_id
GROUP BY c.combo_id, c.name;
```

- 프로틴은 조합마다 정확히 1개이므로 "프로틴 기본 가격 + 추가 요금 합계"와 위 식은 같다.
- 재료 가격이 바뀌면 추천 조합 가격과 직접 만들기 가격이 자동으로 같이 바뀐다.

### 5.2 재료 선택 검증 (서버가 수행)

1. 선택한 재료는 모두 `available = TRUE`여야 한다.
2. 그룹별 선택 개수가 `min_select` 이상, `max_select` 이하여야 한다.
3. 형태·프로틴 그룹은 DB 제약상 `min_select >= 1`이므로 비어 있으면 담기를 거부한다. `min_select = 0`인 선택 그룹은 비어 있어도 된다.
4. 같은 재료를 중복 선택할 수 없다.

### 5.3 주문번호 부여

- 형식은 `A` + 3자리 일련번호(A001~A999)이고 매일 A001부터 다시 시작한다. (확정 결정)
- **결제 승인 시 부여한다.** 주문 생성 시점의 `PENDING` 주문과 결제 거절 주문은 번호가 없다(`order_no` NULL). 이 방식은 SR-07("승인 시 결제완료로 바꾸어 주문번호를 표시")과 시스템 설계 그림 5-2의 9번(주문 완료 번호 발급)과도 맞는다.
- `(order_date, order_no)` UNIQUE 제약이 중복을 최종적으로 막는다.
- 승인 결과를 반영하는 트랜잭션 안에서 번호를 만든다. 순서는 다음과 같다.
  1. 트랜잭션을 시작한다.
  2. 대상 주문 행을 `SELECT ... FOR UPDATE`로 잠그고 `status = 'PENDING'`인지 확인한다. 아니면 중단한다. **`payment` INSERT보다 먼저 수행한다.** (이유는 5.4)
  3. 승인 결과를 `payment`에 INSERT한다.
  4. 승인일(Asia/Seoul 기준 오늘)의 마지막 번호를 `SELECT MAX(order_no) FROM orders WHERE order_date = :approval_date FOR UPDATE`로 조회한다.
  5. 다음 번호를 계산한다. 승인일에 번호가 부여된 주문이 없으면 `A001`이다.
  6. `UPDATE orders SET status = 'PAID', order_no = :next, order_date = :approval_date WHERE order_id = :id AND status = 'PENDING'`로 갱신한다. `order_date`를 승인일로 바꾸므로, 주문 생성이 자정 전이고 승인이 자정 후여도 승인일 기준으로 번호가 붙는다.
  7. 커밋한다.
- 2대 이상의 키오스크가 동시에 승인되어 중복 키 오류나 데드락이 나면 해당 트랜잭션을 롤백하고 짧게 재시도한다. 재시도는 DB 트랜잭션만 반복하며 모의 결제를 다시 호출하지 않는다. 재시도 횟수는 구현 시 정한다. (요구 분석 3.2, 2.4 병렬 수행)
- 번호가 승인된 주문에만 순서대로 붙으므로, 결제 이탈과 거절 때문에 번호가 비지 않는다.

### 5.4 결제 처리와 이력

두 개의 트랜잭션으로 나눈다. 외부 호출(모의 결제 모듈)이 진행되는 동안 DB 잠금을 잡지 않기 위해서이다.

**트랜잭션 1. 주문 저장**

1. `orders`(`PENDING`, `order_no` NULL), `order_item`, `order_item_ingredient`를 저장하고 커밋한다.

**모의 결제 요청** (트랜잭션 밖)

2. 서버가 모의 결제 모듈에 승인을 요청하고 결과(승인 또는 거절)를 받는다. 결과를 받지 못하면(타임아웃, 예외 등) 결과 불명확으로 본다.

**트랜잭션 2. 결제 결과 반영**

3. 대상 주문 행을 `SELECT ... FOR UPDATE`로 잠그고 `status = 'PENDING'`인지 확인한다. 아니면 중단한다. **이 단계는 `payment` INSERT보다 먼저 수행한다.** 이유: `payment`를 먼저 INSERT하면 FK 검증이 `orders` 행에 공유 잠금을 잡고, 이어서 같은 행에 배타 잠금(`FOR UPDATE`)을 요청할 때 동시 트랜잭션끼리 서로 기다려 데드락이 날 수 있다.
4. 결과를 `payment`에 기록한다. 승인(`APPROVED`), 거절(`DECLINED`), 결과 불명확(`UNKNOWN`) 모두 항상 한 행을 추가한다.
5. 승인이면 5.3의 4~7 순서로 번호를 계산하고, `orders.status`를 `PAID`로 바꾸며 `order_no`를 부여하고 `order_date`를 승인일로 갱신한다.
6. 거절이면 주문은 `PENDING`으로 유지하고 번호도 부여하지 않는다. 같은 주문에 대한 재시도는 `payment`에 새 행으로 쌓는다. **거절 기록은 커밋한 뒤 402로 응답한다.** 거절을 예외로 던져 트랜잭션이 롤백되면 `payment` 기록이 사라지므로, 거절은 예외가 아니라 결과 값으로 처리하고 커밋이 끝난 뒤에 응답으로 변환한다.
7. 결과 불명확이면 3~4단계로 `UNKNOWN` 행을 기록하고 커밋한 뒤 503으로 응답한다. 주문은 `PENDING`으로 남고 번호는 부여하지 않는다. 재시도는 새 `payment` 행으로 쌓는다.

중복 승인은 5.3의 2번(주문 행 잠금과 `PENDING` 확인)과 `payment.approved_order_id` UNIQUE가 이중으로 막는다.

### 5.5 결제대기 주문의 잔류

- 결제 도중 고객이 이탈하거나 120초 무입력으로 초기화되면 `PENDING` 주문이 DB에 남는다. (가정)
- 거절 후 고객이 장바구니를 바꿔 다시 결제하면 새 주문이 생성되고, 기존 `PENDING` 주문은 남는다. (가정)
- **`PENDING` 주문은 삭제하지 않는다.** 직원 화면 조회에서만 `status <> 'PENDING'` 조건으로 제외한다. (확정)
- 남은 `PENDING` 주문에는 `order_no`가 없으므로 주문번호 일련번호에 영향을 주지 않는다.

## 6. 문서 간 차이, 가정, 미결

### 6.1 문서 간 차이 (시스템 설계 문서를 우선 적용)

| # | 항목 | 요구 분석 명세서 (2026-10-09) | 시스템 설계 문서 (2026-11-10) | 이 문서의 처리 |
|---|---|---|---|---|
| 1 | 최소·최대 선택 개수 위치 | 재료 테이블 속성 (3.3) | 재료그룹 속성 (5.1) | 재료그룹에 둔다 (확정 결정과 일치) |
| 2 | 추천 조합 가격 | 속성에 가격 없음 (3.3) | `RecommendedCombo.price` 속성 있음 (5.1) | 저장하지 않는 계산값으로 해석한다. `recommended_combo`에 `price` 컬럼이 없다 (확정 결정) |
| 3 | 재료그룹의 단계 순서 | "단계" 속성 | `stepOrder` 속성 (5.1). 단, 그림 5-1에는 없음 | 속성 목록 기준으로 `step_order`를 둔다 |
| 4 | 사이드·음료 | DB 테이블 목록에 없음. 단, SR-01에는 사이드·음료 카테고리 있음 | UI-03에 탭 있음 | `side_menu` 테이블을 추가한다 (확정 결정) |
| 5 | 프로틴 가격 | 재료에 "추가 요금"만 있음 | UI-05에서 프로틴은 "기본 가격", 그 외는 "추가 요금" | `extra_price` 한 컬럼을 쓰고, 프로틴 단계는 기본 가격을 의미한다 (확정 결정) |
| 6 | 결제 수단 확정 여부 | 결제 수단 컬럼만 명시 (3.3), 수단 종류는 정의 없음 | UI-08은 카드·간편결제를 "설계 예시이며 구현 수단은 팀에서 확정"이라고 서술 | 팀 결정(2026-11-29)으로 UI-08의 두 수단만 코드로 정의한다 |
| 7 | 결제 결과 값 | 결과는 "승인·거절" 2값 (3.3). 모든 결제 시도 결과를 DB에 기록 (2.4) | UI-08은 "결과 불명확 시 기존 주문 상태 확인 후 재시도"라고만 서술하고 기록 방식은 정의 없음 | 팀 결정(2026-11-29)으로 `UNKNOWN`을 추가한다. 결과를 받지 못한 시도도 기록한다 |

### 6.2 가정

1. 프로틴 단계는 `step_order = 4`로 식별한다.
2. 장바구니는 DB에 저장하지 않는다. (1.2의 9)
3. 추천 순위(`display_rank`)는 팀이 정한 고정값이다. 인기·연관 메뉴 기반 자동 산정은 이 DB 설계에 포함하지 않는다.
4. 주문 상태 등의 값은 영문 코드로 저장한다. **(2026-11-29 승인)** 개별 코드 표기는 API명세 단계에서 최종 확정한다.
5. `payment.decline_reason` 컬럼을 둔다. **(2026-11-29 승인)**
6. `payment.approved_order_id`(승인 결제 중복 방지용 STORED 생성 컬럼)를 유지한다. **(2026-11-29 승인)** 기반 컬럼 `payment.order_id`의 FK 옵션과 충돌할 수 있는지는 MySQL 8.0 공식 매뉴얼의 "CREATE TABLE and Generated Columns" 항목으로 확인했다.
   - 매뉴얼에 따르면 STORED 생성 컬럼의 **기반 컬럼**에 건 FK는 `ON UPDATE`, `ON DELETE` 모두에서 `CASCADE`, `SET NULL`, `SET DEFAULT`를 쓸 수 없다.
   - 이 설계의 `fk_payment_order`는 `ON DELETE RESTRICT ON UPDATE RESTRICT`만 사용한다. `RESTRICT`는 매뉴얼의 금지 목록에 없으므로 충돌하지 않는다.
   - `approved_order_id` 자체에는 FK를 걸지 않고 UNIQUE 인덱스만 건다.
   - 따라서 `payment.order_id`의 FK 옵션을 나중에 `CASCADE`, `SET NULL`, `SET DEFAULT`로 바꾸지 않는다.
7. 주문일 기준은 Asia/Seoul이고 하루 승인 주문은 999건을 넘지 않는다.
8. 재료당 선택 수량은 1이다.
9. **MySQL 8.0.16 이상을 사용한다.** 이 문서의 CHECK 제약(3장 전체)은 8.0.16부터 적용된다. 8.0.16 미만에서는 CHECK 구문이 파싱만 되고 무시되므로, 그 버전에서는 DB가 규칙을 강제하지 않는다. MariaDB 등 다른 DBMS는 이 문서의 대상이 아니다.
10. 시드 데이터의 가격은 요구 분석 2.5에 따라 가정 값이다.
11. `ingredient_group`의 CHECK 해석: `(min_select, max_select) = (1, 1)` 고정은 프로틴 그룹에만 적용하고, 다른 그룹은 `min_select = 0`인 선택 그룹도 허용한다. 형태 그룹은 필수(`min_select >= 1`)라는 제약(`ck_ig_form_required`)을 두었다. 근거는 SR-03이다.
12. `orders`에 `status`와 `order_no`를 묶는 CHECK(`ck_orders_no_by_status`)를 둔다. `PENDING`이면 `order_no`가 NULL이고, 그 외 상태이면 NOT NULL이다. 번호 부여 시점 결정을 DB에서 보장하기 위한 제안이다.
13. 주문번호 일련번호의 "하루"는 `order_date` 기준이다. 번호를 부여하는 결제 승인 시 `order_date`를 승인일(Asia/Seoul)로 갱신하므로, 자정을 넘겨 승인되어도 승인일 기준으로 번호가 붙는다. 이에 따라 `PAID` 이후 주문의 `order_date`는 승인일이고, 주문 생성 시각은 `created_at`으로 확인한다. (6.3의 9 해결)
14. MySQL 8.0 공식 매뉴얼의 "CHECK Constraints" 항목에 따르면 FK 참조 동작(`ON UPDATE`, `ON DELETE`)은 CHECK에 쓰인 컬럼에 금지되고, 반대로 FK 참조 동작에 쓰인 컬럼에는 CHECK를 걸 수 없다. 이 설계에서 CHECK가 걸린 FK 컬럼은 `order_item.side_menu_id`이며 참조 동작을 명시하지 않는다. 매뉴얼에는 `RESTRICT`와 `NO ACTION`이 이 금지에 포함되는지 명시되어 있지 않다. 포함 여부는 6.3의 10에서 DDL 실행으로 확인한다.

### 6.3 미결 사항

| # | 항목 | 내용 | 상태 |
|---|---|---|---|
| 1 | 직원 인증 | UI-10에 "팀 확정 필요"로 명시됨. DB 범위 밖이라 `staff` 테이블을 만들지 않았다 | **해결 (2026-11-29)**: 고정 키 헤더 `X-Staff-Key`로 인증하고 키는 서버 환경변수로만 설정한다. DB 변경 없음 (API명세 1.3) |
| 2 | 결제 수단 확정 | 구현할 결제 수단 | **해결 (2026-11-29)**: UI-08 화면에 있는 수단만 코드로 정의한다. `CARD`(카드), `EASY_PAY`(간편결제). `payment.method` CHECK와 4.6에 반영 |
| 3 | 밥·콩·살사·토핑의 최소·최대 선택 수 | 시드 데이터로 확정 | 미결. 시드 작성 시 |
| 4 | 직접 만든 메뉴의 `item_name` 규칙 | 예: "직접 만든 볼 + 프로틴명" 등 | **해결 (2026-11-29)**: 서버가 만든다. 선택 재료가 어떤 추천 조합과 정확히 같으면 조합명, 아니면 `직접 만든 {형태 재료명}`. DB 변경 없음 (3.8, API명세 3.5) |
| 5 | 결과 불명확한 결제 시도의 기록 | UI-08은 "결과 불명확 시 기존 주문 상태 확인 후 재시도"라고만 정의한다. `result`는 승인·거절 2값이라 불명확 상태 값이 없다 | **해결 (2026-11-29)**: `payment.result`에 `UNKNOWN`을 추가한다. 서버가 모의 결제 결과를 받지 못하면 `UNKNOWN` 행을 기록·커밋하고 503으로 응답하며, 주문은 `PENDING`으로 남는다 (3.10, 4.4, 5.4, 6.1의 7) |
| 6 | 결제대기 주문 정리 정책 | 이탈로 남은 `PENDING` 주문의 처리 | **해결 (2026-11-29)**: 삭제하지 않고 직원 화면 조회에서만 제외한다 (5.5, 3.7) |
| 7 | 하루 주문 999건 초과 시 처리 | 형식이 `A###`이라 1000번째가 불가능하다 | **해결 (2026-11-29)**: 범위 밖. 하루 999건 초과는 고려하지 않으며 초과 시 서버 오류로 처리한다 |
| 8 | 주문번호 부여 시점 | 생성 시점 또는 결제 승인 시점 | **해결 (2026-11-29)**: 결제 승인 시 부여한다. `order_no`는 NULL 허용, `(order_date, order_no)` UNIQUE는 유지한다 (3.7, 5.3, 5.4) |
| 9 | 자정을 넘기는 승인 | 주문 생성이 23:59, 승인이 00:01이면 어제 `order_date` 기준으로 번호가 붙어, 새 날짜의 A001과 같은 번호가 화면에 함께 보일 수 있다. 제안: 번호를 부여할 때 `order_date`를 승인일로 갱신한다(컬럼 변경 없음, `NOT NULL` 유지) | **해결 (2026-11-29)**: 번호를 부여할 때 `order_date`를 승인일로 갱신한다. 컬럼 변경 없음, `NOT NULL` 유지 (3.7, 5.3, 6.2의 13) |
| 10 | DDL 실행 검증 | 이 문서의 DDL은 MySQL 8.0.16 이상에서 실행해 검증하지 않았다. 실행으로 확인할 대상은 다음과 같다. ① CHECK 제약 전체(3장) ② `payment.approved_order_id`(STORED 생성 컬럼, UNIQUE 인덱스, `order_id` FK의 조합) ③ `order_item.side_menu_id`(CHECK와 FK의 조합. `RESTRICT`와 `NO ACTION`이 6.2의 14의 금지에 포함되는지) ④ `ck_orders_no_by_status` | 미결. 백엔드 개발 시작 시점 |

## 7. 변경 이력

| 날짜 | 내용 | 이유 |
|---|---|---|
| 2026-11-29 | 최초 작성 (테이블 10개, ERD, enum, 핵심 규칙) | 요구 분석 명세서 3.3과 시스템 설계 문서를 기준으로 DB 설계를 확정하기 위해 |
| 2026-11-29 | `ingredient_group` CHECK 식을 문서에 그대로 명시하고, 선택 그룹(`min_select = 0`) 허용과 프로틴 (1,1) 고정을 구분함 (3.1) | 선택 그룹을 허용해야 하고 `min_select <= max_select`와 프로틴 규칙을 DB에서 보장하기 위해 |
| 2026-11-29 | 결제 수단을 `CARD`, `EASY_PAY`로 정의하고 `payment.method`에 CHECK 추가 (3.10, 4.6). 6.3의 2 해결 | UI-08 화면에 있는 수단만 코드로 정의하기로 결정함 |
| 2026-11-29 | 주문번호 부여 시점을 결제 승인 시로 변경. `orders.order_no` NULL 허용, `ck_orders_no_by_status` 추가, 5.3·5.4 재작성. 6.3의 8 해결, 9 신규 | 결제 이탈·거절 주문이 번호를 소모하지 않게 하고 SR-07, 그림 5-2와 맞추기 위해 |
| 2026-11-29 | `PENDING` 주문은 삭제하지 않고 직원 조회에서만 제외하도록 확정 (3.7, 5.5). 6.3의 6 해결 | 이탈 주문의 정리 정책을 결정함 |
| 2026-11-29 | 결제 처리를 트랜잭션 2개로 구분 (1.2의 6, 5.4) | 모의 결제 호출 중 DB 잠금을 잡지 않고, 번호 부여를 승인 반영 트랜잭션에 포함하기 위해 |
| 2026-11-29 | 영문 코드, `decline_reason`, `approved_order_id` 승인 표기. `approved_order_id`와 `order_id` FK 옵션 충돌 확인 결과, MySQL 8.0.16 이상 전제, 신규 가정 추가 (6.2) | 승인 결과와 확인 결과를 기록하기 위해 |
| 2026-11-29 | 6.2의 6·14의 근거를 MySQL 8.0 공식 매뉴얼로 교체하고, RESTRICT·NO ACTION의 CHECK 금지 포함 여부가 문서에 없음을 명시함. 6.3에 미결 10(DDL 실행 검증) 추가 | 승인 조건에 맞춰 근거를 공식 문서로 한정하고, DDL 실행 검증 시점을 백엔드 개발 시작으로 기록하기 위해 |
| 2026-11-29 | 5.3·5.4 트랜잭션 2의 처리 순서 수정: 주문 행 `SELECT ... FOR UPDATE`와 `PENDING` 확인을 `payment` INSERT보다 먼저 수행 | `payment` INSERT의 FK 공유 잠금과 이후 배타 잠금 요청의 경합으로 인한 데드락을 막기 위해 |
| 2026-11-29 | 주문번호 부여 시 `order_date`를 승인일로 갱신 (3.7, 5.3, 6.2의 13). 6.3의 9 해결 | 자정을 넘겨 승인되는 주문의 번호가 승인일 기준으로 붙게 하기 위해 |
| 2026-11-29 | 6.3의 7을 "범위 밖, 초과 시 서버 오류"로 해결 처리 | 하루 999건 초과는 고려하지 않기로 결정함 |
| 2026-11-29 | `payment.result`에 `UNKNOWN` 추가 (3.10, 4.4, 5.4, 2장 ERD). 모의 결제 결과를 받지 못하면 `UNKNOWN` 행을 기록·커밋하고 503으로 응답. 거절 기록은 커밋한 뒤 402로 응답. 6.1의 7 신규, 6.3의 5 해결 | 결과를 받지 못한 시도도 DB에 기록하고(요구 분석 2.4), 거절 예외로 롤백되어 기록이 사라지는 것을 막기 위해 |
| 2026-11-29 | 2장 ERD의 `order_date` 주석을 "생성일 저장 후 승인일로 갱신"으로 수정 | 3.7, 5.3의 변경 내용과 일치시키기 위해 |
| 2026-11-29 | 6.3의 1(직원 인증)과 4(`item_name` 규칙)를 해결 처리하고 3.8의 `item_name` 문구를 수정 | API명세에서 확정된 내용(고정 키 헤더, 서버 생성 이름 규칙)을 반영하기 위해 |
