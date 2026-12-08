package com.sparta.bootcamp.msa_example.domain.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserCreateRequest {

  @NotNull
  String name;

  @NotBlank
  @Email
  String email;

  @Pattern(regexp = "^\\d{10}$", message = "Phone number must be 10 digits")
  String password;

}
