package com.sparta.bootcamp.msa_example.domain.user.mapper;

import com.sparta.bootcamp.msa_example.domain.user.dto.UserSearchResponse;
import com.sparta.bootcamp.msa_example.domain.user.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

  //UserResponse toResponse(User user);

  UserSearchResponse toSearch(User user);

  //User toEntity(UserCreateRequest request);

}
