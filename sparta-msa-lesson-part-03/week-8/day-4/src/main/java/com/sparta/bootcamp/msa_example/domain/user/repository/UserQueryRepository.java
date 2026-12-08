package com.sparta.bootcamp.msa_example.domain.user.repository;

import static com.sparta.bootcamp.msa_example.domain.order.entity.QOrder.order;
import static com.sparta.bootcamp.msa_example.domain.user.entity.QUser.user;

import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.sparta.bootcamp.msa_example.domain.user.dto.QUserResponse;
import com.sparta.bootcamp.msa_example.domain.user.dto.UserResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
@RequiredArgsConstructor
public class UserQueryRepository {

  private final JPAQueryFactory queryFactory;

  public Page<UserResponse> findUserByUserId(Long userId, String email, Pageable pageable) {
    List<UserResponse> contents = queryFactory.select(new QUserResponse(
            user.id,
            user.name,
            user.email,
            order.createdAt
        ))
        .from(user)
        .join(order).on(order.user.eq(user))
        .where(
            user.id.eq(userId),
            emailContains(email)
        )
        .offset(pageable.getOffset())
        .limit(pageable.getPageSize())
        .fetch();

    Long totalCount = queryFactory.select(user.count())
        .from(user)
        .join(order).on(order.user.eq(user))
        .where(
            user.id.eq(userId),
            emailContains(email)
        )
        .fetchOne();

    return new PageImpl<>(contents, pageable, totalCount);
  }

  private BooleanExpression emailContains(String email) {
    return StringUtils.hasText(email) ? user.email.contains(email) : null;
  }
}
