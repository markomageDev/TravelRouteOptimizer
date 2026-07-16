package org.example.touristrouteplanner.mappers;

import org.example.touristrouteplanner.datastructures.response.ShowPathDto;
import org.example.touristrouteplanner.models.Path;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {UserMapper.class})
public interface PathMapper {
    @Mapping(source = "user", target = "showUserDto")
    @Mapping(target = "segments", ignore = true)
    ShowPathDto toShowPathDto(Path path);
}
