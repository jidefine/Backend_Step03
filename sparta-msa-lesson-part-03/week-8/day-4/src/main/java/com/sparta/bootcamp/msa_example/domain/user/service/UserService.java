package com.sparta.bootcamp.msa_example.domain.user.service;

import com.sparta.bootcamp.msa_example.common.exception.ServiceException;
import com.sparta.bootcamp.msa_example.common.exception.ServiceExceptionCode;
import com.sparta.bootcamp.msa_example.domain.user.dto.UserCreateRequest;
import com.sparta.bootcamp.msa_example.domain.user.dto.UserResponse;
import com.sparta.bootcamp.msa_example.domain.user.dto.UserSearchResponse;
import com.sparta.bootcamp.msa_example.domain.user.dto.UserUpdateRequest;
import com.sparta.bootcamp.msa_example.domain.user.entity.User;
import com.sparta.bootcamp.msa_example.domain.user.mapper.UserMapper;
import com.sparta.bootcamp.msa_example.domain.user.repository.UserQueryRepository;
import com.sparta.bootcamp.msa_example.domain.user.repository.UserRepository;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

  private final UserMapper userMapper;

  private final UserRepository userRepository;
  private final UserQueryRepository userQueryRepository;

  private final PasswordEncoder passwordEncoder;

  @Transactional
  public Page<UserSearchResponse> searchUser() {
    return null;
  }

  @Transactional(readOnly = true)
  public UserResponse getUserById(Long userId) {
    userRepository.findById(userId)
        .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_USER));
    return null;
  }

  @Transactional
  public void create(UserCreateRequest request) {
    userRepository.save(User.builder()
        .name(request.getName())
        .email(request.getEmail())
        .passwordHash(passwordEncoder.encode(request.getPassword()))
        .build());
  }

  @Transactional
  public void update(Long loginUserId, Long userId, UserUpdateRequest request) {
    validateOwner(loginUserId, userId);
    User user = getUser(userId);

    user.setName(request.getName());
    user.setEmail(request.getEmail());

    userRepository.save(user);
  }

  @Transactional
  public void updateEmail(Long loginUserId, String email) {
    User user = getUser(loginUserId);
    user.setEmail(email);
  }

  @Transactional
  public void delete(Long loginUserId, Long userId) {
    validateOwner(loginUserId, userId);
    userRepository.delete(getUser(userId));
  }

  // 요청 경로의 userId만 믿으면 다른 회원의 정보를 수정·삭제할 수 있으므로(IDOR) 로그인한 본인인지 확인한다
  private void validateOwner(Long loginUserId, Long userId) {
    if (!Objects.equals(loginUserId, userId)) {
      throw new ServiceException(ServiceExceptionCode.FORBIDDEN);
    }
  }

  private User getUser(Long userId) {
    return userRepository.findById(userId)
        .orElseThrow(() -> new ServiceException(ServiceExceptionCode.NOT_FOUND_USER));
  }


}
