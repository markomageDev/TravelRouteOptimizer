package org.example.touristrouteplanner.datastructures.dto;

public record OrsMatrix(
        int[][] distances,
        int[][] durations
) {}