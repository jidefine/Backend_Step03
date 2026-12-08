package com.ecommerce.order.infrastructure.messaging;

public final class KafkaTopics {

    public static final String ORDER_EVENT = "order-event";
    /** 처리에 끝내 실패한 메시지를 격리하는 Dead Letter Topic (KafkaConfig 에서 목적지를 명시) */
    public static final String ORDER_EVENT_DLT = ORDER_EVENT + ".DLT";

    private KafkaTopics() {
    }
}
