package org.example.touristrouteplanner.repositories;

import org.example.touristrouteplanner.models.PathType;
import org.example.touristrouteplanner.models.PathsSegment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PathsSegmentRepository extends JpaRepository<PathsSegment, Integer> {
    @EntityGraph(attributePaths = {"startLocation", "endLocation"})
    Optional<PathsSegment> findByStartLocationIdAndEndLocationIdAndTravelMode(
            Integer startLocationId,
            Integer endLocationId,
            PathType travelMode
    );

    @EntityGraph(attributePaths = {"startLocation", "endLocation"})
    @Query("select ps from PathsSegment ps where ps.id in :ids")
    List<PathsSegment> findAllWithLocationsByIdIn(@Param("ids") List<Integer> ids);
}
