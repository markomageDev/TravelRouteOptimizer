package org.example.touristrouteplanner.services;

import org.example.touristrouteplanner.client.MakcorpsClient;
import org.example.touristrouteplanner.dtos.HotelDto;
import org.example.touristrouteplanner.dtos.HotelsResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HotelServiceTest {

    @Mock
    private MakcorpsClient makcorpsClient;

    @InjectMocks
    private HotelService hotelService;

    private List<HotelDto> hotelList;
    private HotelsResponseDto hotelsResponse;

    @BeforeEach
    void setUp() {
        hotelList = Arrays.asList(
                new HotelDto(){{setName("Hotel One");}},
                new HotelDto(){{setName("Hotel Two");}},
                new HotelDto(){{setName("Hotel Three");}},
                new HotelDto(){{setName("Hotel Four");}}
        );

        hotelsResponse = new HotelsResponseDto();
        hotelsResponse.setData(hotelList);
    }

    @Test
    void testSearchHotelsInCitySuccessfully() {
        // Arrange
        when(makcorpsClient.searchHotels("Paris", 3))
                .thenReturn(hotelsResponse);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("Paris");

        // Assert
        assertNotNull(result);
        assertEquals(3, result.size());  // Should be limited to 3
        verify(makcorpsClient, times(1)).searchHotels("Paris", 3);
    }

    @Test
    void testSearchHotelsInCityWithLessThanThreeResults() {
        // Arrange
        HotelsResponseDto smallResponse = new HotelsResponseDto();
        smallResponse.setData(Arrays.asList(
                new HotelDto(){{setName("Hotel One");}},
                new HotelDto(){{setName("Hotel Two");}}
        ));
        when(makcorpsClient.searchHotels("SmallCity", 3))
                .thenReturn(smallResponse);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("SmallCity");

        // Assert
        assertNotNull(result);
        assertEquals(2, result.size());  // Should return only 2 hotels
        verify(makcorpsClient, times(1)).searchHotels("SmallCity", 3);
    }

    @Test
    void testSearchHotelsInCityWithEmptyResponse() {
        // Arrange
        HotelsResponseDto emptyResponse = new HotelsResponseDto();
        emptyResponse.setData(List.of());
        when(makcorpsClient.searchHotels("NoHotels", 3))
                .thenReturn(emptyResponse);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("NoHotels");

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(makcorpsClient, times(1)).searchHotels("NoHotels", 3);
    }

    @Test
    void testSearchHotelsInCityWithNullData() {
        // Arrange
        HotelsResponseDto nullResponse = new HotelsResponseDto();
        nullResponse.setData(null);
        when(makcorpsClient.searchHotels("NullCity", 3))
                .thenReturn(nullResponse);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("NullCity");

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(makcorpsClient, times(1)).searchHotels("NullCity", 3);
    }

    @Test
    void testSearchHotelsInCityWithExceptionHandling() {
        // Arrange
        when(makcorpsClient.searchHotels("BadCity", 3))
                .thenThrow(new RuntimeException("API Error"));

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("BadCity");

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());  // Should return empty list instead of throwing exception
        verify(makcorpsClient, times(1)).searchHotels("BadCity", 3);
    }

    @Test
    void testSearchHotelsWithCustomLimit() {
        // Arrange
        HotelsResponseDto manyHotels = new HotelsResponseDto();
        manyHotels.setData(Arrays.asList(
                new HotelDto(){{setName("Hotel 1");}},
                new HotelDto(){{setName("Hotel 2");}},
                new HotelDto(){{setName("Hotel 3");}},
                new HotelDto(){{setName("Hotel 4");}},
                new HotelDto(){{setName("Hotel 5");}}
        ));
        when(makcorpsClient.searchHotels("Paris", 5))
                .thenReturn(manyHotels);

        // Act
        List<HotelDto> result = hotelService.searchHotels("Paris", 5);

        // Assert
        assertNotNull(result);
        assertEquals(5, result.size());
        verify(makcorpsClient, times(1)).searchHotels("Paris", 5);
    }

    // ============================================
    // НОВІ ТЕСТИ: Control Flow + Data Flow + Mutation
    // ============================================

    /**
     * ЦИКЛ 1: Граничне покриття циклу stream().limit()
     * 0 готелів -> limit(3) -> 0 результатів
     */
    @Test
    void testSearchHotelsInCityBoundaryZero() {
        // Arrange
        HotelsResponseDto emptyResponse = new HotelsResponseDto();
        emptyResponse.setData(List.of());
        when(makcorpsClient.searchHotels("EmptyCity", 3))
                .thenReturn(emptyResponse);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("EmptyCity");

        // Assert
        assertNotNull(result);
        assertEquals(0, result.size());
        assertTrue(result.isEmpty());
    }

    /**
     * ЦИКЛ 1: Граничне покриття циклу stream().limit()
     * 1 готель -> limit(3) -> 1 результат
     */
    @Test
    void testSearchHotelsInCityBoundaryOne() {
        // Arrange
        HotelsResponseDto singleHotel = new HotelsResponseDto();
        singleHotel.setData(Collections.singletonList(
                new HotelDto(){{setName("Single Hotel");}}
        ));
        when(makcorpsClient.searchHotels("SingleCity", 3))
                .thenReturn(singleHotel);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("SingleCity");

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Single Hotel", result.getFirst().getName());
    }

    /**
     * ЦИКЛ 1: Внутрішнім покриття циклу
     * 3 готелі (exactly limit) -> limit(3) -> 3 результати
     */
    @Test
    void testSearchHotelsInCityBoundaryN() {
        // Arrange
        HotelsResponseDto threeHotels = new HotelsResponseDto();
        threeHotels.setData(Arrays.asList(
                new HotelDto(){{setName("Hotel 1");}},
                new HotelDto(){{setName("Hotel 2");}},
                new HotelDto(){{setName("Hotel 3");}}
        ));
        when(makcorpsClient.searchHotels("Paris", 3))
                .thenReturn(threeHotels);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("Paris");

        // Assert
        assertNotNull(result);
        assertEquals(3, result.size());
        assertEquals("Hotel 1", result.get(0).getName());
        assertEquals("Hotel 2", result.get(1).getName());
        assertEquals("Hotel 3", result.get(2).getName());
    }

    /**
     * ЦИКЛ 1: Більш ніж limit - перевірка що limit() працює
     */
    @Test
    void testSearchHotelsInCityExceedsLimit() {
        // Arrange - 5 готелів, але limit = 3
        HotelsResponseDto manyHotels = new HotelsResponseDto();
        manyHotels.setData(Arrays.asList(
                new HotelDto(){{setName("Hotel 1");}},
                new HotelDto(){{setName("Hotel 2");}},
                new HotelDto(){{setName("Hotel 3");}},
                new HotelDto(){{setName("Hotel 4");}},
                new HotelDto(){{setName("Hotel 5");}}
        ));
        when(makcorpsClient.searchHotels("BigCity", 3))
                .thenReturn(manyHotels);

        // Act - ЦИКЛ бере всі, але limit обмежує до 3
        List<HotelDto> result = hotelService.searchHotelsInCity("BigCity");

        // Assert
        assertNotNull(result);
        assertEquals(3, result.size()); // limit працює
        assertEquals("Hotel 1", result.get(0).getName());
        assertEquals("Hotel 2", result.get(1).getName());
        assertEquals("Hotel 3", result.get(2).getName());
    }

    /**
     * C0 + C1: Альтернатива 1 - response.getData() == null
     */
    @Test
    void testSearchHotelsInCityNullDataAlternative() {
        // Arrange
        HotelsResponseDto nullResponse = new HotelsResponseDto();
        nullResponse.setData(null);
        when(makcorpsClient.searchHotels("NullCity", 3))
                .thenReturn(nullResponse);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("NullCity");

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
        // Тернарний оператор: data != null ? data : List.of()
        verify(makcorpsClient, times(1)).searchHotels("NullCity", 3);
    }

    /**
     * C0 + C1: Альтернатива 2 - response.getData() != null
     */
    @Test
    void testSearchHotelsInCityValidDataAlternative() {
        // Arrange
        HotelsResponseDto validResponse = new HotelsResponseDto();
        validResponse.setData(List.of(
                new HotelDto() {{
                    setName("Hotel Valid 1");
                }}
        ));
        when(makcorpsClient.searchHotels("ValidCity", 3))
                .thenReturn(validResponse);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("ValidCity");

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Hotel Valid 1", result.getFirst().getName());
    }

    /**
     * C0 + C1: Альтернатива 3 - Exception в try-catch
     */
    @Test
    void testSearchHotelsInCityExceptionHandling() {
        // Arrange
        when(makcorpsClient.searchHotels("ErrorCity", 3))
                .thenThrow(new RuntimeException("API Error"));

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("ErrorCity");

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty()); // catch повертає пустий список
    }

    /**
     * C0 + C1: Різні типи винятків в catch блоці
     */
    @Test
    void testSearchHotelsInCityDifferentExceptions() {
        // Arrange
        when(makcorpsClient.searchHotels("NetworkError", 3))
                .thenThrow(new IllegalArgumentException("Bad request"));

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("NetworkError");

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    /**
     * Data Flow: All-defs для змінної 'response'
     */
    @Test
    void testDataFlowResponseDefinition() {
        // Arrange
        HotelsResponseDto response = new HotelsResponseDto();
        response.setData(List.of(
                new HotelDto() {{
                    setName("Hotel A");
                }}
        ));
        when(makcorpsClient.searchHotels("CityA", 3))
                .thenReturn(response);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("CityA");

        // Assert - перевіряємо що response була визначена й використана
        assertNotNull(result);
        verify(makcorpsClient, times(1)).searchHotels("CityA", 3);
    }

    /**
     * Data Flow: All-uses для змінної 'hotels'
     */
    @Test
    void testDataFlowHotelsUses() {
        // Arrange - список готелів для перевірки у всіх його використаннях
        HotelsResponseDto response = new HotelsResponseDto();
        List<HotelDto> hotelList = Arrays.asList(
                new HotelDto(){{setName("Hotel X");}},
                new HotelDto(){{setName("Hotel Y");}},
                new HotelDto(){{setName("Hotel Z");}}
        );
        response.setData(hotelList);
        when(makcorpsClient.searchHotels("CityXYZ", 3))
                .thenReturn(response);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("CityXYZ");

        // Assert - 'hotels' використовується у stream().limit().collect()
        assertNotNull(result);
        assertEquals(3, result.size());
        assertEquals("Hotel X", result.getFirst().getName());
    }

    /**
     * Data Flow: All-du-paths для змінної 'hotels'
     * Def(hotels) у response.getData()
     * Use(hotels) у stream()
     */
    @Test
    void testDataFlowHotelsDUPath() {
        // Arrange
        HotelsResponseDto response = new HotelsResponseDto();
        response.setData(Arrays.asList(
                new HotelDto(){{setName("H1");}},
                new HotelDto(){{setName("H2");}}
        ));
        when(makcorpsClient.searchHotels("DUPath", 3))
                .thenReturn(response);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("DUPath");

        // Assert - шлях від def до use пройшов успішно
        assertNotNull(result);
        assertEquals(2, result.size());
    }

    /**
     * Мутаційне тестування: До гіллання
     * Мутуємо `response.getData() != null` на `response.getData() == null`
     */
    @Test
    void testMutationNullCheck() {
        // Arrange
        HotelsResponseDto response = new HotelsResponseDto();
        response.setData(null);
        when(makcorpsClient.searchHotels("Mutation1", 3))
                .thenReturn(response);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("Mutation1");

        // Assert - якщо мутант інвертує умову, результат буде помилковим
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    /**
     * Мутаційне тестування: В гіллани обробки
     * Мутуємо limit(3) на limit(2)
     */
    @Test
    void testMutationLimitValue() {
        // Arrange
        HotelsResponseDto response = new HotelsResponseDto();
        response.setData(Arrays.asList(
                new HotelDto(){{setName("H1");}},
                new HotelDto(){{setName("H2");}},
                new HotelDto(){{setName("H3");}}
        ));
        when(makcorpsClient.searchHotels("MutationLimit", 3))
                .thenReturn(response);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("MutationLimit");

        // Assert - якщо мутант змінить limit на 2, розмір буде 2
        assertNotNull(result);
        assertEquals(3, result.size());
    }

    /**
     * Мутаційне тестування: До циклу (HOTELS_PER_CITY константа)
     */
    @Test
    void testMutationConstantInitialization() {
        // Arrange - константа HOTELS_PER_CITY = 3
        HotelsResponseDto response = new HotelsResponseDto();
        response.setData(Arrays.asList(
                new HotelDto(){{setName("H1");}},
                new HotelDto(){{setName("H2");}},
                new HotelDto(){{setName("H3");}},
                new HotelDto(){{setName("H4");}}
        ));
        when(makcorpsClient.searchHotels("ConstTest", 3))
                .thenReturn(response);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("ConstTest");

        // Assert - якщо мутант змінить 3 на 4, вернеться 4 готелі
        assertNotNull(result);
        assertEquals(3, result.size()); // не 4
    }

    /**
     * Мутаційне тестування: В тілі циклу stream
     */
    @Test
    void testMutationStreamOperation() {
        // Arrange
        HotelsResponseDto response = new HotelsResponseDto();
        List<HotelDto> hotels = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            HotelDto hotel = new HotelDto();
            hotel.setName("Hotel " + i);
            hotels.add(hotel);
        }
        response.setData(hotels);
        when(makcorpsClient.searchHotels("StreamOp", 3))
                .thenReturn(response);

        // Act
        List<HotelDto> result = hotelService.searchHotelsInCity("StreamOp");

        // Assert - якщо мутант видалить collect(), результат буде Stream
        assertNotNull(result);
        assertTrue(true);
        assertEquals(3, result.size());
    }
}
