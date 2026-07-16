package org.example.touristrouteplanner.mappers;

import org.example.touristrouteplanner.datastructures.response.ShowLocationDto;
import org.example.touristrouteplanner.models.Location;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LocationMapper {
    @Mapping(target = "fullAddress", expression = "java(location.getFullAddress())")
    ShowLocationDto toShowLocationDto(Location location);
}

