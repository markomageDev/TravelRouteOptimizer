package org.example.touristrouteplanner.client;

import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.dtos.HotelDto;
import org.example.touristrouteplanner.dtos.HotelsResponseDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class MakcorpsClient {

    @Value("${makcorps.api_key}")
    private String apiKey;

    @Value("${makcorps.base_url}")
    private String baseUrl;

    private WebClient getWebClient() {
        if (apiKey == null || apiKey.isEmpty()) {
            log.error("❌ CRITICAL: MAKCORPS_API_KEY environment variable is NOT SET or is EMPTY!");
            System.err.println("❌ CRITICAL ERROR: MAKCORPS_API_KEY environment variable is NOT SET or is EMPTY!");
            System.err.println("   Hotel search will FAIL");
            System.err.println("   Please set: export MAKCORPS_API_KEY=your_api_key_here");
        }
        return WebClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    /**
     * Search for hotels by location query.
     *
     * @param query The search query (city name, location, etc.)
     * @param limit Maximum number of results to return
     * @return HotelsResponseDto containing list of hotels
     */
    public HotelsResponseDto searchHotels(String query, int limit) {
        try {
            log.info("🔍 Searching hotels: name='{}', limit={}", query, limit);
            System.out.println("🔍 [HOTEL SEARCH] City: " + query);

            JsonNode root = getWebClient().get()
                    .uri(uri -> uri.path("/mapping")
                            .queryParam("name", query)
                            .queryParam("api_key", apiKey)
                            .build())
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, resp -> {
                        log.warn("⚠️ Makcorps API error: status={}, response will be handled", resp.statusCode());
                        return resp.bodyToMono(String.class)
                                .doOnNext(body -> {
                                    log.error("❌ Makcorps hotel search failed for '{}': HTTP {} - {}",
                                            query, resp.statusCode().value(), body);
                                    System.err.println("❌ [HOTEL SEARCH ERROR] City: " + query);
                                    System.err.println("   Status: " + resp.statusCode().value());
                                    System.err.println("   Error: " + body);
                                    if (resp.statusCode().value() == 401) {
                                        System.err.println("   ⚠️  UNAUTHORIZED - Check your MAKCORPS_API_KEY!");
                                    }
                                })
                                .map(body -> new WebClientResponseException(
                                        "Makcorps hotel search failed: " + body,
                                        resp.statusCode().value(),
                                        resp.statusCode().toString(),
                                        null, null, null));
                    })
                    .bodyToMono(JsonNode.class)
                    .block();

            if (root == null) {
                log.warn("⚠️ Makcorps returned null response for city: '{}'", query);
                System.out.println("⚠️ [HOTEL SEARCH] No response from Makcorps for: " + query);
                return new HotelsResponseDto(List.of());
            }

            log.info("📊 Raw response: {}", root.toPrettyString());

            HotelsResponseDto response = parseHotelsResponse(root, limit);
            log.info("✅ Found {} hotels for city: '{}'", response.getData().size(), query);
            System.out.println("✅ [HOTEL SEARCH] Found " + response.getData().size() + " hotels for: " + query);
            return response;
        } catch (WebClientResponseException e) {
            log.error("❌ WebClient error searching hotels for '{}': HTTP {} - {}",
                    query, e.getStatusCode(), e.getMessage());
            System.err.println("❌ [HOTEL SEARCH ERROR] WebClient exception for: " + query);
            System.err.println("   Status: " + e.getStatusCode());
            if (e.getStatusCode().value() == 401) {
                System.err.println("   ⚠️  UNAUTHORIZED - Check your MAKCORPS_API_KEY!");
            }
            return new HotelsResponseDto(List.of());
        } catch (Exception e) {
            log.error("❌ Unexpected error searching hotels for '{}': {}", query, e.getMessage(), e);
            System.err.println("❌ [HOTEL SEARCH ERROR] Exception for: " + query);
            System.err.println("   Error: " + e.getMessage());
            return new HotelsResponseDto(List.of());
        }
    }

    /**
     * Parse the hotel search response from Makcorps API.
     * Response is an array with objects that have a "type" field.
     * We filter by type=="HOTEL" and extract hotel information.
     *
     * @param root The JSON response root node (should be an array)
     * @param limit Maximum number of hotels to return
     * @return HotelsResponseDto containing list of parsed hotels
     */
    private HotelsResponseDto parseHotelsResponse(JsonNode root, int limit) {
        List<HotelDto> hotels = new ArrayList<>();

        // Response is an array, iterate through it
        if (root.isArray()) {
            int count = 0;
            for (JsonNode item : root) {
                // Filter by type=="HOTEL"
                String type = item.path("type").asText("");
                if ("HOTEL".equalsIgnoreCase(type)) {
                    // Extract hotel data
                    String name = item.path("name").asText("");
                    String city = item.path("address").asText("");
                    String country = item.path("country").asText("");
                    String hotelId = item.path("id").asText("");

                    HotelDto hotel = new HotelDto(name, city, country, hotelId);
                    hotels.add(hotel);
                    log.info("🏨 Hotel found: {} in {}", name, city);

                    count++;
                    if (count >= limit) {
                        break;
                    }
                }
            }
        }

        return new HotelsResponseDto(hotels);
    }
}
