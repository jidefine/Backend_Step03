package com.ecommerce.order.infrastructure.stats;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserOrderStatsRepository extends JpaRepository<UserOrderStats, Long> {
}
