-- 치폴레 주문 키오스크 스키마 (docs/DB설계.md 기준)
-- MySQL 8.0.16 이상. 컨테이너 첫 실행 시 MYSQL_DATABASE(kiosk)에 적용된다.

SET NAMES utf8mb4;

-- 3.1 재료그룹
CREATE TABLE ingredient_group (
    group_id    BIGINT      NOT NULL AUTO_INCREMENT,
    name        VARCHAR(30) NOT NULL,
    step_order  TINYINT     NOT NULL,
    min_select  TINYINT     NOT NULL,
    max_select  TINYINT     NOT NULL,
    PRIMARY KEY (group_id),
    UNIQUE KEY uk_ig_name (name),
    UNIQUE KEY uk_ig_step_order (step_order),
    CONSTRAINT ck_ig_step_order    CHECK (step_order BETWEEN 1 AND 6),
    CONSTRAINT ck_ig_min_select    CHECK (min_select >= 0),
    CONSTRAINT ck_ig_max_select    CHECK (max_select >= 1),
    CONSTRAINT ck_ig_min_le_max    CHECK (min_select <= max_select),
    CONSTRAINT ck_ig_form_required CHECK (step_order <> 1 OR min_select >= 1),
    CONSTRAINT ck_ig_protein_1_1   CHECK (step_order <> 4 OR (min_select = 1 AND max_select = 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3.2 재료
CREATE TABLE ingredient (
    ingredient_id BIGINT      NOT NULL AUTO_INCREMENT,
    group_id      BIGINT      NOT NULL,
    name          VARCHAR(50) NOT NULL,
    extra_price   INT         NOT NULL DEFAULT 0,
    available     BOOLEAN     NOT NULL DEFAULT TRUE,
    PRIMARY KEY (ingredient_id),
    UNIQUE KEY uk_ingredient_group_name (group_id, name),
    KEY idx_ingredient_group (group_id),
    CONSTRAINT ck_ingredient_price CHECK (extra_price >= 0),
    CONSTRAINT fk_ingredient_group FOREIGN KEY (group_id) REFERENCES ingredient_group (group_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3.3 추천 조합 (가격 컬럼 없음. 구성 재료 합계로 계산)
CREATE TABLE recommended_combo (
    combo_id     BIGINT       NOT NULL AUTO_INCREMENT,
    name         VARCHAR(50)  NOT NULL,
    description  VARCHAR(200) NULL,
    display_rank INT          NOT NULL,
    image_url    VARCHAR(500) NULL,
    PRIMARY KEY (combo_id),
    UNIQUE KEY uk_combo_name (name),
    KEY idx_combo_rank (display_rank),
    CONSTRAINT ck_combo_rank CHECK (display_rank >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3.4 추천 조합 구성 재료
CREATE TABLE recommended_combo_ingredient (
    combo_ingredient_id BIGINT NOT NULL AUTO_INCREMENT,
    combo_id            BIGINT NOT NULL,
    ingredient_id       BIGINT NOT NULL,
    PRIMARY KEY (combo_ingredient_id),
    UNIQUE KEY uk_combo_ingredient (combo_id, ingredient_id),
    KEY idx_combo_ingredient_ingredient (ingredient_id),
    CONSTRAINT fk_ci_combo FOREIGN KEY (combo_id) REFERENCES recommended_combo (combo_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_ci_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredient (ingredient_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3.5 사이드·음료
CREATE TABLE side_menu (
    side_menu_id BIGINT       NOT NULL AUTO_INCREMENT,
    category     VARCHAR(10)  NOT NULL,
    name         VARCHAR(50)  NOT NULL,
    description  VARCHAR(200) NULL,
    price        INT          NOT NULL,
    image_url    VARCHAR(500) NULL,
    available    BOOLEAN      NOT NULL DEFAULT TRUE,
    PRIMARY KEY (side_menu_id),
    UNIQUE KEY uk_side_menu_name (name),
    KEY idx_side_menu_category (category),
    CONSTRAINT ck_side_menu_category CHECK (category IN ('SIDE','DRINK')),
    CONSTRAINT ck_side_menu_price    CHECK (price >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3.6 회원 (테스트 데이터만)
CREATE TABLE member (
    member_id BIGINT      NOT NULL AUTO_INCREMENT,
    member_no VARCHAR(8)  NOT NULL,
    nickname  VARCHAR(20) NOT NULL,
    points    INT         NOT NULL DEFAULT 0,
    PRIMARY KEY (member_id),
    UNIQUE KEY uk_member_no (member_no),
    CONSTRAINT ck_member_no     CHECK (member_no REGEXP '^[0-9]{8}$'),
    CONSTRAINT ck_member_points CHECK (points >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3.7 주문 (order는 예약어라 orders)
CREATE TABLE orders (
    order_id     BIGINT      NOT NULL AUTO_INCREMENT,
    order_date   DATE        NOT NULL,
    order_no     VARCHAR(4)  NULL,
    order_type   VARCHAR(10) NOT NULL,
    status       VARCHAR(15) NOT NULL DEFAULT 'PENDING',
    total_amount INT         NOT NULL,
    member_id    BIGINT      NULL,
    created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (order_id),
    UNIQUE KEY uk_orders_date_no (order_date, order_no),
    KEY idx_orders_status_created (status, created_at),
    KEY idx_orders_member (member_id),
    CONSTRAINT ck_orders_order_no     CHECK (order_no REGEXP '^A[0-9]{3}$'),
    CONSTRAINT ck_orders_type         CHECK (order_type IN ('DINE_IN','TAKEOUT')),
    CONSTRAINT ck_orders_status       CHECK (status IN ('PENDING','PAID','COOKING','READY','PICKED_UP')),
    CONSTRAINT ck_orders_no_by_status CHECK ((status = 'PENDING' AND order_no IS NULL)
                                          OR (status <> 'PENDING' AND order_no IS NOT NULL)),
    CONSTRAINT ck_orders_total        CHECK (total_amount >= 0),
    CONSTRAINT fk_orders_member FOREIGN KEY (member_id) REFERENCES member (member_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3.8 주문 항목
-- side_menu_id는 CHECK와 FK에 함께 쓰이므로 FK에 참조 동작(CASCADE 등)을 두지 않는다 (DB설계 6.2의 14)
CREATE TABLE order_item (
    order_item_id BIGINT       NOT NULL AUTO_INCREMENT,
    order_id      BIGINT       NOT NULL,
    item_type     VARCHAR(10)  NOT NULL,
    side_menu_id  BIGINT       NULL,
    item_name     VARCHAR(100) NOT NULL,
    quantity      TINYINT      NOT NULL,
    unit_price    INT          NOT NULL,
    subtotal      INT          NOT NULL,
    PRIMARY KEY (order_item_id),
    KEY idx_order_item_order (order_id),
    KEY idx_order_item_side (side_menu_id),
    CONSTRAINT ck_oi_type       CHECK (item_type IN ('CUSTOM','SIDE')),
    CONSTRAINT ck_oi_type_side  CHECK ((item_type = 'CUSTOM' AND side_menu_id IS NULL)
                                    OR (item_type = 'SIDE' AND side_menu_id IS NOT NULL)),
    CONSTRAINT ck_oi_quantity   CHECK (quantity BETWEEN 1 AND 10),
    CONSTRAINT ck_oi_unit_price CHECK (unit_price >= 0),
    CONSTRAINT ck_oi_subtotal   CHECK (subtotal >= 0),
    CONSTRAINT fk_oi_order FOREIGN KEY (order_id) REFERENCES orders (order_id),
    CONSTRAINT fk_oi_side_menu FOREIGN KEY (side_menu_id) REFERENCES side_menu (side_menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3.9 주문 항목 선택 재료 (스냅샷)
CREATE TABLE order_item_ingredient (
    order_item_ingredient_id BIGINT      NOT NULL AUTO_INCREMENT,
    order_item_id            BIGINT      NOT NULL,
    ingredient_id            BIGINT      NOT NULL,
    ingredient_name          VARCHAR(50) NOT NULL,
    step_order               TINYINT     NOT NULL,
    price                    INT         NOT NULL,
    PRIMARY KEY (order_item_ingredient_id),
    UNIQUE KEY uk_oii_item_ingredient (order_item_id, ingredient_id),
    KEY idx_oii_ingredient (ingredient_id),
    CONSTRAINT ck_oii_step_order CHECK (step_order BETWEEN 1 AND 6),
    CONSTRAINT ck_oii_price      CHECK (price >= 0),
    CONSTRAINT fk_oii_order_item FOREIGN KEY (order_item_id) REFERENCES order_item (order_item_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_oii_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredient (ingredient_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3.10 결제 이력 (주문 : 결제 = 1 : N)
-- approved_order_id: 한 주문에 승인 결제가 두 건 생기는 것을 막는다.
-- 기반 컬럼 order_id의 FK는 RESTRICT만 쓴다 (CASCADE, SET NULL, SET DEFAULT 금지. DB설계 6.2의 6)
CREATE TABLE payment (
    payment_id        BIGINT       NOT NULL AUTO_INCREMENT,
    order_id          BIGINT       NOT NULL,
    method            VARCHAR(20)  NOT NULL,
    amount            INT          NOT NULL,
    result            VARCHAR(10)  NOT NULL,
    decline_reason    VARCHAR(100) NULL,
    attempted_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    approved_order_id BIGINT GENERATED ALWAYS AS (IF(result = 'APPROVED', order_id, NULL)) STORED,
    PRIMARY KEY (payment_id),
    UNIQUE KEY uk_payment_approved_order (approved_order_id),
    KEY idx_payment_order_attempted (order_id, attempted_at),
    CONSTRAINT ck_payment_method CHECK (method IN ('CARD','EASY_PAY')),
    CONSTRAINT ck_payment_amount CHECK (amount >= 0),
    CONSTRAINT ck_payment_result CHECK (result IN ('APPROVED','DECLINED','UNKNOWN')),
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES orders (order_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
