package com.logistics.routeiq.dispatch.service;

import java.util.*;

/**
 * Pure geographical & optimization algorithms for Member 3:
 * - Haversine great-circle distance (explicitly straight-line, not road network distance)
 * - DBSCAN clustering over Haversine distance
 * - Nearest Neighbor + 2-opt TSP route sequence optimization
 */
public final class GeoUtils {

	private static final double EARTH_RADIUS_KM = 6371.0;

	private GeoUtils() {}

	public record GeoPoint(Long id, double lat, double lon) {}

	public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
		double dLat = Math.toRadians(lat2 - lat1);
		double dLon = Math.toRadians(lon2 - lon1);
		double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
				+ Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
				* Math.sin(dLon / 2) * Math.sin(dLon / 2);
		double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
		return EARTH_RADIUS_KM * c;
	}

	/**
	 * Groups geo points into clusters using DBSCAN with Haversine epsilon (km).
	 * Points not reaching minPts remain in singletons if minPts <= 1, or grouped with nearest noise cluster.
	 */
	public static List<List<GeoPoint>> dbscan(List<GeoPoint> points, double epsKm, int minPts) {
		int n = points.size();
		if (n == 0) return List.of();
		int[] labels = new int[n]; // 0 = unvisited, -1 = noise, >0 = clusterId
		int clusterId = 0;

		for (int i = 0; i < n; i++) {
			if (labels[i] != 0) continue;
			List<Integer> neighbors = regionQuery(points, i, epsKm);
			if (neighbors.size() < minPts) {
				labels[i] = -1;
				continue;
			}
			clusterId++;
			labels[i] = clusterId;
			Queue<Integer> queue = new ArrayDeque<>(neighbors);
			while (!queue.isEmpty()) {
				int q = queue.poll();
				if (labels[q] == -1) {
					labels[q] = clusterId;
				}
				if (labels[q] != 0) continue;
				labels[q] = clusterId;
				List<Integer> qNeighbors = regionQuery(points, q, epsKm);
				if (qNeighbors.size() >= minPts) {
					queue.addAll(qNeighbors);
				}
			}
		}

		Map<Integer, List<GeoPoint>> grouped = new LinkedHashMap<>();
		for (int i = 0; i < n; i++) {
			int lbl = labels[i];
			if (lbl <= 0) {
				clusterId++;
				lbl = clusterId;
			}
			grouped.computeIfAbsent(lbl, k -> new ArrayList<>()).add(points.get(i));
		}
		return new ArrayList<>(grouped.values());
	}

	private static List<Integer> regionQuery(List<GeoPoint> points, int idx, double epsKm) {
		GeoPoint origin = points.get(idx);
		List<Integer> result = new ArrayList<>();
		for (int i = 0; i < points.size(); i++) {
			GeoPoint candidate = points.get(i);
			if (haversineKm(origin.lat(), origin.lon(), candidate.lat(), candidate.lon()) <= epsKm) {
				result.add(i);
			}
		}
		return result;
	}

	/**
	 * Optimizes stop visiting sequence from (startLat, startLon) using Nearest Neighbor followed by 2-opt.
	 */
	public static List<GeoPoint> optimizeNearestNeighborAnd2Opt(double startLat, double startLon, List<GeoPoint> stops) {
		if (stops.size() <= 1) return new ArrayList<>(stops);

		// 1. Nearest Neighbor construction
		List<GeoPoint> remaining = new ArrayList<>(stops);
		List<GeoPoint> route = new ArrayList<>(stops.size());
		double curLat = startLat;
		double curLon = startLon;
		while (!remaining.isEmpty()) {
			int bestIdx = 0;
			double bestDist = Double.MAX_VALUE;
			for (int i = 0; i < remaining.size(); i++) {
				GeoPoint p = remaining.get(i);
				double d = haversineKm(curLat, curLon, p.lat(), p.lon());
				if (d < bestDist) {
					bestDist = d;
					bestIdx = i;
				}
			}
			GeoPoint chosen = remaining.remove(bestIdx);
			route.add(chosen);
			curLat = chosen.lat();
			curLon = chosen.lon();
		}

		// 2. 2-Opt local search improvement
		boolean improved = true;
		int iterations = 0;
		while (improved && iterations < 200) {
			improved = false;
			iterations++;
			for (int i = 0; i < route.size() - 1; i++) {
				for (int j = i + 1; j < route.size(); j++) {
					double before = segmentCost(startLat, startLon, route, i, j);
					Collections.reverse(route.subList(i, j + 1));
					double after = segmentCost(startLat, startLon, route, i, j);
					if (after + 1e-6 < before) {
						improved = true;
					} else {
						Collections.reverse(route.subList(i, j + 1));
					}
				}
			}
		}
		return route;
	}

	private static double segmentCost(double startLat, double startLon, List<GeoPoint> route, int i, int j) {
		double prevLat = i == 0 ? startLat : route.get(i - 1).lat();
		double prevLon = i == 0 ? startLon : route.get(i - 1).lon();
		double cost = haversineKm(prevLat, prevLon, route.get(i).lat(), route.get(i).lon());
		for (int k = i; k < j; k++) {
			cost += haversineKm(route.get(k).lat(), route.get(k).lon(), route.get(k + 1).lat(), route.get(k + 1).lon());
		}
		if (j + 1 < route.size()) {
			cost += haversineKm(route.get(j).lat(), route.get(j).lon(), route.get(j + 1).lat(), route.get(j + 1).lon());
		}
		return cost;
	}

	public static double totalRouteDistanceKm(double startLat, double startLon, List<GeoPoint> route) {
		if (route.isEmpty()) return 0.0;
		double total = haversineKm(startLat, startLon, route.get(0).lat(), route.get(0).lon());
		for (int i = 0; i < route.size() - 1; i++) {
			total += haversineKm(route.get(i).lat(), route.get(i).lon(), route.get(i + 1).lat(), route.get(i + 1).lon());
		}
		return Math.round(total * 100.0) / 100.0;
	}
}
