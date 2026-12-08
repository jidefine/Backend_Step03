package com.sparta.bootcamp.msa_example.global.exception;

import com.sparta.bootcamp.msa_example.common.exception.ServiceException;
import com.sparta.bootcamp.msa_example.common.exception.ServiceExceptionCode;
import com.sparta.bootcamp.msa_example.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@Hidden
@RestControllerAdvice
public class GlobalExceptionHandler {

  private final String VALIDATE_ERROR = "VALIDATE_ERROR";
  private final String SERVER_ERROR = "SERVER_ERROR";
  private final String SERVER_ERROR_MESSAGE = "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해주세요.";

  @ExceptionHandler(ServiceException.class)
  public ResponseEntity<?> handleResponseException(ServiceException ex) {
    return ApiResponse.error(ex.getCode(), ex.getMessage());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<?> methodArgumentNotValidException(MethodArgumentNotValidException ex) {
    AtomicReference<String> errors = new AtomicReference<>("");
    ex.getBindingResult().getAllErrors().forEach(c -> errors.set(c.getDefaultMessage()));

    return ApiResponse.badRequest(VALIDATE_ERROR, String.valueOf(errors));
  }

  @ExceptionHandler(BindException.class)
  public ResponseEntity<?> bindException(BindException ex) {
    AtomicReference<String> errors = new AtomicReference<>("");
    ex.getBindingResult().getAllErrors().forEach(c -> errors.set(c.getDefaultMessage()));

    return ApiResponse.badRequest(VALIDATE_ERROR, String.valueOf(errors));
  }

  // 아이디가 없는지, 비밀번호가 틀렸는지 구분해서 알려주면 가입된 이메일을 알아낼 수 있으므로 같은 메시지로 응답한다
  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<?> authenticationException(AuthenticationException ex) {
    ServiceExceptionCode code = ServiceExceptionCode.LOGIN_FAILED;
    return ApiResponse.unauthorized(code.name(), code.getMessage());
  }

  // 예외 메시지에는 SQL, 테이블명, 내부 클래스 경로가 담길 수 있으므로 상세 내용은 서버 로그에만 남긴다
  @ExceptionHandler(Exception.class)
  public ResponseEntity<?> serverException(Exception ex) {
    log.error("Unhandled exception", ex);
    return ApiResponse.serverError(SERVER_ERROR, SERVER_ERROR_MESSAGE);
  }

}
