-- 테스트 공통 픽스처: 매 테스트 전에 실행되어 기준 데이터를 초기 상태로 맞춘다.
-- 테스트 코드가 사용하는 상품 1번(재고 20)과 회원 1번을 준비한다.
-- 이미 있으면 값을 초기 상태로 되돌린다. (다른 테스트가 재고 · 가격을 바꿔도 영향 없음)

INSERT INTO category (id, name, parent_id, created_at, updated_at)
VALUES (1, '테스트 카테고리', NULL, NOW(), NOW())
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO product (id, category_id, name, description, price, stock, created_at, updated_at)
VALUES (1, 1, '테스트 상품', '테스트용 상품', 10000.00, 20, NOW(), NOW())
ON DUPLICATE KEY UPDATE price = VALUES(price), stock = VALUES(stock), updated_at = NOW();

INSERT INTO `user` (id, name, phone, email, password, gender, created_at, updated_at)
VALUES (1, '테스트 사용자', '010-0000-0000', 'test-user@example.com', 'password', 'MALE', NOW(), NOW())
ON DUPLICATE KEY UPDATE name = VALUES(name);
