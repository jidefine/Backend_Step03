package com.sparta.msa.example_part_3.domain.task.repository;

import com.sparta.msa.example_part_3.domain.task.entity.TaskQueue;
import com.sparta.msa.example_part_3.global.enums.TaskStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface TaskQueueRepository extends JpaRepository<TaskQueue, Long> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT tq FROM TaskQueue tq WHERE tq.id = :id")
  Optional<TaskQueue> findByIdForUpdate(Long id);

  List<TaskQueue> findAllByStatus(TaskStatus taskStatus);
}
