package org.example.touristrouteplanner.mappers;

import org.example.touristrouteplanner.dtos.records.PathSegmentDto;
import org.example.touristrouteplanner.models.PathsSegment;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", uses = {LocationMapper.class})
public interface PathSegmentMapper {
    PathSegmentDto toPathSegmentDto(PathsSegment pathsSegment);
}

