package com.sparta.msa.example_part_3.domain.outbox.entity;

import com.sparta.msa.example_part_3.global.entity.BaseEntity;
import com.sparta.msa.example_part_3.global.enums.OutboxStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Getter
@DynamicInsert
@DynamicUpdate
@NoArgsConstructor
@Table(name = "outbox_event")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OutboxEvent extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  @Column(nullable = false, unique = true)
  String idempotencyKey;

  @Column(nullable = false)
  String eventType;

  @Lob
  @Column(nullable = false)
  String payload;

  @Setter
  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  OutboxStatus status;

  @Setter
  int retryCount;

  @Builder
  public OutboxEvent(
      String idempotencyKey,
      String eventType,
      String payload
  ) {
    this.idempotencyKey = idempotencyKey;
    this.eventType = eventType;
    this.payload = payload;
    this.status = OutboxStatus.READY;
    this.retryCount = 0;
  }

  public void markSent() {
    this.status = OutboxStatus.SENT;
  }

  public void markFailed() {
    this.status = OutboxStatus.FAILED;
    this.retryCount++;
  }
}
