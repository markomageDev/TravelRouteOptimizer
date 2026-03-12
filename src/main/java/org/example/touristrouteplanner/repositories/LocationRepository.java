package org.example.touristrouteplanner.repositories;

import org.example.touristrouteplanner.models.Location;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;

public interface LocationRepository extends JpaRepository<Location, Integer> {
    Location findByLatitudeAndLongitude(BigDecimal latitude, BigDecimal longitude);
}
