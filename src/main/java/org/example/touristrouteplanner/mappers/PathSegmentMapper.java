package org.example.touristrouteplanner.mappers;

import org.example.touristrouteplanner.datastructures.response.PathSegmentVO;
import org.example.touristrouteplanner.models.PathsSegment;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", uses = {LocationMapper.class})
public interface PathSegmentMapper {
    PathSegmentVO toPathSegmentDto(PathsSegment pathsSegment);
}

