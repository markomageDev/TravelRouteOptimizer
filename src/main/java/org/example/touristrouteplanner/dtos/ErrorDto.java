package org.example.touristrouteplanner.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class ErrorDto {
    private Map<String, String> errors = new HashMap<>();
}
