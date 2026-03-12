package org.example.touristrouteplanner.repositories;

import org.example.touristrouteplanner.models.LocationSet;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LocationSetRepository extends JpaRepository<LocationSet, Integer> {
    boolean existsByNameAndUserUsername(String name, String username);

    @EntityGraph(attributePaths = {"user"})
    List<LocationSet> findAllByUserUsername(String username);

    boolean existsByIdAndUserUsername(Integer id, String username);
}
