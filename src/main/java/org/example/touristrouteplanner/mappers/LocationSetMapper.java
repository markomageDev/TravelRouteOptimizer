package org.example.touristrouteplanner.mappers;

import org.example.touristrouteplanner.datastructures.response.ShowLocationSetDto;
import org.example.touristrouteplanner.models.LocationSet;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@SuppressWarnings("unused")
@Mapper(componentModel = "spring")
public interface LocationSetMapper {
    @Mapping(target = "locations", ignore = true)
    ShowLocationSetDto toShowLocationSetDto(LocationSet locationSet);
}
