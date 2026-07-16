package org.example.touristrouteplanner.mappers;

import org.example.touristrouteplanner.datastructures.response.UserVO;
import org.example.touristrouteplanner.models.User;
import org.mapstruct.Mapper;

@SuppressWarnings("unused")
@Mapper(componentModel = "spring")
public interface UserMapper {
    UserVO toShowUserDto(User user);
}