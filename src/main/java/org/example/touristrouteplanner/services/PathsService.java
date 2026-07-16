package org.example.touristrouteplanner.services;

import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.client.OpenRouteServiceClient;
import org.example.touristrouteplanner.datastructures.*;
import org.example.touristrouteplanner.datastructures.register.*;
import org.example.touristrouteplanner.datastructures.response.ShowLocationSetDto;
import org.example.touristrouteplanner.datastructures.response.ShowPathDto;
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
    private final LocationSetMapper locationSetMapper;
    private final PathMapper pathMapper;
    private final LocationMapper locationMapper;
    private final PathSegmentMapper pathSegmentMapper;

    @Transactional
    public ShowLocationSetDto createPath(
            CreatePathDto createPathDto,
            String username
    ) {
        if (locationSetRepository.existsByNameAndUserUsername(createPathDto.name(), username)) {
            throw new DuplicatePathNameException("Path with this name already exists");
        }

        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new UserNotFoundException("User not found");
        }

        var travelMode = PathType.valueOf(createPathDto.travelMode().toUpperCase());

        LocationSet locationSet = LocationSet.builder()
                .user(user)
                .name(createPathDto.name())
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
            CreateLocationDto createLocationDto,
            String username
    ) {
        return addLocationToPath(pathId, createLocationDto, username, false);
    }

    @Transactional
    public ShowLocationSetDto addLocationToPath(
            Integer pathId,
            CreateLocationDto createLocationDto,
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
                createLocationDto.address(),
                createLocationDto.locality(),
                createLocationDto.country()
        );
        if (hit == null) {
            throw new IllegalAddressException("Could not geocode address: " + createLocationDto.address() + ", " + createLocationDto.locality() + ", " + createLocationDto.country());
        }

        var location = locationRepository.findByLatitudeAndLongitude(
                BigDecimal.valueOf(hit.lat()),
                BigDecimal.valueOf(hit.lon())
        );

        if(location == null){ // Create a new location if not found
            var newLocation = Location.builder()
                    .address(hit.street() != null && !hit.street().isBlank() ? hit.street() : createLocationDto.address())
                    .locality(hit.locality() != null && !hit.locality().isBlank() ? hit.locality() : createLocationDto.locality())
                    .country(hit.country() != null && !hit.country().isBlank() ? hit.country() : createLocationDto.country())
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

        return PathResponseDto.fromPath(pathDto, locationSet.getId(), locationSetDto.locations());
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