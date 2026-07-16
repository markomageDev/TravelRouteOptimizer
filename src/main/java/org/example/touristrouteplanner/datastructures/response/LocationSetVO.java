package org.example.touristrouteplanner.datastructures.response;

import java.util.List;

public record LocationSetVO(
        Integer id,
        String name,
        List<LocationVO> locations
) {}

