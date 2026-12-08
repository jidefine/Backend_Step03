package com.sparta.msa.example_part_3.domain.outbox.repository;

import com.sparta.msa.example_part_3.domain.outbox.entity.OutboxEvent;
import com.sparta.msa.example_part_3.global.enums.OutboxStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

  List<OutboxEvent> findAllByStatus(OutboxStatus status);
}
