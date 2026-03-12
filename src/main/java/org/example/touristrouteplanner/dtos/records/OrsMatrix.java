package org.example.touristrouteplanner.dtos.records;

public record OrsMatrix(
        int[][] distances,
        int[][] durations
) {}