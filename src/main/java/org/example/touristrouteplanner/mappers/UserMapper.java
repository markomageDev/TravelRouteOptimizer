package org.example.touristrouteplanner.mappers;

import org.example.touristrouteplanner.dtos.records.ShowUserDto;
import org.example.touristrouteplanner.models.User;
import org.mapstruct.Mapper;

@SuppressWarnings("unused")
@Mapper(componentModel = "spring")
public interface UserMapper {
    ShowUserDto toShowUserDto(User user);
}