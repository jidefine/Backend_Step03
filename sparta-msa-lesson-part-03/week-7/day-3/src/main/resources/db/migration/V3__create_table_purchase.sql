CREATE TABLE orders
(
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT         NOT NULL,
    total_price DECIMAL(10, 2) NOT NULL,
    status      VARCHAR(20)    NOT NULL,
    created_at  DATETIME       NOT NULL COMMENT '생성 일시',
    updated_at  DATETIME       NOT NULL COMMENT '수정 일시'
);

CREATE TABLE order_product
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id   BIGINT         NOT NULL COMMENT '어떤 주문에 속하는지',
    product_id BIGINT         NOT NULL COMMENT '어떤 상품인지',
    quantity   INT            NOT NULL,
    price      DECIMAL(10, 2) NOT NULL COMMENT '주문 시점의 상품 가격',
    created_at DATETIME       NOT NULL COMMENT '생성 일시',
    updated_at DATETIME       NOT NULL COMMENT '수정 일시'
);


CREATE TABLE task_queue
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id   BIGINT,
    task_type  VARCHAR(255) NOT NULL,
    status     VARCHAR(255) NOT NULL,
    created_at DATETIME     NOT NULL COMMENT '생성 일시',
    updated_at DATETIME     NOT NULL COMMENT '수정 일시'
);