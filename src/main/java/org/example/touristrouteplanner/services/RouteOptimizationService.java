package org.example.touristrouteplanner.services;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.example.touristrouteplanner.client.OpenRouteServiceClient;
import org.example.touristrouteplanner.exceptions.*;
import org.example.touristrouteplanner.models.*;
import org.example.touristrouteplanner.repositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class RouteOptimizationService {

    private final OpenRouteServiceClient ors;
    private final LocationRepository locationRepository;
    private final PathsSegmentRepository pathsSegmentRepository;
    private final PathsRepository pathsRepository;

    @Transactional
    public Path createOptimizedPath(
            LocationSet locationSet
    ) {
        var locationIds = locationSet.getLocationIds();
        var mode = locationSet.getTravelMode();
        var name = locationSet.getName();
        var user = locationSet.getUser();

        if (locationIds == null || locationIds.size() < 2) {
            throw new EntityNotFoundException("at least two locations required");
        }
        
        var locations = locationRepository.findAllById(locationIds);
        locations.sort(Comparator.comparingInt(l -> locationIds.indexOf(l.getId())));
        if (locations.size() != locationIds.size()) {
            throw new EntityNotFoundException("some locations not found");
        }
        
        List<double[]> coords = new ArrayList<>(locations.size());
        for (Location l : locations) 
            coords.add(new double[]{
                    l.getLongitude().doubleValue(), l.getLatitude().doubleValue()
            });

        var profile = OpenRouteServiceClient.toOrsProfile(mode);
        var matrix = ors.matrix(profile, coords);

        int[][] distances = matrix.distances();
        int[][] durations = matrix.durations();

        int[] bestOrder = getBestOrder(durations);

        List<Integer> segIds = new ArrayList<>();
        long totalDist = 0;
        long totalDur = 0;

        for (int k = 0; k < bestOrder.length - 1; k++) {
            int a = bestOrder[k], b = bestOrder[k + 1];
            Location from = locations.get(a);
            Location to = locations.get(b);

            int d = distances[a][b];
            int t = durations[a][b];

            PathsSegment seg = pathsSegmentRepository
                    .findByStartLocationIdAndEndLocationIdAndTravelMode(from.getId(), to.getId(), mode)
                    .orElseGet(() -> pathsSegmentRepository.save(
                            PathsSegment.builder()
                                    .startLocation(from)
                                    .endLocation(to)
                                    .travelMode(mode)
                                    .distanceMeters(d)
                                    .durationSeconds(t)
                                    .build()
                    ));

            segIds.add(seg.getId());
            totalDist += seg.getDistanceMeters();
            totalDur += seg.getDurationSeconds();
        }

        Optional<Path> existingPath = pathsRepository.findByUserAndName(user, name);

        if(existingPath.isPresent()) {
            pathsSegmentRepository.deleteAllById(existingPath.get().getOrderPathSegIds());
            pathsRepository.delete(existingPath.get());
        }

        var path = new Path(null, user, name, locationSet.getId(), mode, false, segIds,
                    totalDist > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) totalDist,
                    totalDur > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) totalDur
            );

        return pathsRepository.save(path);
    }

    private int[] getBestOrder(
            int[][] durations
    ) {
        int n = durations.length;

        if (n == 0) {
            throw new IllegalStateException("no duration matrix returned");
        }

        int[] bestOrder = nearestNeighbor(durations, 0);
        long bestCost = 0;
        for (int i = 0; i < n - 1; i++) bestCost += durations[bestOrder[i]][bestOrder[i + 1]];
        for (int start = 1; start < n; start++)
        {
            int[] order = nearestNeighbor(durations, start);
            long total = 0;
            for (int i = 0; i < n - 1; i++) total += durations[order[i]][order[i + 1]];
            if (total < bestCost) { bestCost = total; bestOrder = order; }
        }
        return bestOrder;
    }

    private int[] nearestNeighbor(
            int[][] c,
            int start
    ) {
        int n = c.length;
        boolean[] used = new boolean[n];
        int[] order = new int[n];
        int cur = start;
        used[cur] = true;
        order[0] = cur;

        for (int k = 1; k < n; k++)
        {
            int best = -1, bestC = Integer.MAX_VALUE;
            for (int j = 0; j < n; j++)
            {
                if (!used[j] && j != cur) {
                    int v = c[cur][j];
                    if (v < bestC) { bestC = v; best = j; }
                }
            }
            cur = best;
            used[cur] = true;
            order[k] = cur;
        }

        return order;
    }
}