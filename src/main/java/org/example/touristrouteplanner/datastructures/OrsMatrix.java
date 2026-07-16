package org.example.touristrouteplanner.datastructures;

public record OrsMatrix(
        int[][] distances,
        int[][] durations
) {}