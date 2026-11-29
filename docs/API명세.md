# API 명세 — 치폴레 주문 키오스크

- 작성: 소프트웨어공학(캡스톤디자인) 6조 치폴레
- 작성일: 2026-11-29
- 관련 문서: `DB설계.md` (테이블, enum, 주문·결제 트랜잭션)

## 1. 개요

### 1.1 기준 문서

| 문서 | 작성일 | 우선순위 |
|---|---|---|
| 시스템 설계 문서 (UI-01~10 화면 포함) | 2026-11-10 | 높음. 두 문서가 충돌하면 이 문서를 따른다 |
| 요구 분석 명세서 (3.1 통신 인터페이스, SR-01~09) | 2026-10-09 | 참고 |
| DB설계.md | 2026-11-29 | 데이터 규칙의 기준 |

### 1.2 공통 규칙

| 항목 | 규칙 |
|---|---|
| Base URL | `/api` |
| 형식 | 요청·응답 모두 JSON (`Content-Type: application/json`, UTF-8) |
| 메서드 | 조회는 `GET`, 생성·결제는 `POST`, 상태 변경은 `PATCH` |
| 필드명 | camelCase. 값이 없는 필드는 생략하지 않고 `null`로 응답에 포함한다. 오류 응답과 위반 항목(4.2)도 같다 |
| 금액 | 원 단위 정수 (예: `12800`) |
| 시각 | ISO-8601, 한국 시간 (예: `2026-11-29T12:30:15+09:00`) |
| 코드값 | 영문 enum. 목록은 6장 |
| 가격 | **요청은 가격을 받지 않는다.** 서버가 DB의 재료·메뉴 가격으로 계산해 응답한다. 요청에 가격 필드를 보내도 무시하고 사용하지 않는다 |
| 검증 | 재료 선택 개수, 품절, 수량(1~10) 검증은 서버가 수행한다. 화면의 검증은 안내용이다 |
| 세션 | 서버는 세션을 두지 않는다. 장바구니, 선택한 주문 유형, 회원 정보는 화면 상태이고 주문 생성 요청에 담겨 전달된다. 120초 무입력 초기화도 화면이 처리한다 |
| 카드 정보 | 카드번호, 유효기간, 비밀번호를 요청으로 받지 않는다 |
| 성능 목표 | 메뉴·추천 조합 조회는 1초 이내 (요구 분석 3.2) |
| SQL | 모든 SQL은 Prepared Statement를 쓴다 (요구 분석 3.5) |

### 1.3 직원 인증

`/api/staff/**`만 인증이 필요하다. 고객용 API는 인증이 없다.

| 항목 | 내용 |
|---|---|
| 방식 | 고정 키 헤더 `X-Staff-Key: <키>` |
| 키 설정 | 서버 환경변수로만 설정한다 (예: `STAFF_API_KEY`). 코드, 설정 파일, 저장소에 키를 넣지 않는다 |
| 화면 | 직원 화면(UI-10)은 처음 진입할 때 키 입력이 필요하다. 고객 화면 번들에는 키를 포함하지 않는다 |
| 실패 | 헤더가 없거나 값이 다르면 `401 STAFF_AUTH_FAILED`. 키 값은 로그에 남기지 않는다 |
| 근거 | 시스템 설계 UI-10 "서버에서 직원 권한을 확인한다", 요구 분석 2.4 "주문 상태 변경은 직원만" |

## 2. 엔드포인트 목록

| # | 메서드 | URL | 설명 | 호출 화면 | 근거 |
|---|---|---|---|---|---|
| 1 | GET | `/api/menu/combos` | 추천 조합 목록 (순위 상위 6개) | UI-03 | SR-02 |
| 2 | GET | `/api/menu/combos/{comboId}` | 추천 조합 상세 | UI-04 | SR-02 |
| 3 | GET | `/api/menu/ingredient-groups` | 재료그룹과 재료 (선택 규칙, 가격, 품절) | UI-05 | SR-01, SR-03 |
| 4 | GET | `/api/menu/side-menus` | 사이드·음료 목록 | UI-03 | SR-01 |
| 5 | GET | `/api/menu/custom/validate` | 재료 선택 검증, 가격 계산, 메뉴명 | UI-04, UI-05 | SR-03, SR-04 |
| 6 | GET | `/api/members/{memberNo}` | 멤버십 번호로 회원 조회 | UI-07 | SR-06 |
| 7 | POST | `/api/orders` | 주문 생성 (`PENDING`) | UI-08 | SR-07 |
| 8 | POST | `/api/orders/{orderId}/payments` | 결제 요청 | UI-08 | SR-07 |
| 9 | GET | `/api/orders/{orderId}` | 주문 상태와 마지막 결제 결과 조회 | UI-08, UI-09 | SR-07 |
| 10 | GET | `/api/staff/orders` | 직원용 주문 목록 | UI-10 | SR-08 |
| 11 | GET | `/api/staff/orders/{orderId}` | 직원용 주문 상세 | UI-10 | SR-08 |
| 12 | PATCH | `/api/staff/orders/{orderId}/status` | 주문 상태 변경 | UI-10 | SR-08 |

## 3. 엔드포인트 상세

예시의 메뉴명, 가격, ID는 설계 예시 값이다. 실제 값은 시드 데이터가 정한다. (DB설계 6.2의 10)

예시에 쓰는 재료 ID는 다음과 같다. 전체 목록은 아니다.

| 그룹 (groupId) | 재료 (ingredientId, 가격) |
|---|---|
| 형태 (1) | 볼 (1, 0), 부리또 (2, 0), 타코 (3, 0), 샐러드 (4, 0) |
| 밥 (2) | 백미 (5, 0), 현미 (6, 0) |
| 콩 (3) | 블랙빈 (7, 0), 핀토빈 (8, 0) |
| 프로틴 (4) | 치킨 (9, 12800), 스테이크 (10, 14800), 바바코아 (11, 14800, 품절), 카르니타스 (12, 13800), 소프리타스(비건) (13, 12800) |
| 살사 (5) | 살사 로하 (14, 0), 살사 베르데 (15, 0) |
| 토핑 (6) | 치즈 (16, 0), 화이타 야채 (17, 0), 과카몰리 (18, 2000) |

### 3.1 GET /api/menu/combos

추천 순위(`display_rank`) 상위 6개 조합을 순위순으로 응답한다. 개수는 6개로 고정이고 파라미터는 없다. (SR-02)

- 가격은 구성 재료의 가격 합계로 서버가 계산한다. (DB설계 5.1)
- 구성 재료 중 `available = false`가 하나라도 있으면 `available`은 `false`이다. 목록에는 그대로 포함한다. (UI-03 품절 배지)

응답 `200`:

```json
{
  "combos": [
    {
      "comboId": 1,
      "name": "치킨 부리또 볼",
      "description": "현미와 블랙빈을 올린 치킨 볼",
      "imageUrl": "https://example.com/images/combo-1.jpg",
      "displayRank": 1,
      "price": 12800,
      "available": true,
      "ingredients": [
        { "ingredientId": 1,  "name": "볼",      "stepOrder": 1 },
        { "ingredientId": 6,  "name": "현미",    "stepOrder": 2 },
        { "ingredientId": 7,  "name": "블랙빈",  "stepOrder": 3 },
        { "ingredientId": 9,  "name": "치킨",    "stepOrder": 4 },
        { "ingredientId": 14, "name": "살사 로하", "stepOrder": 5 },
        { "ingredientId": 16, "name": "치즈",    "stepOrder": 6 }
      ]
    },
    {
      "comboId": 3,
      "name": "바바코아 샐러드",
      "description": null,
      "imageUrl": "https://example.com/images/combo-3.jpg",
      "displayRank": 3,
      "price": 14800,
      "available": false,
      "ingredients": [
        { "ingredientId": 4,  "name": "샐러드",    "stepOrder": 1 },
        { "ingredientId": 5,  "name": "백미",      "stepOrder": 2 },
        { "ingredientId": 7,  "name": "블랙빈",    "stepOrder": 3 },
        { "ingredientId": 11, "name": "바바코아",  "stepOrder": 4 },
        { "ingredientId": 15, "name": "살사 베르데", "stepOrder": 5 },
        { "ingredientId": 17, "name": "화이타 야채", "stepOrder": 6 }
      ]
    }
  ]
}
```

(두 번째 조합 이후는 생략했다.)

| 상태 | 코드 | 상황 |
|---|---|---|
| 500 | `INTERNAL_ERROR` | 조회 실패. 화면은 안내와 [다시 불러오기]를 보여준다 (UI-03) |

### 3.2 GET /api/menu/combos/{comboId}

추천 조합 하나의 상세를 응답한다.

응답 `200`:

```json
{
  "comboId": 1,
  "name": "치킨 부리또 볼",
  "description": "현미와 블랙빈을 올린 치킨 볼",
  "imageUrl": "https://example.com/images/combo-1.jpg",
  "displayRank": 1,
  "price": 12800,
  "available": true,
  "unavailableIngredientIds": [],
  "ingredients": [
    { "ingredientId": 1, "name": "볼", "groupId": 1, "groupName": "형태", "stepOrder": 1, "price": 0, "available": true },
    { "ingredientId": 9, "name": "치킨", "groupId": 4, "groupName": "프로틴", "stepOrder": 4, "price": 12800, "available": true }
  ]
}
```

(`ingredients`는 일부만 표시했다.)

- `available = false`이면 [바로 담기]를 막고 [재료 변경] 또는 다른 메뉴 선택을 안내한다. (UI-04)

| 상태 | 코드 | 상황 |
|---|---|---|
| 404 | `COMBO_NOT_FOUND` | 없는 `comboId` |
| 400 | `INVALID_REQUEST` | `comboId`가 숫자가 아님 |

### 3.3 GET /api/menu/ingredient-groups

재료그룹을 `stepOrder` 순서로, 그룹별 재료와 함께 응답한다. UI-05의 6단계 화면이 사용한다.

- `required`는 `minSelect >= 1`로 서버가 계산한 값이다.
- `priceType`은 가격의 뜻이다. 프로틴 단계(`stepOrder = 4`)는 `BASE`(기본 가격), 그 외는 `EXTRA`(추가 요금)이다. (UI-05 가격 규칙)
- 화면은 이 값으로 선택에 따른 가격을 즉시 계산해 표시한다. 최종 가격은 서버가 확정한다 (3.5, 3.7).

응답 `200` (일부만 표시):

```json
{
  "groups": [
    {
      "groupId": 1, "name": "형태", "stepOrder": 1,
      "minSelect": 1, "maxSelect": 1, "required": true, "priceType": "EXTRA",
      "ingredients": [
        { "ingredientId": 1, "name": "볼", "price": 0, "available": true },
        { "ingredientId": 2, "name": "부리또", "price": 0, "available": true }
      ]
    },
    {
      "groupId": 4, "name": "프로틴", "stepOrder": 4,
      "minSelect": 1, "maxSelect": 1, "required": true, "priceType": "BASE",
      "ingredients": [
        { "ingredientId": 9,  "name": "치킨",   "price": 12800, "available": true },
        { "ingredientId": 11, "name": "바바코아", "price": 14800, "available": false }
      ]
    }
  ]
}
```

- 밥·콩·살사·토핑의 `minSelect`, `maxSelect`는 시드로 확정된다. (DB설계 6.3의 3)

| 상태 | 코드 | 상황 |
|---|---|---|
| 500 | `INTERNAL_ERROR` | 조회 실패 |

### 3.4 GET /api/menu/side-menus

사이드·음료 목록을 응답한다.

요청 쿼리:

| 이름 | 필수 | 설명 |
|---|---|---|
| `category` | 아니오 | `SIDE` 또는 `DRINK`. 생략하면 전체 |

응답 `200`:

```json
{
  "sideMenus": [
    { "sideMenuId": 3, "category": "DRINK", "name": "콜라", "description": null,
      "price": 2500, "imageUrl": "https://example.com/images/side-3.jpg", "available": true }
  ]
}
```

| 상태 | 코드 | 상황 |
|---|---|---|
| 400 | `INVALID_REQUEST` | `category`가 `SIDE`, `DRINK`이 아님 |
| 500 | `INTERNAL_ERROR` | 조회 실패 |

### 3.5 GET /api/menu/custom/validate

선택한 재료 조합을 검증하고, 가격과 장바구니에 표시할 메뉴명을 서버가 계산해 응답한다. UI-04의 [바로 담기]와 UI-05의 [담기]가 장바구니에 담기 전에 호출한다. 데이터를 바꾸지 않는 조회라서 `GET`이다.

요청 쿼리:

| 이름 | 필수 | 설명 |
|---|---|---|
| `ingredientIds` | 예 | 선택한 재료 ID를 쉼표로 구분 (예: `1,6,7,9,14,16`) |

검증 규칙 (DB설계 5.2):
1. 모든 재료가 존재하고 `available = true`여야 한다.
2. 그룹별 선택 개수가 `minSelect` 이상 `maxSelect` 이하여야 한다. 필수 그룹(형태, 프로틴)이 비어 있으면 위반이다.
3. 같은 재료를 중복 선택할 수 없다.

위반이 있어도 요청 자체는 정상이므로 `200`에 `valid: false`로 응답한다. 위반은 `violations`에 모두 담는다. 위반 항목의 형식은 4.2에 있다.

**메뉴명(`itemName`) 규칙** (DB설계 `order_item.item_name`, 미결 4 해결):
- 선택한 재료 집합이 어떤 추천 조합의 구성 재료와 정확히 같으면 그 조합명을 쓴다. 같은 조합이 여럿이면 `displayRank`가 낮은 쪽이다.
- 아니면 `직접 만든 {형태 재료명}`을 쓴다. 예: `직접 만든 볼`. 형태 재료가 여럿이면 `·`로 잇는다.
- 클라이언트는 이름을 보내지 않는다. 주문 생성(3.7)에서도 서버가 같은 규칙으로 이름을 만들어 저장한다.

응답 `200` (유효):

```json
{
  "valid": true,
  "price": 12800,
  "itemName": "치킨 부리또 볼",
  "matchedComboId": 1,
  "items": [
    { "ingredientId": 1, "name": "볼",   "groupId": 1, "stepOrder": 1, "price": 0 },
    { "ingredientId": 9, "name": "치킨", "groupId": 4, "stepOrder": 4, "price": 12800 }
  ],
  "violations": []
}
```

(`items`는 일부만 표시했다.)

응답 `200` (`ingredientIds=1,6`, 프로틴 없음):

```json
{
  "valid": false,
  "price": 0,
  "itemName": null,
  "matchedComboId": null,
  "items": [
    { "ingredientId": 1, "name": "볼",   "groupId": 1, "stepOrder": 1, "price": 0 },
    { "ingredientId": 6, "name": "현미", "groupId": 2, "stepOrder": 2, "price": 0 }
  ],
  "violations": [
    {
      "code": "INGREDIENT_COUNT_VIOLATION",
      "message": "프로틴은 1개를 선택해야 해요.",
      "itemIndex": null,
      "groupId": 4, "ingredientId": null, "sideMenuId": null,
      "min": 1, "max": 1, "selected": 0
    }
  ]
}
```

- 유효하지 않으면 `itemName`은 `null`이고, `price`는 존재하는 선택 재료의 가격 합이다.

| 상태 | 코드 | 상황 |
|---|---|---|
| 400 | `INVALID_REQUEST` | `ingredientIds`가 없거나 비어 있거나 숫자 목록이 아님 |

### 3.6 GET /api/members/{memberNo}

8자리 멤버십 번호로 회원을 조회한다. 조회만 제공하고 가입, 포인트 사용·적립은 없다. (UI-07)

- 번호는 8자리 숫자다. 화면에서 입력 중과 조회 후에 마스킹해 표시한다.
- 응답의 번호는 마스킹된 값이다. 원본 번호는 응답에 넣지 않는다.

응답 `200`:

```json
{
  "maskedMemberNo": "•••• 5678",
  "nickname": "치폴레팬",
  "points": 1250
}
```

| 상태 | 코드 | 상황 |
|---|---|---|
| 400 | `INVALID_MEMBER_NO` | 8자리 숫자가 아님 |
| 404 | `MEMBER_NOT_FOUND` | 없는 번호. 화면은 재입력 또는 비회원 진행을 안내한다 |
| 500 | `INTERNAL_ERROR` | 조회 오류. 화면은 재입력 또는 비회원 진행을 안내한다 |

### 3.7 POST /api/orders

장바구니 내용으로 주문을 만든다. 주문은 `PENDING`으로 저장하고 결제는 하지 않는다. 주문번호(`orderNo`)는 결제 승인 때 부여하므로 이 응답에서는 `null`이다. (DB설계 5.3, 5.4 트랜잭션 1)

요청:

```json
{
  "orderType": "DINE_IN",
  "memberNo": "12345678",
  "items": [
    { "itemType": "CUSTOM", "ingredientIds": [1, 6, 7, 9, 14, 16], "quantity": 1 },
    { "itemType": "CUSTOM", "ingredientIds": [1, 6, 7, 9, 14, 16, 18], "quantity": 1 },
    { "itemType": "SIDE", "sideMenuId": 3, "quantity": 2 }
  ]
}
```

| 필드 | 필수 | 설명 |
|---|---|---|
| `orderType` | 예 | `DINE_IN`(매장) 또는 `TAKEOUT`(포장) |
| `memberNo` | 아니오 | 멤버십 번호 8자리. 서버가 `member_id`로 변환해 주문에 연결한다. 생략하거나 `null`이면 비회원 주문이다 |
| `items` | 예 | 1개 이상 |
| `items[].itemType` | 예 | `CUSTOM`(재료로 구성한 메뉴, 추천 조합 포함) 또는 `SIDE`(사이드·음료) |
| `items[].ingredientIds` | `CUSTOM`일 때 | 선택한 재료 ID 목록 |
| `items[].sideMenuId` | `SIDE`일 때 | 사이드·음료 ID |
| `items[].quantity` | 예 | 1~10 |

- 가격, 메뉴명 필드는 없다. 서버가 3.5의 규칙으로 검증하고 계산한다.
- `CUSTOM` 항목은 3.5와 같은 규칙으로 검증한다. 추천 조합 그대로든 재료를 바꾼 것이든 같다.
- 서버는 재료명, 가격, 단가를 주문 시점 값으로 저장한다. (DB설계 스냅샷)
- 합계는 `Σ(단가 × 수량)`이다.

응답 `201` (`Location: /api/orders/101`):

```json
{
  "orderId": 101,
  "orderNo": null,
  "orderType": "DINE_IN",
  "status": "PENDING",
  "member": { "maskedMemberNo": "•••• 5678", "nickname": "치폴레팬" },
  "items": [
    {
      "orderItemId": 201, "itemType": "CUSTOM", "itemName": "치킨 부리또 볼", "sideMenuId": null,
      "quantity": 1, "unitPrice": 12800, "subtotal": 12800,
      "ingredients": [
        { "ingredientId": 1, "name": "볼",   "stepOrder": 1, "price": 0 },
        { "ingredientId": 9, "name": "치킨", "stepOrder": 4, "price": 12800 }
      ]
    },
    {
      "orderItemId": 202, "itemType": "CUSTOM", "itemName": "직접 만든 볼", "sideMenuId": null,
      "quantity": 1, "unitPrice": 14800, "subtotal": 14800,
      "ingredients": [
        { "ingredientId": 18, "name": "과카몰리", "stepOrder": 6, "price": 2000 }
      ]
    },
    {
      "orderItemId": 203, "itemType": "SIDE", "itemName": "콜라", "sideMenuId": 3,
      "quantity": 2, "unitPrice": 2500, "subtotal": 5000,
      "ingredients": []
    }
  ],
  "totalAmount": 32600,
  "createdAt": "2026-11-29T12:30:15+09:00"
}
```

(`ingredients`는 일부만 표시했다.)

| 상태 | 코드 | 상황 |
|---|---|---|
| 400 | `INVALID_REQUEST` | JSON 형식 오류, 필수 필드 없음, `items`가 비어 있음, enum 값 오류, `memberNo` 형식 오류 |
| 422 | `ORDER_VALIDATION_FAILED` | 업무 규칙 위반. `details`에 위반을 모두 담는다 (재료 선택 개수, 품절, 중복, 없는 재료·메뉴, 수량 범위, 없는 `memberNo`) |
| 500 | `INTERNAL_ERROR` | 저장 실패. 하루 999건 초과도 서버 오류로 처리한다 (DB설계 6.3의 7) |

### 3.8 POST /api/orders/{orderId}/payments

주문에 대한 결제를 요청한다. 거절된 뒤 같은 주문에 다시 요청하면 `payment`에 새 행이 쌓인다. (주문 : 결제 = 1 : N)

요청:

```json
{ "method": "CARD" }
```

| 필드 | 필수 | 설명 |
|---|---|---|
| `method` | 예 | `CARD`(카드) 또는 `EASY_PAY`(간편결제). UI-08의 수단만 정의한다 |

- 결제 금액은 요청으로 받지 않는다. 서버가 주문의 `totalAmount`를 쓴다.
- 실제 카드번호, 유효기간, 비밀번호는 받지 않는다. 모의 결제다.

**처리 순서** (DB설계 5.3, 5.4)

1. 주문이 없으면 `404`, `PENDING`이 아니면 `409`로 응답한다.
2. 모의 결제 모듈에 `approve(금액, 결제수단)`을 호출한다. DB 트랜잭션 밖에서 호출한다.
3. 결과를 반영하는 트랜잭션을 연다. 주문 행을 `FOR UPDATE`로 잠그고 `PENDING`을 다시 확인한 뒤, `payment`에 결과를 기록한다.
4. 승인이면 같은 트랜잭션에서 주문번호를 부여하고 `PAID`로 바꾼다.
5. **커밋한 뒤** 결과에 따라 응답한다.

| 모의 결제 결과 | `payment.result` | 주문 | 응답 |
|---|---|---|---|
| 승인 | `APPROVED` | `PAID`, `orderNo` 부여 | `201` |
| 거절 | `DECLINED` | `PENDING` 유지 | `402 PAYMENT_DECLINED` |
| 결과를 받지 못함 (타임아웃, 예외) | `UNKNOWN` | `PENDING` 유지 | `503 PAYMENT_RESULT_UNKNOWN` |

- **거절 기록은 커밋한 뒤 402로 응답한다.** 거절을 예외로 던져 트랜잭션이 롤백되면 `payment` 기록이 사라진다. 서버는 거절을 결과 값으로 처리하고, 커밋이 끝난 뒤에 402 응답으로 바꾼다.
- 결과 불명확도 `UNKNOWN` 행을 기록하고 커밋한 뒤 503으로 응답한다.
- 같은 주문에 동시에 결제 요청이 들어오면 먼저 잠근 요청만 진행하고, 나머지는 `409 ORDER_NOT_PAYABLE`이다. 화면은 처리 중 버튼을 비활성화해 중복 클릭을 막는다. (UI-08)

응답 `201` (승인):

```json
{
  "paymentId": 1,
  "orderId": 101,
  "orderNo": "A023",
  "orderType": "DINE_IN",
  "orderStatus": "PAID",
  "method": "CARD",
  "amount": 32600,
  "result": "APPROVED",
  "attemptedAt": "2026-11-29T12:30:42+09:00"
}
```

응답 `402` (거절):

```json
{
  "error": {
    "code": "PAYMENT_DECLINED",
    "message": "결제가 거절되었어요. 다시 시도하거나 이전 화면으로 돌아가 주세요.",
    "retryable": true,
    "details": [],
    "data": {
      "paymentId": 2,
      "orderId": 101,
      "orderStatus": "PENDING",
      "result": "DECLINED",
      "declineReason": "한도 초과(모의)"
    }
  }
}
```

응답 `503` (결과 불명확):

```json
{
  "error": {
    "code": "PAYMENT_RESULT_UNKNOWN",
    "message": "결제 결과를 확인하지 못했어요. 주문 상태를 확인한 뒤 다시 시도해 주세요.",
    "retryable": true,
    "details": [],
    "data": { "paymentId": 3, "orderId": 101, "orderStatus": "PENDING", "result": "UNKNOWN" }
  }
}
```

| 상태 | 코드 | 상황 |
|---|---|---|
| 400 | `INVALID_REQUEST` | `method`가 없거나 `CARD`, `EASY_PAY`가 아님 |
| 402 | `PAYMENT_DECLINED` | 모의 결제 거절. 장바구니와 회원 정보는 화면이 유지하고 재시도·돌아가기를 제공한다 |
| 404 | `ORDER_NOT_FOUND` | 없는 `orderId` |
| 409 | `ORDER_NOT_PAYABLE` | 주문이 `PENDING`이 아님 (이미 결제됨, 동시 요청). `data.orderStatus`에 현재 상태 |
| 503 | `PAYMENT_RESULT_UNKNOWN` | 모의 결제 결과를 받지 못함 |
| 500 | `INTERNAL_ERROR` | 그 밖의 서버 오류 (번호 부여 실패 포함) |

### 3.9 GET /api/orders/{orderId}

주문의 현재 상태와 마지막 결제 결과를 응답한다. 결제 응답을 받지 못했거나 결과가 불명확할 때 화면이 "기존 주문 상태 확인"에 쓴다. (UI-08)

응답 `200`:

```json
{
  "orderId": 101,
  "orderNo": "A023",
  "orderType": "DINE_IN",
  "status": "PAID",
  "totalAmount": 32600,
  "items": [
    { "orderItemId": 201, "itemType": "CUSTOM", "itemName": "치킨 부리또 볼", "quantity": 1, "unitPrice": 12800, "subtotal": 12800 },
    { "orderItemId": 203, "itemType": "SIDE", "itemName": "콜라", "quantity": 2, "unitPrice": 2500, "subtotal": 5000 }
  ],
  "lastPayment": {
    "paymentId": 1,
    "method": "CARD",
    "amount": 32600,
    "result": "APPROVED",
    "attemptedAt": "2026-11-29T12:30:42+09:00"
  }
}
```

- `lastPayment`는 `attempted_at`이 가장 늦은 결제 시도다. 시도가 없으면 `null`이다.
- 화면의 판단: `status`가 `PAID`면 `orderNo`로 UI-09로 간다. `PENDING`이면 `lastPayment.result`를 보고 재시도한다.

| 상태 | 코드 | 상황 |
|---|---|---|
| 404 | `ORDER_NOT_FOUND` | 없는 `orderId` |

### 3.10 GET /api/staff/orders

직원용 주문 목록을 응답한다. `X-Staff-Key`가 필요하다. (1.3)

**기본 조회 조건은 `status <> 'PENDING'`이다.** 결제완료 이후 주문만 보인다. 결제 도중 이탈해 남은 `PENDING` 주문은 목록에 나오지 않는다. (DB설계 3.7, 5.5)

요청 쿼리 (모두 선택):

| 이름 | 설명 |
|---|---|
| `status` | `PAID`, `COOKING`, `READY`, `PICKED_UP` 중 하나. 생략하면 `PENDING`을 뺀 전체. `PENDING`을 지정하면 400 |
| `date` | `YYYY-MM-DD`. `order_date`(승인일)가 이 날짜인 주문만. 생략하면 날짜 제한 없음 |

- 정렬: 승인일 내림차순, 주문번호 내림차순. 최근 주문이 위에 온다. (UI-10 예시 A023, A022, A021)

**새 주문 반영 방식**
- 직원 화면은 5초마다 이 API를 다시 호출한다(주기적 조회). 새 결제 승인 주문은 최대 약 5초 안에 목록에 나타난다.
- [새로고침] 버튼은 즉시 한 번 호출한다.
- 화면은 `date`에 오늘 날짜를 보내 당일 주문만 표시한다.
- 상태 변경(3.12)이 성공하거나 409로 실패하면 즉시 다시 조회한다.
- 조회가 실패하면 기존 목록을 유지하고 재조회 안내를 보여준다. 선택해 둔 주문은 유지한다. (UI-10)
- 간격 5초는 가정이다. (7.3)

응답 `200`:

```json
{
  "orders": [
    {
      "orderId": 101, "orderNo": "A023", "orderType": "DINE_IN", "status": "PAID",
      "totalAmount": 32600,
      "items": [
        { "itemName": "치킨 부리또 볼", "quantity": 1 },
        { "itemName": "콜라", "quantity": 2 }
      ],
      "updatedAt": "2026-11-29T12:30:42+09:00"
    },
    {
      "orderId": 99, "orderNo": "A022", "orderType": "TAKEOUT", "status": "COOKING",
      "totalAmount": 29600,
      "items": [ { "itemName": "스테이크 부리또", "quantity": 2 } ],
      "updatedAt": "2026-11-29T12:28:10+09:00"
    }
  ]
}
```

| 상태 | 코드 | 상황 |
|---|---|---|
| 400 | `INVALID_REQUEST` | `status`가 허용 값이 아님(`PENDING` 포함), `date` 형식 오류 |
| 401 | `STAFF_AUTH_FAILED` | 키 없음 또는 불일치 |
| 500 | `INTERNAL_ERROR` | 조회 실패 |

### 3.11 GET /api/staff/orders/{orderId}

직원용 주문 상세를 응답한다. 주문 구성과 유형을 보여준다. (UI-10)

응답 `200`:

```json
{
  "orderId": 101,
  "orderNo": "A023",
  "orderType": "DINE_IN",
  "status": "PAID",
  "totalAmount": 32600,
  "items": [
    {
      "orderItemId": 201, "itemType": "CUSTOM", "itemName": "치킨 부리또 볼", "quantity": 1,
      "ingredients": [
        { "name": "볼", "stepOrder": 1 },
        { "name": "치킨", "stepOrder": 4 }
      ]
    },
    { "orderItemId": 203, "itemType": "SIDE", "itemName": "콜라", "quantity": 2, "ingredients": [] }
  ],
  "createdAt": "2026-11-29T12:30:15+09:00",
  "updatedAt": "2026-11-29T12:30:42+09:00"
}
```

(`ingredients`는 일부만 표시했다.) 회원 정보는 직원 화면에 필요하지 않아 포함하지 않는다.

| 상태 | 코드 | 상황 |
|---|---|---|
| 401 | `STAFF_AUTH_FAILED` | 키 없음 또는 불일치 |
| 404 | `ORDER_NOT_FOUND` | 없는 `orderId`. `PENDING` 주문도 직원에게는 없는 것으로 본다 |

### 3.12 PATCH /api/staff/orders/{orderId}/status

주문 상태를 한 단계 바꾼다. 현재 상태(`from`)와 바꿀 상태(`to`)를 함께 받는다. `X-Staff-Key`가 필요하다.

요청:

```json
{ "from": "PAID", "to": "COOKING" }
```

허용되는 변경은 다음 세 가지뿐이다. (SR-08, UI-10)

| from | to | 화면 버튼 |
|---|---|---|
| `PAID` | `COOKING` | [조리 시작] |
| `COOKING` | `READY` | [준비 완료] |
| `READY` | `PICKED_UP` | [수령 완료] |

**검사 순서**
1. 인증 (`401`)
2. 요청 형식, enum 값 (`400`)
3. 주문 존재 여부. `PENDING` 주문은 없는 것으로 본다 (`404`)
4. `from → to`가 위 표의 세 쌍인지. 건너뛰기, 되돌리기, `PENDING`이 끼는 경우는 모두 불가 (`422`)
5. `UPDATE orders SET status = :to WHERE order_id = :id AND status = :from`. 영향 행이 0이면 다른 직원이 먼저 바꾼 것이다 (`409`)

응답 `200`:

```json
{ "orderId": 101, "orderNo": "A023", "status": "COOKING", "updatedAt": "2026-11-29T12:35:00+09:00" }
```

응답 `409` (다른 직원이 먼저 변경):

```json
{
  "error": {
    "code": "STATUS_CONFLICT",
    "message": "다른 직원이 먼저 상태를 변경했어요. 최신 상태를 확인해 주세요.",
    "retryable": false,
    "details": [],
    "data": { "orderId": 101, "currentStatus": "READY" }
  }
}
```

| 상태 | 코드 | 상황 |
|---|---|---|
| 400 | `INVALID_REQUEST` | 필드 없음, enum 값 오류 |
| 401 | `STAFF_AUTH_FAILED` | 키 없음 또는 불일치 |
| 404 | `ORDER_NOT_FOUND` | 없는 주문 또는 `PENDING` 주문 |
| 409 | `STATUS_CONFLICT` | 현재 상태가 `from`과 다름. `data.currentStatus`로 최신 상태를 알려주고 화면은 다시 조회한다 |
| 422 | `INVALID_STATUS_TRANSITION` | 허용되지 않는 `from → to` |
| 500 | `INTERNAL_ERROR` | 갱신 실패. 화면은 기존 상태를 유지하고 재조회를 안내한다 (UI-10) |

## 4. 오류 응답

### 4.1 형식

모든 오류는 아래 형식이다.

```json
{
  "error": {
    "code": "ORDER_VALIDATION_FAILED",
    "message": "주문 내용을 확인해 주세요.",
    "retryable": false,
    "details": [],
    "data": null
  }
}
```

| 필드 | 설명 |
|---|---|
| `code` | 오류 코드. 화면은 이 값으로 분기한다 |
| `message` | 고객·직원에게 보여줄 수 있는 한국어 안내 문구 |
| `retryable` | 같은 요청을 다시 보내면 성공할 수 있는지 |
| `details` | 위반 항목 목록 (4.2). 없으면 빈 배열 |
| `data` | 코드별 추가 정보. 없으면 `null` (결제 오류의 `paymentId`, 상태 충돌의 `currentStatus` 등) |

서버 내부 정보(스택, SQL, 키)는 응답에 넣지 않는다.

### 4.2 위반 항목 (`violations`, `details`)

3.5의 `violations`와 오류 응답의 `details`는 같은 형식이다.

| 필드 | 설명 |
|---|---|
| `code` | 위반 코드 (아래 표) |
| `message` | 안내 문구 |
| `itemIndex` | 주문 생성 요청에서 위반이 발생한 `items`의 위치(0부터). 해당 없으면 `null` |
| `groupId`, `ingredientId`, `sideMenuId` | 관련 대상. 해당 없으면 `null` |
| `min`, `max`, `selected` | 선택 개수 위반일 때 규칙과 실제 선택 개수. 해당 없으면 `null` |

| 위반 코드 | 설명 |
|---|---|
| `INGREDIENT_COUNT_VIOLATION` | 그룹별 선택 개수가 최소·최대를 벗어남 (필수 그룹이 비어 있는 경우 포함) |
| `INGREDIENT_UNAVAILABLE` | 품절 재료 선택 |
| `INGREDIENT_NOT_FOUND` | 없는 재료 ID |
| `INGREDIENT_DUPLICATED` | 같은 재료를 중복 선택 |
| `SIDE_MENU_NOT_FOUND` | 없는 사이드·음료 ID |
| `SIDE_MENU_UNAVAILABLE` | 품절 사이드·음료 |
| `QUANTITY_OUT_OF_RANGE` | 수량이 1~10을 벗어남 |
| `MEMBER_NOT_FOUND` | 주문 생성 요청의 `memberNo`가 없는 번호 |

### 4.3 오류 코드

| HTTP | 코드 | 설명 | `retryable` |
|---|---|---|---|
| 400 | `INVALID_REQUEST` | 형식·타입·enum·필수 필드 오류 | false |
| 400 | `INVALID_MEMBER_NO` | 멤버십 번호가 8자리 숫자가 아님 | false |
| 401 | `STAFF_AUTH_FAILED` | 직원 키 없음 또는 불일치 | false |
| 402 | `PAYMENT_DECLINED` | 모의 결제 거절 | true |
| 404 | `COMBO_NOT_FOUND` | 없는 추천 조합 | false |
| 404 | `MEMBER_NOT_FOUND` | 없는 멤버십 번호 (조회) | false |
| 404 | `ORDER_NOT_FOUND` | 없는 주문 | false |
| 409 | `ORDER_NOT_PAYABLE` | `PENDING`이 아닌 주문에 결제 요청 | false |
| 409 | `STATUS_CONFLICT` | 상태 변경 중 현재 상태가 `from`과 다름 | false |
| 422 | `ORDER_VALIDATION_FAILED` | 주문 생성의 업무 규칙 위반 (`details`에 4.2의 위반) | false |
| 422 | `INVALID_STATUS_TRANSITION` | 허용되지 않는 상태 변경 | false |
| 500 | `INTERNAL_ERROR` | 서버 오류 | true |
| 503 | `PAYMENT_RESULT_UNKNOWN` | 모의 결제 결과를 받지 못함 | true |

## 5. 화면-API 매핑

장바구니는 DB에 없는 화면 상태라서 장바구니 전용 API는 없다. 수량 변경, 수정, 삭제, 전체 비우기는 화면에서 처리한다.

| 화면 | 호출하는 API | 비고 |
|---|---|---|
| UI-01 주문 시작 | 없음 | 장바구니와 회원 정보를 비운 상태로 시작 |
| UI-02 주문 유형 | 없음 | 선택한 `orderType`을 화면이 보관 |
| UI-03 메뉴 목록 | #1 `GET /api/menu/combos`<br>#4 `GET /api/menu/side-menus` | 조회 실패 시 [다시 불러오기]. 사이드·음료 담기는 화면 상태에 추가 |
| UI-04 추천 조합 상세 | #2 `GET /api/menu/combos/{comboId}`<br>#5 `GET /api/menu/custom/validate` | [바로 담기]는 #5로 검증 후 담기. [재료 변경]은 #2의 재료를 미리 선택한 UI-05로 이동 |
| UI-05 재료 선택 | #3 `GET /api/menu/ingredient-groups`<br>#5 `GET /api/menu/custom/validate` | 선택 중 가격은 #3의 가격으로 화면이 즉시 계산. [담기]에서 #5로 검증하고 `itemName`, `price` 확정 |
| UI-06 장바구니 | 없음 | 총액은 화면이 표시용으로 계산. 최종 계산은 #7 |
| UI-07 멤버십 조회 | #6 `GET /api/members/{memberNo}` | [비회원으로 진행]은 호출 없음 |
| UI-08 결제 | #7 `POST /api/orders`<br>#8 `POST /api/orders/{orderId}/payments`<br>#9 `GET /api/orders/{orderId}` | 아래 시나리오 참조 |
| UI-09 주문 완료 | 없음 | #8의 응답(`orderNo`, `orderType`, `amount`)을 표시. 새로고침 등으로 값이 없으면 #9 |
| UI-10 주문 관리 | #10 `GET /api/staff/orders`<br>#11 `GET /api/staff/orders/{orderId}`<br>#12 `PATCH /api/staff/orders/{orderId}/status` | 모두 `X-Staff-Key` 필요. 목록은 5초마다 재조회 |

### UI-08 결제 시나리오

[결제] 버튼을 누르면 화면은 #7 다음에 #8을 이어서 호출한다. 처리 중에는 버튼을 비활성화한다.

```mermaid
sequenceDiagram
    participant UI as 키오스크 화면
    participant API as 서버
    participant MOCK as 모의 결제 모듈
    participant DB as MySQL
    UI->>API: POST /api/orders
    API->>DB: 주문 저장 (PENDING)
    API-->>UI: 201 orderId, totalAmount
    UI->>API: POST /api/orders/:orderId/payments
    API->>MOCK: approve(금액, 결제수단)
    MOCK-->>API: 승인 또는 거절 또는 결과 없음
    API->>DB: 주문 행 잠금, PENDING 확인, payment 기록, 커밋
    alt 승인
        API->>DB: 주문번호 부여, PAID (같은 트랜잭션)
        API-->>UI: 201 orderNo
        UI->>UI: UI-09 표시
    else 거절
        API-->>UI: 402 PAYMENT_DECLINED (커밋 후 응답)
    else 결과 불명확
        API-->>UI: 503 PAYMENT_RESULT_UNKNOWN (커밋 후 응답)
    end
```

| 상황 | 화면 동작 |
|---|---|
| #8 `201` | UI-09로 이동. 장바구니·회원 정보는 UI-09의 [처음으로]에서 초기화 |
| #8 `402` | 장바구니와 회원 정보를 유지하고 [재시도], [돌아가기] 제공. [재시도]는 같은 `orderId`로 #8만 다시 호출 |
| #8 `503`, 네트워크 오류, 응답 없음 | #9로 주문 상태를 확인한다. `PAID`면 UI-09로, `PENDING`이면 `lastPayment`를 보고 #8 재시도 |
| 거절 후 [돌아가기]로 장바구니를 바꾼 경우 | 새로 #7을 호출한다. 이전 `PENDING` 주문은 DB에 남는다 (DB설계 5.5) |
| #7 `422` | `details`의 위반을 안내하고 UI-06으로 돌아간다 (품절 등) |
| #8 `409 ORDER_NOT_PAYABLE` | #9로 상태를 확인한다 |

## 6. 열거형과 상태 전이

### 6.1 열거형

| 이름 | 값 | 사용처 |
|---|---|---|
| `OrderType` | `DINE_IN`(매장), `TAKEOUT`(포장) | 주문 생성, 주문 응답 |
| `OrderStatus` | `PENDING`(결제대기), `PAID`(결제완료), `COOKING`(조리중), `READY`(준비완료), `PICKED_UP`(수령완료) | 주문 응답, 상태 변경 |
| `ItemType` | `CUSTOM`, `SIDE` | 주문 항목 |
| `SideCategory` | `SIDE`(사이드), `DRINK`(음료) | 사이드·음료 |
| `PaymentMethod` | `CARD`(카드), `EASY_PAY`(간편결제) | 결제 요청 |
| `PaymentResult` | `APPROVED`(승인), `DECLINED`(거절), `UNKNOWN`(결과 불명확) | 결제 응답, 마지막 결제 |
| `PriceType` | `BASE`(기본 가격), `EXTRA`(추가 요금) | 재료그룹 |

### 6.2 주문 상태 전이

```
PENDING → PAID → COOKING → READY → PICKED_UP
```

| 전이 | 일으키는 API | 비고 |
|---|---|---|
| `PENDING` → `PAID` | #8 결제 승인 | 주문번호가 이때 부여된다 |
| `PAID` → `COOKING` | #12 | 직원 |
| `COOKING` → `READY` | #12 | 직원 |
| `READY` → `PICKED_UP` | #12 | 직원 |

- 이 순서만 허용한다. 건너뛰기와 되돌리기는 `422 INVALID_STATUS_TRANSITION`이다.
- 직원 API는 `PENDING` 주문을 보여주지 않고 `PENDING`으로의 변경도 허용하지 않는다.
- `결제거절` 상태는 없다. 거절은 `payment.result = DECLINED`로만 남고 주문은 `PENDING`이다.

## 7. 문서 간 차이, 영향, 가정, 미결

### 7.1 문서 간 차이

| # | 항목 | 내용 | 이 문서의 처리 |
|---|---|---|---|
| 1 | 주문 생성과 결제 요청 | 시스템 설계 그림 5-2는 2번 메시지가 "주문 생성 및 결제 요청" 한 번이다. 요구 분석 그림 3은 12번 주문 생성, 13번 결제 요청으로 나뉜다 | 분리한다 (#7, #8). 거절 후 재시도가 같은 주문에 쌓이는 1 : N 구조 때문이다 |
| 2 | 완료 화면 자동 복귀 | 시스템 설계 4장 표와 요구 분석은 120초이고, UI-09는 "자동 복귀 시간은 구현 시 팀이 확정"이라고 한다 | 확정된 결정(120초 무입력 초기화)을 따른다. 서버 API와 무관하다 |
| 3 | 결제 결과 값 | 요구 분석 3.3은 승인·거절 2값이다 | `UNKNOWN`을 추가했다 (DB설계 6.1의 7) |
| 4 | 직원 인증 | UI-10은 "요구분석서에 상세 정의가 없어 팀 확정이 필요하다"고 한다 | 고정 키 헤더로 확정 (1.3) |
| 5 | 재료 검증의 메서드 | 요구 분석 3.1은 조회 GET, 생성·결제 POST, 상태 변경 PATCH이다 | 검증은 데이터를 바꾸지 않으므로 `GET`으로 한다 (#5). 규칙과 어긋나지 않는다 |
| 6 | 가격 계산 시점 | 요구 분석 3.2는 재료 선택 시 가격이 0.1초 안에 바뀌어야 한다고 하고, SR-04는 시스템이 계산한다고 한다 | 화면이 받아 둔 가격으로 표시용 계산을 하고, 서버는 #5와 #7에서 확정한다 |

### 7.2 영향받는 문서 목록

이 문서가 만든 변경이다. 아래 문서는 **수정하지 않았다.** 팀 승인 후에만 고친다.

| 문서 | 위치 | 영향 내용 |
|---|---|---|
| 시스템 설계 문서 | 그림 5-2 (5.3) | 2번 메시지 "주문 생성 및 결제 요청"을 "주문 생성 요청"과 "결제 요청"으로 나눈다. 3~4번(주문 저장, 저장 완료 답신)은 주문 생성 요청 쪽에, 5~9번(승인 요청, 상태 변경, 번호 발급)은 결제 요청 쪽에 둔다 |
| 시스템 설계 문서 | 그림 5-2 (5.3) | 7번 "주문 상태 변경(결제완료)" 단계에서 결제 이력 기록, 주문번호 부여, `order_date` 갱신이 함께 일어남을 반영한다. 거절·결과 불명확 분기가 현재 그림에 없다 |
| 시스템 설계 문서 | 5.3 설명문 | "고객의 장바구니 결제 요청부터…" 서술을 두 요청 흐름에 맞게 고친다 |
| 시스템 설계 문서 | UI-10 (4.10) | 직원 인증 방식이 "고정 키 헤더"로 확정됨을 반영한다. **화면에 키 입력 UI가 필요하다.** 현재 UI-10 화면 디자인에는 없다 |
| 시스템 설계 문서 | UI-10 (4.10) | 새 주문 반영 방식(5초 주기 조회)을 설명에 추가한다. 현재는 [새로고침] 버튼만 있다 |
| 시스템 설계 문서 | UI-08 (4.8) | "결과 불명확 시 기존 주문 상태 확인 후 재시도"의 구체 방법(#9 조회 후 #8 재시도)을 보강한다 |
| 시스템 설계 문서 | UI-09 (4.9), 4장 표 | 자동 복귀 시간 문구를 120초로 통일한다 (7.1의 2) |
| 시스템 설계 문서 | 5.1 클래스 | `Payment.result`의 값에 `UNKNOWN`이 추가됨. `Order.status`에 `PENDING`(결제대기)이 포함됨을 표기할지 팀이 정한다 |
| 요구 분석 명세서 | 3.3 DB 요구 사항 | 결제 결과 "승인·거절"에 결과 불명확이 추가됨. 재료그룹, 사이드·음료 테이블 추가는 DB설계 6.1에 있다 |
| 요구 분석 명세서 | SR-04, 3.2 | "즉시 계산"이 화면의 표시용 계산과 서버의 확정 계산으로 나뉨을 반영한다 |
| 요구 분석 명세서 | 3.1 통신 인터페이스 | 검증이 GET이라 내용 변경은 필요 없다. 필요하면 "재료 선택 검증(GET)"을 예로 추가한다 |
| DB설계.md | 6.3의 1, 4와 3.8 | 미결 1(직원 인증)과 4(`item_name` 규칙)가 이 문서에서 해결되었다. 상태를 "해결"로 바꾸고 3.8의 "(6.3의 4)" 문구를 고쳐야 한다. 승인 후 수정한다 |

### 7.3 가정

1. 서버는 세션을 두지 않고, 장바구니와 회원 정보는 화면 상태다.
2. 추천 조합 목록은 상위 6개로 고정하며 파라미터가 없다.
3. 모의 결제 호출은 DB 트랜잭션 밖에서 한다. (DB설계 5.4)
4. 같은 주문에 동시 결제 요청이 오면 두 번째는 `409`이고, 그 요청의 모의 결제 호출 결과는 기록하지 않는다.
5. 직원 목록의 `date` 필터는 승인일(`order_date`) 기준이고, 직원 화면은 오늘 날짜를 보낸다. 기본 조회 조건은 `status <> 'PENDING'`이다.
6. 직원 화면의 조회 간격은 5초다. 요구 문서에 근거가 없는 값이다.
7. 직원 키 환경변수 이름 `STAFF_API_KEY`는 예시다.
8. 응답의 `retryable`과 `data`는 이 문서가 정한 필드다.
9. `orderId`는 순차 정수라서 값을 추측해 다른 주문을 `GET /api/orders/{orderId}`로 조회할 수 있다. 테스트 데이터만 쓰는 시연 범위로 보고 보호하지 않는다.
10. 멤버십 번호가 URL에 들어가므로 접근 로그에 남을 수 있다. 테스트 데이터만 저장한다는 전제다. 로그 마스킹은 구현 시 정한다.
11. `GET /api/menu/custom/validate`에서 없는 재료 ID는 400이 아니라 `valid: false`와 `INGREDIENT_NOT_FOUND` 위반으로 응답한다.
12. 직원 목록 정렬은 `order_date`, `order_no` 내림차순이다.
13. 응답의 메뉴명, 가격, ID는 설계 예시이고 목록 API에는 페이지 처리가 없다.
14. 시연 중 가격은 바뀌지 않는다. 화면 총액과 서버 계산 총액이 다를 수 있으나 이번 범위에서는 처리하지 않는다.

### 7.4 미결 사항

| # | 항목 | 내용 | 처리 시점 |
|---|---|---|---|
| 1 | 모의 결제의 거절·결과 불명확 발생 규칙 | 모의 모듈이 언제 거절하고 언제 결과를 못 돌려주는지 정의가 없다. 제안: ① 총액 100,000원 이상이면 `DECLINED`(사유: 한도 초과(모의))로 응답한다. ② 결과 불명확(`UNKNOWN`)은 서버 설정값으로 강제로 발생시킬 수 있다. ③ 그 외에는 승인한다 | **팀 확정 대기** |
| 2 | 직원 키 입력의 화면 보관 방식 | 입력한 키를 어디에 얼마나 보관할지. 키 교체 절차 | 구현 시 |
| 3 | 직원 화면 조회 간격 | 5초는 가정 값 | 구현 시 확정 |
| 4 | 주문 조회 보호 | `orderId` 추측 조회 (7.3의 9) | 팀 판단 |
| 5 | 직원 키 무차별 대입 방어 | 요청 횟수 제한 등. 시연 범위 밖으로 보고 정의하지 않았다 | 팀 판단 |
| 6 | 실제 PG 도입 시 중복 결제 방지 | 결제 요청에 멱등 키가 필요하다. 모의 결제라 이번 범위 밖이다 | 범위 밖 |
| 7 | DB설계의 남은 미결 | 6.3의 3(밥·콩·살사·토핑 선택 수 시드), 10(DDL 실행 검증) | DB설계 참조 |

## 8. 변경 이력

| 날짜 | 내용 | 이유 |
|---|---|---|
| 2026-11-29 | 최초 작성 (엔드포인트 12개, 오류 응답 형식, 화면-API 매핑, 상태 전이, 문서 간 영향) | 요구 분석 명세서, 시스템 설계 문서, DB설계.md를 기준으로 REST API를 정의하기 위해 |
| 2026-11-29 | 1.2와 4.2의 null 처리를 통일: 값이 없는 필드는 생략하지 않고 `null`로 포함 | 응답 형식을 일관되게 하기 위해 |
| 2026-11-29 | 7.3에 가정 14 추가(시연 중 가격 불변, 화면 총액과 서버 총액 차이 미처리) | 이번 범위에서 처리하지 않는 부분을 명시하기 위해 |
| 2026-11-29 | 7.4의 1에 모의 결제 거절·결과 불명확 발생 규칙 제안을 기록하고 "팀 확정 대기"로 표시 | 모의 결제 동작 규칙의 팀 확정 전 제안을 남기기 위해 |
| 2026-11-29 | 3.5의 `violations` 예시에 `itemIndex`, `ingredientId`, `sideMenuId`를 `null`로 채움 | 1.2, 4.2의 null 규칙과 예시를 일치시키기 위해 |
