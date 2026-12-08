package com.ecommerce.order.domain.model;

import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Transient;

import java.util.ArrayList;
import java.util.List;

/** 애그리거트가 발생시킨 도메인 이벤트를 모아 두었다가 응용 계층이 꺼내 발행한다. */
@MappedSuperclass
public abstract class AggregateRoot {

    @Transient
    private final List<Object> domainEvents = new ArrayList<>();

    protected void registerEvent(Object event) {
        domainEvents.add(event);
    }

    public List<Object> pullDomainEvents() {
        List<Object> events = List.copyOf(domainEvents);
        domainEvents.clear();
        return events;
    }
}
