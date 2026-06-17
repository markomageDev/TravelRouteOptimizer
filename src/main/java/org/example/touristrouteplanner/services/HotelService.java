package org.example.touristrouteplanner.services;

import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.client.MakcorpsClient;
import org.example.touristrouteplanner.dtos.HotelDto;
import org.example.touristrouteplanner.dtos.HotelsResponseDto;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for hotel searching operations.
 *
 * Provides methods to search for hotels by location using the Makcorps API.
 */
@Service
@RequiredArgsConstructor
public class HotelService {

    private final MakcorpsClient makcorpsClient;

    // Fixed limit for hotel search results per city
    private static final int HOTELS_PER_CITY = 3;

    /**
     * Search for hotels by city with fixed limit of 3 hotels.
     *
     * @param city The city name to search for hotels
     * @return List of up to 3 hotels in the city
     */
    public List<HotelDto> searchHotelsInCity(String city) {
        try {
            HotelsResponseDto response = makcorpsClient.searchHotels(city, HOTELS_PER_CITY);
            List<HotelDto> hotels = response.getData() != null ? response.getData() : List.of();

            // Limit to 3 hotels even if API returns more
            return hotels.stream()
                    .limit(HOTELS_PER_CITY)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            // If hotel search fails, return empty list without breaking the flow
            return List.of();
        }
    }

    /**
     * Search for hotels by location query with custom limit.
     *
     * @param query The search query (city name, location, etc.)
     * @param limit Maximum number of results to return
     * @return List of hotels matching the query
     */
    public List<HotelDto> searchHotels(String query, int limit) {
        HotelsResponseDto response = makcorpsClient.searchHotels(query, limit);
        return response.getData() != null ? response.getData() : List.of();
    }
}

