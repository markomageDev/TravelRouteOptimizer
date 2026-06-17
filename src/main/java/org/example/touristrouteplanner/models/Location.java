package org.example.touristrouteplanner.models;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "locations")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Location {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "address", nullable = false)
    private String address;

    @Column(name = "locality", nullable = false)
    private String locality;

    @Column(name = "country", nullable = false)
    private String country;

    @Column(name = "latitude", precision = 9, scale = 6, nullable = false)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6, nullable = false)
    private BigDecimal longitude;

    @Column(name = "favourite", nullable = false)
    private Boolean favourite = false;

    @Column(name = "search_hotels", nullable = false)
    private Boolean searchHotels = false;

    @OneToMany(mappedBy = "startLocation")
    private Set<PathsSegment> outgoingSegments = new LinkedHashSet<>();

    @OneToMany(mappedBy = "endLocation")
    private Set<PathsSegment> incomingSegments = new LinkedHashSet<>();

    // Helper method to get full address
    public String getFullAddress() {
        return String.format("%s, %s, %s", address, locality, country);
    }
}