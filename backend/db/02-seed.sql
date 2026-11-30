-- 치폴레 주문 키오스크 시드 데이터
-- ID는 docs/API명세.md 3장의 예시 재료 표와 맞춘다. 가격은 가정 값이다 (DB설계 6.2의 10).

SET NAMES utf8mb4;

-- 재료그룹
-- 밥·콩·살사·토핑의 min/max는 제안 값이다. 팀 확정 필요 (DB설계 6.3의 3)
INSERT INTO ingredient_group (group_id, name, step_order, min_select, max_select) VALUES
(1, '형태',   1, 1, 1),
(2, '밥',     2, 0, 1),
(3, '콩',     3, 0, 1),
(4, '프로틴', 4, 1, 1),
(5, '살사',   5, 0, 2),
(6, '토핑',   6, 0, 3);

-- 재료 (프로틴은 기본 가격, 그 외는 추가 요금)
INSERT INTO ingredient (ingredient_id, group_id, name, extra_price, available) VALUES
(1,  1, '볼',               0,     TRUE),
(2,  1, '부리또',           0,     TRUE),
(3,  1, '타코',             0,     TRUE),
(4,  1, '샐러드',           0,     TRUE),
(5,  2, '백미',             0,     TRUE),
(6,  2, '현미',             0,     TRUE),
(7,  3, '블랙빈',           0,     TRUE),
(8,  3, '핀토빈',           0,     TRUE),
(9,  4, '치킨',             12800, TRUE),
(10, 4, '스테이크',         14800, TRUE),
(11, 4, '바바코아',         14800, FALSE),
(12, 4, '카르니타스',       13800, TRUE),
(13, 4, '소프리타스(비건)', 12800, TRUE),
(14, 5, '살사 로하',        0,     TRUE),
(15, 5, '살사 베르데',      0,     TRUE),
(16, 6, '치즈',             0,     TRUE),
(17, 6, '화이타 야채',      0,     TRUE),
(18, 6, '과카몰리',         2000,  TRUE);

-- 추천 조합 (상위 6개. 3번은 바바코아 품절이라 품절 조합 예시)
INSERT INTO recommended_combo (combo_id, name, description, display_rank, image_url) VALUES
(1, '치킨 부리또 볼',       '현미와 블랙빈을 올린 치킨 볼',          1, 'https://example.com/images/combo-1.jpg'),
(2, '스테이크 부리또',      '핀토빈과 살사 로하를 넣은 스테이크 부리또', 2, 'https://example.com/images/combo-2.jpg'),
(3, '바바코아 샐러드',      NULL,                                   3, 'https://example.com/images/combo-3.jpg'),
(4, '카르니타스 타코',      '살사 베르데를 곁들인 카르니타스 타코',   4, 'https://example.com/images/combo-4.jpg'),
(5, '소프리타스 비건 볼',   '화이타 야채를 올린 비건 볼',             5, 'https://example.com/images/combo-5.jpg'),
(6, '치킨 과카몰리 부리또', '과카몰리를 추가한 치킨 부리또',          6, 'https://example.com/images/combo-6.jpg');

INSERT INTO recommended_combo_ingredient (combo_id, ingredient_id) VALUES
-- 1 치킨 부리또 볼: 볼, 현미, 블랙빈, 치킨, 살사 로하, 치즈 = 12800
(1, 1), (1, 6), (1, 7), (1, 9),  (1, 14), (1, 16),
-- 2 스테이크 부리또: 부리또, 백미, 핀토빈, 스테이크, 살사 로하, 치즈 = 14800
(2, 2), (2, 5), (2, 8), (2, 10), (2, 14), (2, 16),
-- 3 바바코아 샐러드: 샐러드, 백미, 블랙빈, 바바코아(품절), 살사 베르데, 화이타 야채 = 14800
(3, 4), (3, 5), (3, 7), (3, 11), (3, 15), (3, 17),
-- 4 카르니타스 타코: 타코, 백미, 핀토빈, 카르니타스, 살사 베르데, 치즈 = 13800
(4, 3), (4, 5), (4, 8), (4, 12), (4, 15), (4, 16),
-- 5 소프리타스 비건 볼: 볼, 현미, 블랙빈, 소프리타스, 살사 로하, 화이타 야채 = 12800
(5, 1), (5, 6), (5, 7), (5, 13), (5, 14), (5, 17),
-- 6 치킨 과카몰리 부리또: 부리또, 현미, 블랙빈, 치킨, 살사 로하, 과카몰리 = 14800
(6, 2), (6, 6), (6, 7), (6, 9),  (6, 14), (6, 18);

-- 사이드·음료 (3 콜라는 API명세 예시와 같음)
INSERT INTO side_menu (side_menu_id, category, name, description, price, image_url, available) VALUES
(1, 'SIDE',  '칩',             '바삭한 토르티야 칩',     2000, 'https://example.com/images/side-1.jpg', TRUE),
(2, 'SIDE',  '칩 & 과카몰리',  '칩과 과카몰리 세트',     4500, 'https://example.com/images/side-2.jpg', TRUE),
(3, 'DRINK', '콜라',           NULL,                    2500, 'https://example.com/images/side-3.jpg', TRUE),
(4, 'DRINK', '사이다',         NULL,                    2500, 'https://example.com/images/side-4.jpg', TRUE),
(5, 'DRINK', '레모네이드',     NULL,                    3000, 'https://example.com/images/side-5.jpg', FALSE);

-- 테스트 회원 (실제 개인정보 아님)
INSERT INTO member (member_id, member_no, nickname, points) VALUES
(1, '12345678', '치폴레팬',   1250),
(2, '00001234', '테스트회원', 0);

-- 점검: 프로틴이 정확히 1개가 아닌 추천 조합 (결과가 0행이어야 정상)
-- SELECT c.combo_id, COUNT(p.ingredient_id) AS protein_cnt
-- FROM recommended_combo c
-- LEFT JOIN (
--     SELECT ci.combo_id, ci.ingredient_id
--     FROM recommended_combo_ingredient ci
--     JOIN ingredient i       ON i.ingredient_id = ci.ingredient_id
--     JOIN ingredient_group g ON g.group_id = i.group_id AND g.step_order = 4
-- ) p ON p.combo_id = c.combo_id
-- GROUP BY c.combo_id
-- HAVING COUNT(p.ingredient_id) <> 1;
