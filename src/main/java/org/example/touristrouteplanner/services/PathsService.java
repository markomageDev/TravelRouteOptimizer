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
        if (locationSetRepository.existsByNameAndUserUsername(createPathDto.getName(), username)) {
            throw new DuplicatePathNameException("Path with this name already exists");
        }

        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new UserNotFoundException("User not found");
        }

        var travelMode = PathType.valueOf(createPathDto.getTravelMode().toUpperCase());

        LocationSet locationSet = LocationSet.builder()
                .user(user)
                .name(createPathDto.getName())
                .travelMode(travelMode)
                .locationIds(new ArrayList<>())
                .build();

        locationSetRepository.save(locationSet);

        return locationSetMapper.toShowLocationSetDto(locationSet);
    }

    public void deletePath(
            Integer pathId,
            String username
    ) {
        if(!locationSetRepository.existsByIdAndUserUsername(pathId, username)) {
            throw new PathNotFoundException("Path does not exist or does not belong to user");
        }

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
        LocationSet locationSet = locationSetRepository.findById(pathId)
                .orElseThrow(() -> new PathNotFoundException("Path not found"));

        if (!locationSet.getUser().getUsername().equals(username)) {
            throw new UnauthorizedAccessException("Path does not belong to user");
        }

        pathsRepository.deleteAllByLocationSetId(pathId);

        GeocodeHit hit = orsClient.geocodeStructured(
                registerLocationDto.address(),
                registerLocationDto.locality(),
                registerLocationDto.country()
        );
        if (hit == null) {
            throw new IllegalAddressException("Could not geocode address: " + registerLocationDto.address() + ", " + registerLocationDto.locality() + ", " + registerLocationDto.country());
        }

        var location = locationRepository.findByLatitudeAndLongitude(
                BigDecimal.valueOf(hit.lat()),
                BigDecimal.valueOf(hit.lon())
        );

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
            location = locationRepository.save(newLocation);
        } else {
            log.info("📍 Location already exists, updating searchHotels flag to: {}", searchHotels);
            location.setSearchHotels(searchHotels);
            location = locationRepository.save(location);
        }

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
        LocationSet locationSet = locationSetRepository.findById(pathId)
                .orElseThrow(() -> new PathNotFoundException("Path not found"));

        if (!locationSet.getUser().getUsername().equals(username)) {
            throw new UnauthorizedAccessException("Path does not belong to user");
        }

        pathsRepository.deleteAllByLocationSetId(pathId);

        locationSet.getLocationIds().remove(locationId);
        locationSetRepository.save(locationSet);

        return toShowLocationSetDtoWithLocations(locationSet);
    }

    @Transactional
    public ShowLocationSetDto getLocationSet(
            Integer pathId,
            String username
    ) {
        LocationSet locationSet = locationSetRepository.findById(pathId)
                .orElseThrow(() -> new PathNotFoundException("Path not found"));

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
        var locationSet = locationSetRepository.findById(locationSetId)
                .orElseThrow(() -> new PathNotFoundException("Path not found"));

        if (!locationSet.getUser().getUsername().equals(username)) {
            throw new UnauthorizedAccessException("Path does not belong to user");
        }

        if (locationSet.getLocationIds().size() < 2) {
            throw new InsufficientLocationsException("Need at least 2 locations to optimize");
        }

        pathsRepository.deleteAllByLocationSetId(locationSetId);

        Path path = routeOptimizationService.createOptimizedPath(
                locationSet
        );

        var pathDto = toShowPathDtoWithSegments(path);
        var locationSetDto = toShowLocationSetDtoWithLocations(locationSet);

        List<CityHotelsDto> hotels = searchHotelsForLocations(locationSet);

        if (hotels != null && !hotels.isEmpty()) {
            log.info("✅ Hotels found for path optimization, returning with hotels data");
            return PathResponseDto.fromPathWithHotels(pathDto, locationSet.getId(), locationSetDto.locations(), hotels);
        }

        return PathResponseDto.fromPath(pathDto, locationSet.getId(), locationSetDto.locations());
    }

    private List<CityHotelsDto> searchHotelsForLocations(LocationSet locationSet) {
        List<CityHotelsDto> allHotels = new ArrayList<>();

        if (locationSet.getLocationIds() == null || locationSet.getLocationIds().isEmpty()) {
            return allHotels;
        }

        var locations = locationSet.getLocationIds().stream()
                .map(locationRepository::findById)
                .filter(opt -> opt.isPresent())
                .map(opt -> opt.get())
                .toList();

        log.info("🔍 Searching hotels for {} locations", locations.size());

        for (Location location : locations) {
            if (location.getSearchHotels() != null && location.getSearchHotels()) {
                log.info("🏨 Searching hotels in: {}", location.getLocality());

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
        List<PathResponseDto> routes = new ArrayList<>();

        List<Path> paths = pathsRepository.findAllByUserUsername(username);
        List<LocationSet> locationSets = locationSetRepository.findAllByUserUsername(username);

        for (LocationSet locationSet : locationSets) {
            Path correspondingPath = null;

            for (Path path : paths) {
                if (path.getLocationSetId() != null && path.getLocationSetId().equals(locationSet.getId())) {
                    correspondingPath = path;
                    break;
                }
            }

            if (correspondingPath != null) {
                var pathDto = toShowPathDtoWithSegments(correspondingPath);
                var locationSetDto = toShowLocationSetDtoWithLocations(locationSet);
                routes.add(PathResponseDto.fromPath(pathDto, locationSet.getId(), locationSetDto.locations()));
            }
            else {
                var locationSetDto = toShowLocationSetDtoWithLocations(locationSet);
                routes.add(PathResponseDto.fromLocationSet(locationSetDto, locationSet.getTravelMode()));
            }
        }

        return routes;
    }

    private ShowLocationSetDto toShowLocationSetDtoWithLocations(LocationSet locationSet) {
        var dto = locationSetMapper.toShowLocationSetDto(locationSet);

        if (locationSet.getLocationIds() == null || locationSet.getLocationIds().isEmpty()) {
            return new ShowLocationSetDto(dto.id(), dto.name(), List.of());
        }

        var locations = locationSet.getLocationIds().stream()
                .map(locationRepository::findById)
                .filter(opt -> opt.isPresent())
                .map(opt -> opt.get())
                .map(locationMapper::toShowLocationDto)
                .toList();

        return new ShowLocationSetDto(dto.id(), dto.name(), locations);
    }

    private ShowPathDto toShowPathDtoWithSegments(Path path) {
        var dto = pathMapper.toShowPathDto(path);

        if (path.getOrderPathSegIds() == null || path.getOrderPathSegIds().isEmpty()) {
            return new ShowPathDto(
                    dto.id(), dto.showUserDto(), dto.name(), dto.travelMode(),
                    dto.isFavourite(), dto.totalDistanceMeters(), dto.totalDurationSeconds(),
                    List.of()
            );
        }

        var segmentsMap = pathsSegmentRepo.findAllWithLocationsByIdIn(path.getOrderPathSegIds())
                .stream()
                .collect(java.util.stream.Collectors.toMap(PathsSegment::getId, seg -> seg));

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