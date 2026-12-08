package com.sparta.example.java_02.global.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class MdcLoggingInterceptor implements HandlerInterceptor {

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
    String requestId = request.getHeader("X-Request-Id");      // 게이트웨이가 보낸 값이 있으면 사용
    if (requestId == null || requestId.isBlank()) {
      requestId = UUID.randomUUID().toString();
    }
    MDC.put("request_id", requestId);
    MDC.put("client_ip", request.getRemoteAddr());
    MDC.put("http_method", request.getMethod());
    MDC.put("request_uri", request.getRequestURI());
    response.setHeader("X-Request-Id", requestId);
    return true;
  }

  @Override
  public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
    MDC.clear();       // 스레드는 재사용되므로 반드시 비운다 (다음 요청의 로그에 섞이지 않도록)
  }
}
