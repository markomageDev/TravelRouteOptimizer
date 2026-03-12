package org.example.touristrouteplanner.repositories;

import org.example.touristrouteplanner.models.Path;
import org.example.touristrouteplanner.models.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PathsRepository extends JpaRepository<Path, Integer> {
    @EntityGraph(attributePaths = {"user"})
    List<Path> findAllByUserUsername(String username);

    void deleteAllByLocationSetId(Integer locationSetId);

    @EntityGraph(attributePaths = {"user"})
    Optional<Path> findByUserAndName(User user, String name);
}
