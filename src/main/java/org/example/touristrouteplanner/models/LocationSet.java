package org.example.touristrouteplanner.models;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "location_sets")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocationSet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "name")
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "travel_mode")
    private PathType travelMode;

    @Builder.Default
    @Column(name = "location_ids")
    @JdbcTypeCode(SqlTypes.JSON)
    private List<Integer> locationIds = new ArrayList<>();
}