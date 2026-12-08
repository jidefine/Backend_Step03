package com.sparta.msa.example_part_3.domain.task.entity;

import com.sparta.msa.example_part_3.global.entity.BaseEntity;
import com.sparta.msa.example_part_3.global.enums.TaskStatus;
import com.sparta.msa.example_part_3.global.enums.TaskType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
@Table(name = "task_queue")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TaskQueue extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  @Setter
  @Column
  Long eventId;

  @Column(nullable = false)
  @Enumerated(EnumType.STRING)
  TaskType taskType;

  @Setter
  @Column(nullable = false)
  @Enumerated(EnumType.STRING)
  TaskStatus status;

  @Builder
  public TaskQueue(
      TaskType taskType,
      TaskStatus status
  ) {
    this.taskType = taskType;
    this.status = status;
  }
}