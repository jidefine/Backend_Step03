package com.sparta.msa.example_part_3.global.security;

import lombok.RequiredArgsConstructor;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Component;

/**
 * 사용자 단위로 Redis 세션을 찾아 삭제합니다. 세션 키가 사라지면 어느 서버로 요청이 가든 다음 요청부터 인증되지 않습니다.
 */
@Component
@RequiredArgsConstructor
public class UserSessionManager {

  private final FindByIndexNameSessionRepository<? extends Session> sessionRepository;

  public void logoutAll(String email) {
    sessionRepository.findByPrincipalName(email).keySet()
        .forEach(sessionRepository::deleteById);
  }

}
