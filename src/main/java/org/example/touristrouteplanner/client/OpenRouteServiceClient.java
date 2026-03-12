package org.example.touristrouteplanner.client;

import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.dtos.records.GeocodeHit;
import org.example.touristrouteplanner.dtos.records.Leg;
import org.example.touristrouteplanner.dtos.records.OrsMatrix;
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

/**
 * Клієнт для OpenRouteService (ORS).
 *
 * Використовується WebClient, щоб звертатись до ORS API і отримувати:
 *  - геокодування (structured search через Pelias),
 *  - directions (відстань/час між 2 точками),
 *  - matrix (матриця відстаней/часу між багатьма точками).
 *
 * ВАЖЛИВО: логіку не змінював — лише додав українські коментарі.
 */
// Lombok: 생성ує конструктор для final-полів (в нас їх зараз нема, але анотація лишається як є)
@Component
@RequiredArgsConstructor
public class OpenRouteServiceClient {

    // Перетворюємо наш enum PathType у рядок-профіль, який розуміє ORS API
    public static String toOrsProfile(org.example.touristrouteplanner.models.PathType mode) {
        // ORS має різні профілі для різних типів переміщення
        return switch (mode) {
            case DRIVING -> "driving-car";
            case BICYCLING -> "cycling-regular";
            case WALKING -> "foot-walking";
        };
    }

    // API ключ ORS (передається у заголовку Authorization)
    @Value("${ors.api_key}")
    private String apiKey;

    // Базовий URL ORS (наприклад https://api.openrouteservice.org)
    @Value("${ors.base_url}")
    private String baseUrl;

    // Будуємо WebClient з baseUrl та дефолтним заголовком Authorization=apiKey
    private WebClient getWebClient() {
        return WebClient.builder()
                // Вказуємо базовий URL, щоб далі використовувати відносні шляхи
                .baseUrl(baseUrl)
                // Додаємо API ключ у заголовок Authorization для кожного запиту
                .defaultHeader(HttpHeaders.AUTHORIZATION, apiKey)
                .build();
    }

    // Structured geocoding for more precise results using Pelias structured search
    // Геокодування: пробуємо максимально точно знайти координати за адресою/містом/країною
    // Викликаємо ORS Pelias structured search і беремо перший (найкращий) результат
    public GeocodeHit geocodeStructured(String address, String locality, String country) {
        // 1) Відправляємо GET-запит до /geocode/search/structured
        JsonNode root = getWebClient().get()
                .uri(uri -> {
                    // 2) Збираємо URI і додаємо query params лише якщо вони не порожні
                    var builder = uri.path("/geocode/search/structured")
                            // Попросимо ORS повернути лише 1 результат (топ-матч)
                            .queryParam("size", 1);

                    if (address != null && !address.isBlank()) {
                        // Якщо address заданий — додаємо його як параметр
                        builder.queryParam("address", address);
                    }
                    if (locality != null && !locality.isBlank()) {
                        // Якщо locality заданий — додаємо його як параметр (місто/населений пункт)
                        builder.queryParam("locality", locality);
                    }
                    if (country != null && !country.isBlank()) {
                        // Якщо country заданий — додаємо його як параметр (країна)
                        builder.queryParam("country", country);
                    }

                    return builder.build();
                })
                // 3) Виконуємо запит і готуємось отримати відповідь
                .retrieve()
                // 4) Якщо ORS повернув помилку (4xx/5xx) — читаємо body і кидаємо WebClientResponseException
                .onStatus(HttpStatusCode::isError, resp ->
                        resp.bodyToMono(String.class)
                                .map(body -> new WebClientResponseException(
                                        "ORS structured geocode failed: " + body,
                                        resp.statusCode().value(),
                                        resp.statusCode().toString(),
                                        null, null, null)))
                // 5) Просимо WebClient перетворити JSON у JsonNode
                .bodyToMono(JsonNode.class)
                // 6) Блокуємо потік і чекаємо відповідь (sync-використання WebClient)
                .block();

        // 7) Робимо опис запиту (для тексту помилки, якщо результатів нема)
        String queryDesc = String.format("address=%s, locality=%s, country=%s", address, locality, country);

        // 8) Парсимо відповідь і повертаємо наш GeocodeHit
        return parseGeocodeResponse(root, queryDesc);
    }

    // Shared parsing logic for geocode responses

    // Спільна логіка парсингу geocode-відповіді (для structured/інші варіанти, якщо додасте)
    private GeocodeHit parseGeocodeResponse(JsonNode root, String queryDesc) {
        // 1) У Pelias/ORS відповідь містить масив features
        JsonNode features = root.path("features");

        // 2) Якщо features пустий — значить ORS нічого не знайшов по цьому запиту
        if (!features.isArray() || features.isEmpty()) {
            throw new IllegalAddressException("No geocode results for: " + queryDesc);
        }

        // 3) Беремо перший результат (найрелевантніший)
        JsonNode node = features.get(0);
        // 4) properties містить адресні компоненти (street/locality/country/...)
        JsonNode props = node.path("properties");
        // 5) geometry.coordinates = [lon, lat]
        JsonNode coords = node.path("geometry").path("coordinates");

        // 6) Витягуємо довготу (longitude)
        double lon = coords.path(0).asDouble();
        // 7) Витягуємо широту (latitude)
        double lat = coords.path(1).asDouble();

        // Extract structured address components from Pelias response
        // Pelias returns these in the properties object
        // 8) Витягуємо street (або fallback на name)
        String street = props.path("street").asText(
                props.path("name").asText("")  // fallback to name if street not available
        );

        // 9) Витягуємо locality (або fallback chain: localadmin -> county)
        String locality = props.path("locality").asText(
                props.path("localadmin").asText(
                        props.path("county").asText("")  // fallback chain
                )
        );

        // 10) Витягуємо країну
        String country = props.path("country").asText("");

        // Optional: Pelias global id (unique & stable identifier)
        // 11) Додатково: gid — глобальний ідентифікатор Pelias (може бути корисний для стабільної ідентифікації)
        String gid = props.path("gid").asText("");

        // 12) Повертаємо зібраний результат
        return new GeocodeHit(lon, lat, street, locality, country, gid);
    }

    // Directions: рахуємо відстань і час між двома точками, використовуючи профіль ORS
    public org.example.touristrouteplanner.dtos.records.Leg directions(String profile, double lonA, double latA, double lonB, double latB) {
        // 1) Готуємо payload у форматі ORS: coordinates = [[lonA,latA],[lonB,latB]]
        var payload = Map.of("coordinates", List.of(List.of(lonA, latA), List.of(lonB, latB)));

        JsonNode root = getWebClient().post()
                // 2) POST на /v2/directions/{profile}
                .uri("/v2/directions/" + profile)
                // Вказуємо, що відправляємо JSON
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                // 3) Якщо ORS повернув помилку — формуємо виняток з body
                .onStatus(status -> status.isError(), resp ->
                        resp.bodyToMono(String.class)
                                .map(body -> new WebClientResponseException(
                                        "ORS directions failed: " + body,
                                        resp.statusCode().value(),
                                        resp.statusCode().toString(),
                                        null, null, null)))
                .bodyToMono(JsonNode.class)
                .block();

        // 4) Витягуємо summary (distance/duration) з першого маршруту у відповіді
        JsonNode summary = root.path("routes").get(0).path("summary");
        // 5) Відстань у метрах
        int distanceMeters = (int) summary.path("distance").asDouble();
        // 6) Тривалість у секундах
        int durationSeconds = (int) summary.path("duration").asDouble();

        // 7) Повертаємо наш DTO Leg з відстанню/часом
        return new Leg(distanceMeters, durationSeconds);
    }

    // Matrix: рахуємо матрицю відстаней/часу між усіма переданими точками
    public OrsMatrix matrix(
            String profile,
            List<double[]> lonLatPairs
    ) {
        var payload = Map.of(
                // locations — список точок, для яких будується матриця
                "locations", lonLatPairs,
                // metrics — просимо ORS повернути і distance, і duration
                "metrics", List.of("distance", "duration"),
                // units — одиниці для distance (метри)
                "units", "m"
        );

        JsonNode root = getWebClient().post()
                // POST на /v2/matrix/{profile}
                .uri("/v2/matrix/" + profile)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();

        // n = кількість точок (розмір матриці n x n)
        int n = root.path("distances").size();

        // 1) Масив для distance (метри)
        int[][] dist = new int[n][n];
        // 2) Масив для duration (секунди)
        int[][] dur = new int[n][n];

        // 3) Проходимось по рядках матриці і копіюємо значення з JSON у int[][]
        for (int i = 0; i < n; i++) {
            JsonNode dRow = root.path("distances").get(i);
            JsonNode tRow = root.path("durations").get(i);
            for (int j = 0; j < n; j++) {
                dist[i][j] = dRow.get(j).asInt();
                dur[i][j] = tRow.get(j).asInt();
            }
        }

        // 4) Повертаємо DTO з двома матрицями: distances та durations
        return new OrsMatrix(dist, dur);
    }
}