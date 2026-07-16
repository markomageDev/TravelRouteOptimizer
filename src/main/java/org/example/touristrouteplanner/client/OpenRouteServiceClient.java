package org.example.touristrouteplanner.client;

import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.datastructures.GeocodeHit;
import org.example.touristrouteplanner.datastructures.Leg;
import org.example.touristrouteplanner.datastructures.OrsMatrix;
import org.example.touristrouteplanner.exceptions.IllegalAddressException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class OpenRouteServiceClient {

    public static String toOrsProfile(org.example.touristrouteplanner.models.PathType mode) {
        return switch (mode) {
            case DRIVING -> "driving-car";
            case CYCLING -> "cycling-regular";
            case WALKING -> "foot-walking";
        };
    }

    @Value("${ors.api_key}")
    private String apiKey;

    @Value("${ors.base_url}")
    private String baseUrl;

    private WebClient getWebClient() {
        return WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, apiKey)
                .build();
    }

    public GeocodeHit geocodeStructured(String address, String locality, String country) {
        JsonNode root = getWebClient().get()
                .uri(uri -> {
                    var builder = uri.path("/geocode/search/structured")
                            .queryParam("size", 1);

                    if (address != null && !address.isBlank()) {
                        builder.queryParam("address", address);
                    }
                    if (locality != null && !locality.isBlank()) {
                        builder.queryParam("locality", locality);
                    }
                    if (country != null && !country.isBlank()) {
                        builder.queryParam("country", country);
                    }

                    return builder.build();
                })
                .retrieve()
                .onStatus(HttpStatusCode::isError, resp ->
                        resp.bodyToMono(String.class)
                                .map(body -> new WebClientResponseException(
                                        "ORS structured geocode failed: " + body,
                                        resp.statusCode().value(),
                                        resp.statusCode().toString(),
                                        null, null, null)))
                .bodyToMono(JsonNode.class)
                .block();

        String queryDesc = String.format("address=%s, locality=%s, country=%s", address, locality, country);

        return parseGeocodeResponse(root, queryDesc);
    }


    private GeocodeHit parseGeocodeResponse(JsonNode root, String queryDesc) {
        JsonNode features = root.path("features");

        if (!features.isArray() || features.isEmpty()) {
            throw new IllegalAddressException("No geocode results for: " + queryDesc);
        }

        JsonNode node = features.get(0);
        JsonNode props = node.path("properties");
        JsonNode coords = node.path("geometry").path("coordinates");

        double lon = coords.path(0).asDouble();
        double lat = coords.path(1).asDouble();

        String street = props.path("street").asText(
                props.path("name").asText("")
        );

        String locality = props.path("locality").asText(
                props.path("localadmin").asText(
                        props.path("county").asText("")
                )
        );

        String country = props.path("country").asText("");
        String gid = props.path("gid").asText("");

        return new GeocodeHit(lon, lat, street, locality, country, gid);
    }

    public Leg directions(String profile, double lonA, double latA, double lonB, double latB) {
        var payload = Map.of("coordinates", List.of(List.of(lonA, latA), List.of(lonB, latB)));

        JsonNode root = getWebClient().post()
                .uri("/v2/directions/" + profile)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .onStatus(status -> status.isError(), resp ->
                        resp.bodyToMono(String.class)
                                .map(body -> new WebClientResponseException(
                                        "ORS directions failed: " + body,
                                        resp.statusCode().value(),
                                        resp.statusCode().toString(),
                                        null, null, null)))
                .bodyToMono(JsonNode.class)
                .block();

        JsonNode summary = root.path("routes").get(0).path("summary");
        int distanceMeters = (int) summary.path("distance").asDouble();
        int durationSeconds = (int) summary.path("duration").asDouble();

        return new Leg(distanceMeters, durationSeconds);
    }

    public OrsMatrix matrix(
            String profile,
            List<double[]> lonLatPairs
    ) {
        var payload = Map.of(
                "locations", lonLatPairs,
                "metrics", List.of("distance", "duration"),
                "units", "m"
        );

        JsonNode root = getWebClient().post()
                .uri("/v2/matrix/" + profile)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();

        int n = root.path("distances").size();

        int[][] dist = new int[n][n];
        int[][] dur = new int[n][n];

        for (int i = 0; i < n; i++) {
            JsonNode dRow = root.path("distances").get(i);
            JsonNode tRow = root.path("durations").get(i);
            for (int j = 0; j < n; j++) {
                dist[i][j] = dRow.get(j).asInt();
                dur[i][j] = tRow.get(j).asInt();
            }
        }

        return new OrsMatrix(dist, dur);
    }
}