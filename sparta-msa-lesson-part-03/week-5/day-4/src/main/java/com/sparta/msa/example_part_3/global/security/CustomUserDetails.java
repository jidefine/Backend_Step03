package com.sparta.msa.example_part_3.global.security;

import com.sparta.msa.example_part_3.domain.user.entity.User;
import com.sparta.msa.example_part_3.global.enums.Role;
import java.io.Serializable;
import java.util.Collection;
import java.util.Collections;
import lombok.Getter;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Getter
public class CustomUserDetails implements UserDetails, CredentialsContainer, Serializable {

  private static final long serialVersionUID = 1L;

  private final Long userId;
  private final String email;
  private final Role role;
  private String password;

  public CustomUserDetails(Long userId, String email, Role role, String password) {
    this.userId = userId;
    this.email = email;
    this.role = role;
    this.password = password;
  }

  public static CustomUserDetails from(User user) {
    return new CustomUserDetails(user.getId(), user.getEmail(), user.getRole(), user.getPassword());
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role.name()));
  }

  @Override
  public String getPassword() {
    return password;
  }

  @Override
  public String getUsername() {
    return email;
  }

  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  @Override
  public boolean isAccountNonLocked() {
    return true;
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }

  @Override
  public boolean isEnabled() {
    return true;
  }

  /**
   * 인증이 끝나면 ProviderManager가 호출합니다. 세션(Redis)에 비밀번호 해시가 저장되지 않도록 지웁니다.
   */
  @Override
  public void eraseCredentials() {
    this.password = null;
  }

}