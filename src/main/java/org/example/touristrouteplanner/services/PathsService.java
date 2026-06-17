// PathsService.java (full replacement)
package org.example.touristrouteplanner.services;

import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.client.OpenRouteServiceClient;
import org.example.touristrouteplanner.dtos.CreatePathDto;
import org.example.touristrouteplanner.dtos.records.*;
import org.example.touristrouteplanner.exceptions.IllegalAddressException;
import org.example.touristrouteplanner.exceptions.DuplicatePathNameException;
import org.example.touristrouteplanner.exceptions.UserNotFoundException;
import org.example.touristrouteplanner.exceptions.PathNotFoundException;
import org.example.touristrouteplanner.exceptions.UnauthorizedAccessException;
import org.example.touristrouteplanner.exceptions.InsufficientLocationsException;
import org.example.touristrouteplanner.mappers.LocationMapper;
import org.example.touristrouteplanner.mappers.LocationSetMapper;
import org.example.touristrouteplanner.mappers.PathMapper;
import org.example.touristrouteplanner.mappers.PathSegmentMapper;
import org.example.touristrouteplanner.models.*;
import org.example.touristrouteplanner.repositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.example.touristrouteplanner.dtos.CityHotelsDto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервіс для управління наборами локацій (шляхами) та їх оптимізацією.
 * Коментарі українською — короткі пояснення до ключових операцій.
 * Код логіки не змінювався.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PathsService {

    private final PathsRepository pathsRepository;
    private final UserRepository userRepository;
    private final LocationSetRepository locationSetRepository;
    private final LocationRepository locationRepository;
    private final PathsSegmentRepository pathsSegmentRepo;
    private final RouteOptimizationService routeOptimizationService;
    private final OpenRouteServiceClient orsClient;
    private final HotelService hotelService;
    private final LocationSetMapper locationSetMapper;
    private final PathMapper pathMapper;
    private final LocationMapper locationMapper;
    private final PathSegmentMapper pathSegmentMapper;

    @Transactional
    public ShowLocationSetDto createPath(
            CreatePathDto createPathDto,
            String username
    ) {
        // Перевіряємо дублікати і створюємо порожній LocationSet для користувача
        // Якщо шлях з таким ім'ям вже існує для користувача — кидаємо виняток
        if (locationSetRepository.existsByNameAndUserUsername(createPathDto.getName(), username)) {
            throw new DuplicatePathNameException("Path with this name already exists");
        }

        // Знаходимо користувача у базі
        User user = userRepository.findByUsername(username);
        // Якщо користувача не знайдено — помилка
        if (user == null) {
            throw new UserNotFoundException("User not found");
        }

        // Режим подорожі (з рядка в enum)
        var travelMode = PathType.valueOf(createPathDto.getTravelMode().toUpperCase());

        // Створюємо новий об'єкт LocationSet для збереження
        LocationSet locationSet = LocationSet.builder()
                .user(user)
                .name(createPathDto.getName())
                .travelMode(travelMode)
                .locationIds(new ArrayList<>())
                .build();

        // Зберігаємо новий LocationSet
        locationSetRepository.save(locationSet);

        return locationSetMapper.toShowLocationSetDto(locationSet);
    }

    public void deletePath(
            Integer pathId,
            String username
    ) {
        // Видаляємо набір локацій, якщо він належить користувачу
        // Якщо набір не існує або не належить користувачу — кидаємо помилку
        if(!locationSetRepository.existsByIdAndUserUsername(pathId, username)) {
            throw new PathNotFoundException("Path does not exist or does not belong to user");
        }

        // Виконуємо видалення по id
        locationSetRepository.deleteById(pathId);
    }

    @Transactional
    public ShowLocationSetDto addLocationToPath(
            Integer pathId,
            RegisterLocationDto registerLocationDto,
            String username
    ) {
        return addLocationToPath(pathId, registerLocationDto, username, false);
    }

    @Transactional
    public ShowLocationSetDto addLocationToPath(
            Integer pathId,
            RegisterLocationDto registerLocationDto,
            String username,
            boolean searchHotels
    ) {
        // Валідуємо власника шляху
        LocationSet locationSet = locationSetRepository.findById(pathId)
                .orElseThrow(() -> new PathNotFoundException("Path not found"));

        // Якщо шлях не належить користувачу — відхиляємо операцію
        if (!locationSet.getUser().getUsername().equals(username)) {
            throw new UnauthorizedAccessException("Path does not belong to user");
        }

        // Видаляємо попередні згенеровані оптимізовані шляхи для цього набору (буде згенеровано знову)
        pathsRepository.deleteAllByLocationSetId(pathId);

        // Геокодуємо адресу через ORS і знаходимо/створюємо локацію в БД
        GeocodeHit hit = orsClient.geocodeStructured(
                registerLocationDto.address(),
                registerLocationDto.locality(),
                registerLocationDto.country()
        );
        // Якщо геокодування не повернуло результат — кидаємо помилку
        if (hit == null) {
            throw new IllegalAddressException("Could not geocode address: " + registerLocationDto.address() + ", " + registerLocationDto.locality() + ", " + registerLocationDto.country());
        }

        // Шукаємо існуючу локацію за координатами
        var location = locationRepository.findByLatitudeAndLongitude(
                BigDecimal.valueOf(hit.lat()),
                BigDecimal.valueOf(hit.lon())
        );

        // Якщо така локація відсутна в базі — створюємо нову
        if(location == null){ // Create a new location if not found
            var newLocation = Location.builder()
                    .address(hit.street() != null && !hit.street().isBlank() ? hit.street() : registerLocationDto.address())
                    .locality(hit.locality() != null && !hit.locality().isBlank() ? hit.locality() : registerLocationDto.locality())
                    .country(hit.country() != null && !hit.country().isBlank() ? hit.country() : registerLocationDto.country())
                    .latitude(BigDecimal.valueOf(hit.lat()))
                    .longitude(BigDecimal.valueOf(hit.lon()))
                    .favourite(false)
                    .searchHotels(searchHotels)
                    .build();
            // Зберігаємо нову локацію
            location = locationRepository.save(newLocation);
        } else {
            // Якщо локація вже існує, оновлюємо флаг searchHotels
            log.info("📍 Location already exists, updating searchHotels flag to: {}", searchHotels);
            location.setSearchHotels(searchHotels);
            location = locationRepository.save(location);
        }

        // Додаємо ідентифікатор локації до набору і зберігаємо
        locationSet.getLocationIds().add(location.getId());
        locationSetRepository.save(locationSet);

        return toShowLocationSetDtoWithLocations(locationSet);
    }

    @Transactional
    public ShowLocationSetDto deleteLocationFromPath(
            Integer pathId,
            Integer locationId,
            String username
    ) {
        // Видаляємо локацію з набору (перевірка власника)
        LocationSet locationSet = locationSetRepository.findById(pathId)
                .orElseThrow(() -> new PathNotFoundException("Path not found"));

        // Якщо шлях не належить користувачу — відхиляємо операцію
        if (!locationSet.getUser().getUsername().equals(username)) {
            throw new UnauthorizedAccessException("Path does not belong to user");
        }

        // Видаляємо згенеровані шляхи для цього набору
        pathsRepository.deleteAllByLocationSetId(pathId);

        // Видаляємо id локації з набору і зберігаємо
        locationSet.getLocationIds().remove(locationId);
        locationSetRepository.save(locationSet);

        return toShowLocationSetDtoWithLocations(locationSet);
    }

    @Transactional
    public ShowLocationSetDto getLocationSet(
            Integer pathId,
            String username
    ) {
        // Повертає набір локацій користувача з детальною інформацією
        LocationSet locationSet = locationSetRepository.findById(pathId)
                .orElseThrow(() -> new PathNotFoundException("Path not found"));

        // Якщо шлях не належить користувачу — відхиляємо доступ
        if (!locationSet.getUser().getUsername().equals(username)) {
            throw new UnauthorizedAccessException("Path does not belong to user");
        }

        return toShowLocationSetDtoWithLocations(locationSet);
    }

    @Transactional
    public PathResponseDto optimizePath(
            Integer locationSetId,
            String username
    ) {
        // Валідую власника і мінімальну кількість локацій, потім делегую оптимізацію
        var locationSet = locationSetRepository.findById(locationSetId)
                .orElseThrow(() -> new PathNotFoundException("Path not found"));

        // Якщо шлях не належить користувачу — відхиляємо операцію
        if (!locationSet.getUser().getUsername().equals(username)) {
            throw new UnauthorizedAccessException("Path does not belong to user");
        }

        // Якщо менше двох локацій — оптимізація неможлива
        if (locationSet.getLocationIds().size() < 2) {
            throw new InsufficientLocationsException("Need at least 2 locations to optimize");
        }

        // Видаляємо старі результати цього LocationSet перед генерацією нового
        pathsRepository.deleteAllByLocationSetId(locationSetId);

        // Делегуємо створення оптимізованого Path до RouteOptimizationService
        Path path = routeOptimizationService.createOptimizedPath(
                locationSet
        );

        // Формуємо DTO з отриманого Path для відповіді
        var pathDto = toShowPathDtoWithSegments(path);
        // Формуємо DTO з исходного LocationSet (щоб включити деталі локацій)
        var locationSetDto = toShowLocationSetDtoWithLocations(locationSet);

        // Пошук готелів для локацій, де користувач попросив пошук
        List<CityHotelsDto> hotels = searchHotelsForLocations(locationSet);

        // Якщо знайдено готелі, повертаємо з ними; інакше без
        if (hotels != null && !hotels.isEmpty()) {
            log.info("✅ Hotels found for path optimization, returning with hotels data");
            return PathResponseDto.fromPathWithHotels(pathDto, locationSet.getId(), locationSetDto.locations(), hotels);
        }

        return PathResponseDto.fromPath(pathDto, locationSet.getId(), locationSetDto.locations());
    }

    /**
     * Пошук готелів для локацій, які позначені searchHotels=true
     */
    private List<CityHotelsDto> searchHotelsForLocations(LocationSet locationSet) {
        List<CityHotelsDto> allHotels = new ArrayList<>();

        if (locationSet.getLocationIds() == null || locationSet.getLocationIds().isEmpty()) {
            return allHotels;
        }

        // Завантажуємо всі локації для цього набору
        var locations = locationSet.getLocationIds().stream()
                .map(locationRepository::findById)
                .filter(opt -> opt.isPresent())
                .map(opt -> opt.get())
                .toList();

        log.info("🔍 Searching hotels for {} locations", locations.size());

        // Для кожної локації, де searchHotels=true, шукаємо готелі
        for (Location location : locations) {
            if (location.getSearchHotels() != null && location.getSearchHotels()) {
                log.info("🏨 Searching hotels in: {}", location.getLocality());

                // Шукаємо готелі в цьому місті
                var hotels = hotelService.searchHotelsInCity(location.getLocality());

                if (hotels != null && !hotels.isEmpty()) {
                    log.info("✅ Found {} hotels in {}", hotels.size(), location.getLocality());
                    allHotels.add(new CityHotelsDto(location.getLocality(), location.getCountry(), hotels));
                } else {
                    log.warn("⚠️ No hotels found in {}", location.getLocality());
                }
            }
        }

        if (allHotels.isEmpty()) {
            log.info("ℹ️ No locations marked for hotel search or no hotels found");
        } else {
            log.info("✅ Total: {} cities with hotels found", allHotels.size());
        }

        return allHotels;
    }

    @Transactional
    public List<PathResponseDto> getAllPaths(String username) {
        // Повертає всі шляхи (оптимізовані та набори без оптимізації) для користувача
        List<PathResponseDto> routes = new ArrayList<>();

        List<Path> paths = pathsRepository.findAllByUserUsername(username);
        List<LocationSet> locationSets = locationSetRepository.findAllByUserUsername(username);

        for (LocationSet locationSet : locationSets) {
            Path correspondingPath = null;

            // Шукаємо Path, що відповідає цьому LocationSet
            for (Path path : paths) {
                // Якщо у Path вказаний locationSetId і він співпадає з поточним LocationSet — беремо цей Path
                if (path.getLocationSetId() != null && path.getLocationSetId().equals(locationSet.getId())) {
                    correspondingPath = path;
                    break;
                }
            }

            // Якщо для цього LocationSet існує оптимізований Path — додаємо його як результат,
            // інакше повертаємо DTO тільки з LocationSet інформацією
            if (correspondingPath != null) {
                // Формуємо DTO з Path перед додаванням у результати
                var pathDto = toShowPathDtoWithSegments(correspondingPath);
                // Формуємо DTO з LocationSet, щоб додати деталі локацій у відповідь
                var locationSetDto = toShowLocationSetDtoWithLocations(locationSet);
                routes.add(PathResponseDto.fromPath(pathDto, locationSet.getId(), locationSetDto.locations()));
            }
            else {
                // Формуємо DTO тільки з LocationSet (оптимізований Path відсутній)
                var locationSetDto = toShowLocationSetDtoWithLocations(locationSet);
                routes.add(PathResponseDto.fromLocationSet(locationSetDto, locationSet.getTravelMode()));
            }
        }

        return routes;
    }

    // Helper methods to populate DTOs with related entities
    private ShowLocationSetDto toShowLocationSetDtoWithLocations(LocationSet locationSet) {
        // Формуємо базовий DTO для LocationSet (без списку локацій)
        var dto = locationSetMapper.toShowLocationSetDto(locationSet);

        // Якщо в наборі немає локацій — повертаємо DTO з порожнім списком
        if (locationSet.getLocationIds() == null || locationSet.getLocationIds().isEmpty()) {
            return new ShowLocationSetDto(dto.id(), dto.name(), List.of());
        }

        // Завантажуємо всі локації за їхніми id і трансформуємо у DTO
        var locations = locationSet.getLocationIds().stream()
                .map(locationRepository::findById)
                .filter(opt -> opt.isPresent())
                .map(opt -> opt.get())
                .map(locationMapper::toShowLocationDto)
                .toList();

        return new ShowLocationSetDto(dto.id(), dto.name(), locations);
    }

    private ShowPathDto toShowPathDtoWithSegments(Path path) {
        // Формуємо базовий DTO для Path (без списку сегментів)
        var dto = pathMapper.toShowPathDto(path);

        // Якщо шлях не має сегментів — повертаємо DTO з порожнім списком сегментів
        if (path.getOrderPathSegIds() == null || path.getOrderPathSegIds().isEmpty()) {
            return new ShowPathDto(
                    dto.id(), dto.showUserDto(), dto.name(), dto.travelMode(),
                    dto.isFavourite(), dto.totalDistanceMeters(), dto.totalDurationSeconds(),
                    List.of()
            );
        }

        // Завантажуємо всі сегменти з локаціями і будуємо мапу id -> сегмент
        var segmentsMap = pathsSegmentRepo.findAllWithLocationsByIdIn(path.getOrderPathSegIds())
                .stream()
                .collect(java.util.stream.Collectors.toMap(PathsSegment::getId, seg -> seg));

        // Формуємо впорядкований список DTO сегментів за збереженим порядком id
        var segments = path.getOrderPathSegIds().stream()
                .map(segmentsMap::get)
                .filter(seg -> seg != null)
                .map(pathSegmentMapper::toPathSegmentDto)
                .toList();

        return new ShowPathDto(
                dto.id(), dto.showUserDto(), dto.name(), dto.travelMode(),
                dto.isFavourite(), dto.totalDistanceMeters(), dto.totalDurationSeconds(),
                segments
        );
    }
}