package org.example.touristrouteplanner.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HotelDto {
    private String name;
    private String city;
    private String country;
    private String hotelId;
}
