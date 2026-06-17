package org.example.touristrouteplanner.controllers;

import lombok.AllArgsConstructor;
import org.example.touristrouteplanner.dtos.HotelDto;
import org.example.touristrouteplanner.services.HotelService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller for hotel searching operations.
 *
 * Provides endpoints to search for hotels by location using the Makcorps API.
 */
@AllArgsConstructor
@RestController
@RequestMapping("/hotels")
public class HotelController {

    private final HotelService hotelService;

    /**
     * Search for hotels by location query with default limit.
     *
     * @param query The search query (city name, location, etc.)
     * @return List of hotels matching the query
     */
    @GetMapping("/search")
    public ResponseEntity<List<HotelDto>> searchHotels(
            @RequestParam String query
    ) {
        List<HotelDto> hotels = hotelService.searchHotels(query, 10);
        return ResponseEntity.ok(hotels);
    }

    /**
     * Search for hotels by location query with custom limit.
     *
     * @param query The search query (city name, location, etc.)
     * @param limit Maximum number of results to return (optional, default 10)
     * @return List of hotels matching the query
     */
    @GetMapping("/search/{limit}")
    public ResponseEntity<List<HotelDto>> searchHotelsWithLimit(
            @RequestParam String query,
            @PathVariable int limit
    ) {
        List<HotelDto> hotels = hotelService.searchHotels(query, limit);
        return ResponseEntity.ok(hotels);
    }
}
