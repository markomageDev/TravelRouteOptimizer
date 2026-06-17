package org.example.touristrouteplanner.controllers;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.example.touristrouteplanner.dtos.records.RegisterLocationDto;
import org.example.touristrouteplanner.dtos.records.RegisterLocationWithHotelsDto;
import org.example.touristrouteplanner.dtos.records.PathResponseDto;
import org.example.touristrouteplanner.dtos.records.ShowLocationSetDto;
import org.example.touristrouteplanner.dtos.CreatePathDto;

import java.util.List;
import org.example.touristrouteplanner.exceptions.AuthenticationFailedException;
import org.example.touristrouteplanner.security.JwtService;
import org.example.touristrouteplanner.services.PathsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@AllArgsConstructor
@RestController
@RequestMapping("/paths")
public class PathsController {

    private final PathsService pathsService;
    private final JwtService jwtService;

    @PostMapping
    public ResponseEntity<ShowLocationSetDto> createPath(
            @Valid @RequestBody CreatePathDto createPathDto,
            @RequestHeader("Authorization") String authHeader
    ) {
        String username = extractUsernameFromAuthHeader(authHeader);

        ShowLocationSetDto createdPath = pathsService.createPath(
                createPathDto,
                username
        );

        URI uri = UriComponentsBuilder.fromPath("/paths/{id}")
                .buildAndExpand(createdPath.id())
                .toUri();

        return ResponseEntity.created(uri).body(createdPath);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePath(
            @PathVariable Integer id,
            @RequestHeader("Authorization") String authHeader
    ) {
        String username = extractUsernameFromAuthHeader(authHeader);

        pathsService.deletePath(id, username);

        return ResponseEntity.noContent().build();
    }


    @PostMapping("/{id}/locations")
    public ResponseEntity<ShowLocationSetDto> addLocationToPath(
            @PathVariable Integer id,
            @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody RegisterLocationWithHotelsDto registerLocationWithHotelsDto
    ) {
        String username = extractUsernameFromAuthHeader(authHeader);

        var registerLocationDto = new RegisterLocationDto(
                registerLocationWithHotelsDto.address(),
                registerLocationWithHotelsDto.locality(),
                registerLocationWithHotelsDto.country()
        );

        var updatedLocationSet = pathsService.addLocationToPath(
                id,
                registerLocationDto,
                username,
                registerLocationWithHotelsDto.searchHotels()
        );

        return ResponseEntity.ok(updatedLocationSet);
    }

    @DeleteMapping("/{id}/locations/{locationId}")
    public ResponseEntity<ShowLocationSetDto> deleteLocationFromPath(
            @PathVariable Integer id,
            @PathVariable Integer locationId,
            @RequestHeader("Authorization") String authHeader
    ) {
        String username = extractUsernameFromAuthHeader(authHeader);

        ShowLocationSetDto updatedLocationSet = pathsService.deleteLocationFromPath(
                id,
                locationId,
                username
        );

        return ResponseEntity.ok(updatedLocationSet);
    }

    @PostMapping("/{id}/optimize")
    public ResponseEntity<PathResponseDto> optimizePath(
            @PathVariable Integer id,
            @RequestHeader("Authorization") String authHeader
    ) {
        String username = extractUsernameFromAuthHeader(authHeader);

        var optimizedPath = pathsService.optimizePath(id, username);

        return ResponseEntity.ok(optimizedPath);
    }

    @GetMapping
    public ResponseEntity<List<PathResponseDto>> getAllPaths(
            @RequestHeader("Authorization") String authHeader
    ) {
        String username = extractUsernameFromAuthHeader(authHeader);

        var routes = pathsService.getAllPaths(username);

        return ResponseEntity.ok(routes);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ShowLocationSetDto> getLocationsInPath(
            @PathVariable Integer id,
            @RequestHeader("Authorization") String authHeader
    ) {
        String username = extractUsernameFromAuthHeader(authHeader);

        var locationSet = pathsService.getLocationSet(id, username);

        return ResponseEntity.ok(locationSet);
    }

    private String extractUsernameFromAuthHeader(String authHeader) {

        if (!authHeader.startsWith("Bearer ")) {
            throw new AuthenticationFailedException("Invalid access token");
        }

        String token = authHeader.substring(7);

        return jwtService.extractSubject(token);
    }
}