package org.example.touristrouteplanner.models;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "paths")
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Path {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "name")
    private String name;

    @Column(name = "location_set_id")
    private Integer locationSetId;

    @Enumerated(EnumType.STRING)
    @Column(name = "travel_mode")
    private PathType travelMode;

    @Column(name = "is_favorite")
    private Boolean isFavourite = false;

    @Column(name = "order_path_seg_ids", columnDefinition = "json")
    @JdbcTypeCode(SqlTypes.JSON)
    private List<Integer> orderPathSegIds;

    @Column(name = "total_distance_meters")
    private Integer totalDistanceMeters;

    @Column(name = "total_duration_seconds")
    private Integer totalDurationSeconds;

}