package org.example.touristrouteplanner.services;

import org.example.touristrouteplanner.client.OpenRouteServiceClient;
import org.example.touristrouteplanner.datastructures.*;
import org.example.touristrouteplanner.datastructures.register.*;
import org.example.touristrouteplanner.datastructures.response.ShowLocationDto;
import org.example.touristrouteplanner.datastructures.response.ShowLocationSetDto;
import org.example.touristrouteplanner.datastructures.response.ShowPathDto;
import org.example.touristrouteplanner.exceptions.*;
import org.example.touristrouteplanner.mappers.*;
import org.example.touristrouteplanner.models.*;
import org.example.touristrouteplanner.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Комплексні тести для PathsService
 * Покривають:
 * - C0: Покриття операторів
 * - C1: Покриття рішень (гілки if/else)
 * - Data Flow Testing
 * - Цикли обробки даних
 */
@ExtendWith(MockitoExtension.class)
class PathsServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private LocationSetRepository locationSetRepository;

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private PathsRepository pathsRepository;

    @Mock
    private PathsSegmentRepository pathsSegmentRepository;

    @Mock
    private RouteOptimizationService routeOptimizationService;

    @Mock
    private OpenRouteServiceClient orsClient;

    @Mock
    private HotelService hotelService;

    @Mock
    private LocationSetMapper locationSetMapper;

    @Mock
    private LocationMapper locationMapper;

    @Mock
    private PathMapper pathMapper;

    @Mock
    private PathSegmentMapper pathSegmentMapper;

    @InjectMocks
    private PathsService pathsService;

    private User testUser;
    private CreatePathDto createPathDto;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1)
                .username("testuser")
                .email("test@example.com")
                .password("encodedPassword")
                .build();

        createPathDto = new CreatePathDto("Paris Trip", "DRIVING");
    }

    @Test
    void testCreatePathWithDuplicateName() {
        // Arrange
        when(locationSetRepository.existsByNameAndUserUsername("Paris Trip", "testuser"))
                .thenReturn(true);

        // Act & Assert
        assertThrows(DuplicatePathNameException.class,
            () -> pathsService.createPath(createPathDto, "testuser"));
        verify(locationSetRepository, never()).save(any(LocationSet.class));
    }

    @Test
    void testCreatePathWithUserNotFound() {
        // Arrange
        when(locationSetRepository.existsByNameAndUserUsername("Paris Trip", "nonexistent"))
                .thenReturn(false);
        when(userRepository.findByUsername("nonexistent")).thenReturn(null);

        // Act & Assert
        assertThrows(UserNotFoundException.class,
            () -> pathsService.createPath(createPathDto, "nonexistent"));
        verify(locationSetRepository, never()).save(any(LocationSet.class));
    }

    @Test
    void testDeletePathSuccessfully() {
        // Arrange
        when(locationSetRepository.existsByIdAndUserUsername(1, "testuser"))
                .thenReturn(true);

        // Act
        pathsService.deletePath(1, "testuser");

        // Assert
        verify(locationSetRepository, times(1)).deleteById(1);
    }

    @Test
    void testDeletePathNotFound() {
        // Arrange
        when(locationSetRepository.existsByIdAndUserUsername(999, "testuser"))
                .thenReturn(false);

        // Act & Assert
        assertThrows(PathNotFoundException.class,
            () -> pathsService.deletePath(999, "testuser"));
        verify(locationSetRepository, never()).deleteById(any());
    }

    @Test
    void testOptimizePathWithInsufficientLocations() {
        // Arrange
        LocationSet locationSetWithOneLocation = LocationSet.builder()
                .id(1)
                .user(testUser)
                .name("Paris Trip")
                .travelMode(PathType.DRIVING)
                .locationIds(new ArrayList<>(List.of(1)))  // Only 1 location
                .build();

        when(locationSetRepository.findById(1)).thenReturn(Optional.of(locationSetWithOneLocation));

        // Act & Assert
        assertThrows(InsufficientLocationsException.class,
            () -> pathsService.optimizePath(1, "testuser"));
    }

    @Test
    void testOptimizePathWithNoLocations() {
        // Arrange
        LocationSet emptyLocationSet = LocationSet.builder()
                .id(1)
                .user(testUser)
                .name("Empty Trip")
                .travelMode(PathType.DRIVING)
                .locationIds(new ArrayList<>())  // No locations
                .build();

        when(locationSetRepository.findById(1)).thenReturn(Optional.of(emptyLocationSet));

        // Act & Assert
        assertThrows(InsufficientLocationsException.class,
            () -> pathsService.optimizePath(1, "testuser"));
    }

    @Test
    void testOptimizePathNotFound() {
        // Arrange
        when(locationSetRepository.findById(999)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(PathNotFoundException.class,
                () -> pathsService.optimizePath(999, "testuser"));
    }

    // ============================================
    // НОВІ ТЕСТИ: Control Flow + Data Flow
    // ============================================

    /**
     * C0 + C1: Успішний сценарій створення шляху
     */
    @Test
    void testCreatePathSuccessfully() {
        // Arrange
        CreatePathDto createPathDto = new CreatePathDto("New Trip", "WALKING");

        when(locationSetRepository.existsByNameAndUserUsername("New Trip", "testuser"))
                .thenReturn(false);
        when(userRepository.findByUsername("testuser")).thenReturn(testUser);
        when(locationSetRepository.save(any(LocationSet.class))).thenAnswer(inv -> {
            LocationSet set = inv.getArgument(0);
            set.setId(1);
            return set;
        });
        when(locationSetMapper.toShowLocationSetDto(any())).thenReturn(
                new ShowLocationSetDto(1, "New Trip", List.of())
        );

        // Act
        ShowLocationSetDto result = pathsService.createPath(createPathDto, "testuser");

        // Assert
        assertNotNull(result);
        assertEquals("New Trip", result.name());
        verify(locationSetRepository, times(1)).save(any(LocationSet.class));
    }

    /**
     * C0 + C1: Видалення шляху по ID та користувачу
     */
    @Test
    void testDeletePathSuccessfully_Verified() {
        // Arrange
        when(locationSetRepository.existsByIdAndUserUsername(1, "testuser"))
                .thenReturn(true);

        // Act
        pathsService.deletePath(1, "testuser");

        // Assert
        verify(locationSetRepository, times(1)).deleteById(1);
    }

    /**
     * C0 + C1: Альтернатива - відхилення доступу (шлях не належить користувачу)
     */
    @Test
    void testAddLocationToPathUnauthorizedAccess() {
        // Arrange
        LocationSet locationSet = LocationSet.builder()
                .id(1)
                .user(User.builder().id(2).username("otheruser").build())
                .name("Other Trip")
                .build();

        CreateLocationDto locationDto = new CreateLocationDto(
                "Paris", "France", "75001"
        );

        when(locationSetRepository.findById(1)).thenReturn(Optional.of(locationSet));

        // Act & Assert
        assertThrows(UnauthorizedAccessException.class,
                () -> pathsService.addLocationToPath(1, locationDto, "testuser"));
    }

    /**
     * Data Flow: All-uses для кожної змінної
     */
    @Test
    void testGetLocationSetWithLocations() {
        // Arrange
        Location loc1 = Location.builder().id(1).address("Loc 1").build();
        Location loc2 = Location.builder().id(2).address("Loc 2").build();

        LocationSet locationSet = LocationSet.builder()
                .id(1)
                .user(testUser)
                .name("Trip")
                .locationIds(Arrays.asList(1, 2))
                .build();

        when(locationSetRepository.findById(1)).thenReturn(Optional.of(locationSet));
        when(locationRepository.findById(1)).thenReturn(Optional.of(loc1));
        when(locationRepository.findById(2)).thenReturn(Optional.of(loc2));
        when(locationSetMapper.toShowLocationSetDto(any())).thenReturn(
                new ShowLocationSetDto(1, "Trip", List.of())
        );
        when(locationMapper.toShowLocationDto(loc1)).thenReturn(
                new ShowLocationDto(1, "Loc 1", "City", "Country", null, false, false)
        );
        when(locationMapper.toShowLocationDto(loc2)).thenReturn(
                new ShowLocationDto(2, "Loc 2", "City", "Country", null, false, false)
        );

        // Act
        ShowLocationSetDto result = pathsService.getLocationSet(1, "testuser");

        // Assert - цикл обробки локацій (ЦИКЛ 1)
        assertNotNull(result);
        verify(locationRepository, times(2)).findById(anyInt());
    }

    /**
     * ЦИКЛ 2: Без оптимізованого шляху (альтернатива)
     */
    @Test
    void testGetAllPathsWithoutOptimizedPath() {
        // Arrange
        LocationSet locationSet = LocationSet.builder()
                .id(1)
                .user(testUser)
                .name("Non-optimized Trip")
                .locationIds(Arrays.asList(1, 2))
                .build();

        when(pathsRepository.findAllByUserUsername("testuser")).thenReturn(List.of());
        when(locationSetRepository.findAllByUserUsername("testuser")).thenReturn(List.of(locationSet));
        when(locationSetMapper.toShowLocationSetDto(locationSet)).thenReturn(
                new ShowLocationSetDto(1, "Non-optimized Trip", List.of())
        );

        // Act
        List<PathResponseDto> results = pathsService.getAllPaths("testuser");

        // Assert
        assertNotNull(results);
        assertTrue(results.size() > 0);
    }

    /**
     * ЦИКЛ 2: Граничне покриття - порожній список шляхів
     */
    @Test
    void testGetAllPathsWithEmptyPaths() {
        // Arrange
        when(pathsRepository.findAllByUserUsername("testuser")).thenReturn(List.of());
        when(locationSetRepository.findAllByUserUsername("testuser")).thenReturn(List.of());

        // Act
        List<PathResponseDto> results = pathsService.getAllPaths("testuser");

        // Assert
        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    /**
     * Залишена одна локація при видаленні - перевірка цикла
     */
    @Test
    void testDeleteLocationFromPath() {
        // Arrange
        LocationSet locationSet = LocationSet.builder()
                .id(1)
                .user(testUser)
                .name("Trip")
                .locationIds(new ArrayList<>(Arrays.asList(1, 2)))
                .build();

        when(locationSetRepository.findById(1)).thenReturn(Optional.of(locationSet));
        when(locationSetRepository.save(any(LocationSet.class))).thenReturn(locationSet);
        doNothing().when(pathsRepository).deleteAllByLocationSetId(1);
        when(locationSetMapper.toShowLocationSetDto(any())).thenReturn(
                new ShowLocationSetDto(1, "Trip", List.of())
        );

        // Act
        ShowLocationSetDto result = pathsService.deleteLocationFromPath(1, 1, "testuser");

        // Assert
        assertNotNull(result);
        verify(locationSetRepository, times(1)).save(any(LocationSet.class));
    }

    /**
     * Неправильний користувач намагається отримати доступ до шляху
     */
    @Test
    void testGetLocationSetUnauthorizedUser() {
        // Arrange
        LocationSet locationSet = LocationSet.builder()
                .id(1)
                .user(User.builder().id(999).username("otheruser").build())
                .name("Trip")
                .build();

        when(locationSetRepository.findById(1)).thenReturn(Optional.of(locationSet));

        // Act & Assert
        assertThrows(UnauthorizedAccessException.class,
                () -> pathsService.getLocationSet(1, "testuser"));
    }

    /**
     * Оптимізація з готелями
     */
    @Test
    void testOptimizePathWithHotels() {
        // Arrange
        Location locWithHotels = Location.builder()
                .id(1)
                .address("Hotel Location")
                .locality("Paris")
                .searchHotels(true)
                .build();

        LocationSet locationSet = LocationSet.builder()
                .id(1)
                .user(testUser)
                .name("Paris Trip")
                .travelMode(PathType.DRIVING)
                .locationIds(Arrays.asList(1, 2))
                .build();

        Path optimizedPath = Path.builder()
                .id(1)
                .user(testUser)
                .locationSetId(1)
                .totalDistanceMeters(100)
                .totalDurationSeconds(10)
                .orderPathSegIds(List.of(1))
                .build();

        HotelDto hotel = new HotelDto();
        hotel.setName("Hotel Paris");

        when(locationSetRepository.findById(1)).thenReturn(Optional.of(locationSet));
        when(locationRepository.findById(1)).thenReturn(Optional.of(locWithHotels));
        when(locationRepository.findById(2)).thenReturn(Optional.empty());
        when(routeOptimizationService.createOptimizedPath(locationSet)).thenReturn(optimizedPath);
        when(hotelService.searchHotelsInCity("Paris")).thenReturn(List.of(hotel));
        when(pathMapper.toShowPathDto(any())).thenReturn(
                new ShowPathDto(1, null, "Paris Trip", PathType.DRIVING, false, 100, 10, List.of())
        );
        when(locationSetMapper.toShowLocationSetDto(any())).thenReturn(
                new ShowLocationSetDto(1, "Paris Trip", List.of())
        );

        // Act
        PathResponseDto result = pathsService.optimizePath(1, "testuser");

        // Assert
        assertNotNull(result);
        verify(hotelService, times(1)).searchHotelsInCity("Paris");
    }
}


