package org.example.touristrouteplanner.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CityHotelsDto {
    private String city;
    private String country;
    private List<HotelDto> hotels;
}

