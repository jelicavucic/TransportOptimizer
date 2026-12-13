package services;

import model.*;
import utils.RouteUtils;

import java.time.Duration;
import java.time.LocalTime;
import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;

/**
 * Pronalazak optimalnih ruta kroz mrežu stanica.
 */
public class RouteFinder {

    private final TransportNetwork net;

    public RouteFinder(TransportNetwork net) {
        this.net = net;
    }

    /**
     * Najbolja ruta između dva grada prema kriterijumu.
     */
    public Optional<Route> bestRouteBetweenCities(City startCity, City goalCity, OptimizationCriteria crit) {
        List<Station> starts = net.getStationsInCity(startCity);
        List<Station> goals = net.getStationsInCity(goalCity);

        Route best = null;
        int bestScore = Integer.MAX_VALUE;

        for (Station s : starts) {
            for (Station g : goals) {
                Optional<Route> r = bestRouteBetweenStations(s.getId(), g.getId(), crit);
                if (r.isPresent()) {
                    int score = RouteUtils.calculateScore(r.get(), crit);
                    if (score < bestScore) {
                        best = r.get();
                        bestScore = score;
                    }
                }
            }
        }
        return Optional.ofNullable(best);
    }

    /**
     * Overload: gradovi po ID-ju.
     */
    public Optional<Route> bestRouteBetweenCities(String startCityId, String goalCityId, OptimizationCriteria crit) {
        City startCity = net.getCityById(startCityId);
        City goalCity = net.getCityById(goalCityId);
        if (startCity == null || goalCity == null) return Optional.empty();
        return bestRouteBetweenCities(startCity, goalCity, crit);
    }

    /**
     * Najbolja ruta između dvije stanice prema kriterijumu.
     */
    public Optional<Route> bestRouteBetweenStations(String startStationId, String goalStationId, OptimizationCriteria crit) {
        Map<String, String> prevStation = new HashMap<>();
        Map<String, Departure> prevEdge = new HashMap<>();
        Map<String, Integer> dist = new HashMap<>();

        dijkstra(
                startStationId,
                goalStationId,
                (ToIntFunction<Departure>) e -> RouteUtils.edgeWeight(e, crit),
                (a, b) -> false,
                prevStation, prevEdge, dist
        );

        if (!startStationId.equals(goalStationId) && prevStation.get(goalStationId) == null) {
            return Optional.empty();
        }
        Route route = reconstructRoute(startStationId, goalStationId, prevStation, prevEdge);
        return Optional.ofNullable(route);
    }

    /**
     * Kombinuje različite stanice i bannovanje ivica za pronalaženje alternativa.
     */
    public List<Route> topKRoutesBetweenCities(City startCity, City goalCity, OptimizationCriteria crit, int k) {
        List<Route> results = new ArrayList<>();
        Set<String> seenSignatures = new HashSet<>();

        System.out.println("=== TOP K RUTA DEBUG ===");
        System.out.println("Traži " + k + " ruta između " + startCity.getId() + " i " + goalCity.getId());

        Optional<Route> first = bestRouteBetweenCities(startCity, goalCity, crit);
        if (first.isEmpty()) {
            System.out.println("Nema osnovne rute");
            return results;
        }

        results.add(first.get());
        seenSignatures.add(RouteUtils.getRouteSignature(first.get()));
        System.out.println("Najbolja ruta dodana: " + RouteUtils.getRouteSignature(first.get()));

        List<RouteSegment> segments = first.get().getSegments();
        System.out.println("Pokušava da generiše alternative banovanjem " + segments.size() + " ivica");

        for (int i = 0; i < segments.size() && results.size() < k; i++) {
            String bannedFrom = segments.get(i).getFromStation().getId();
            String bannedTo = segments.get(i).getToStation().getId();

            System.out.println("Banovanje ivice: " + bannedFrom + " -> " + bannedTo);

            Optional<Route> alt = bestRouteWithSkip(startCity, goalCity, crit,
                    (from, to) -> from.equals(bannedFrom) && to.equals(bannedTo));

            if (alt.isPresent()) {
                String sig = RouteUtils.getRouteSignature(alt.get());
                if (seenSignatures.add(sig)) {
                    results.add(alt.get());
                    System.out.println("Nova alternativna ruta pronađena: " + sig);
                    System.out.println("  Skor: " + RouteUtils.calculateScore(alt.get(), crit));
                } else {
                    System.out.println("Ruta već postoji: " + sig);
                }
            } else {
                System.out.println("Nema alternative sa banovanom ivicom " + bannedFrom + " -> " + bannedTo);
            }
        }

        if (results.size() < k) {
            System.out.println("Nedovoljno ruta (" + results.size() + "/" + k + "), pokušavam sa različitim stanicama");

            List<Station> starts = net.getStationsInCity(startCity);
            List<Station> goals = net.getStationsInCity(goalCity);

            System.out.println("Stanice u početnom gradu: " + starts.size());
            System.out.println("Stanice u odredišnom gradu: " + goals.size());

            for (Station s : starts) {
                for (Station g : goals) {
                    if (results.size() >= k) break;

                    Optional<Route> route = bestRouteBetweenStations(s.getId(), g.getId(), crit);
                    if (route.isPresent()) {
                        String sig = RouteUtils.getRouteSignature(route.get());
                        if (seenSignatures.add(sig)) {
                            results.add(route.get());
                            System.out.println("Alternativna ruta kroz stanice: " + s.getId() + " -> " + g.getId());
                            System.out.println("  Potpis: " + sig);
                        }
                    }
                }
                if (results.size() >= k) break;
            }
        }

        if (results.size() < k) {
            System.out.println("I dalje nedovoljno ruta, pokušavam sa različitim težinskim funkcijama");

            OptimizationCriteria[] allCriteria = OptimizationCriteria.values();

            for (OptimizationCriteria altCrit : allCriteria) {
                if (results.size() >= k) break;
                if (altCrit == crit) continue; // Preskoči originalni kriterijum

                Optional<Route> altRoute = bestRouteBetweenCities(startCity, goalCity, altCrit);
                if (altRoute.isPresent()) {
                    String sig = RouteUtils.getRouteSignature(altRoute.get());
                    if (seenSignatures.add(sig)) {
                        results.add(altRoute.get());
                        System.out.println("Ruta sa alternativnim kriterijumom " + altCrit + ": " + sig);
                    }
                }
            }
        }

        // Korak 5: Sortiraj rezultate po originalnom kriterijumu
        results.sort(Comparator.comparingInt(r -> RouteUtils.calculateScore(r, crit)));

        System.out.println("=== FINALNI REZULTAT ===");
        System.out.println("Pronađeno " + results.size() + " od " + k + " traženih ruta");
        for (int i = 0; i < results.size(); i++) {
            Route r = results.get(i);
            System.out.println("Ruta " + (i+1) + ": skor=" + RouteUtils.calculateScore(r, crit) +
                    ", segmenti=" + r.getSegments().size() +
                    ", potpis=" + RouteUtils.getRouteSignature(r));
        }

        return results;
    }

    /**
     * Overload Top-K po ID-jevima gradova.
     */
    public List<Route> topKRoutesBetweenCities(String startCityId, String goalCityId, OptimizationCriteria crit, int k) {
        City start = net.getCityById(startCityId);
        City goal = net.getCityById(goalCityId);
        if (start == null || goal == null) return List.of();
        return topKRoutesBetweenCities(start, goal, crit, k);
    }

    /**
     * Dijkstra algoritam sa podrškom za preskakanje ivica.
     */
    private void dijkstra(
            String startStationId,
            String goalStationId,
            ToIntFunction<Departure> weightFn,
            BiPredicate<String, String> skipEdge,
            Map<String, String> prevStation,
            Map<String, Departure> prevEdge,
            Map<String, Integer> dist
    ) {
        for (Map.Entry<String, List<Departure>> e : net.getAdjacencyByStationId().entrySet()) {
            dist.put(e.getKey(), Integer.MAX_VALUE);
        }
        dist.put(startStationId, 0);

        PriorityQueue<String> pq = new PriorityQueue<>(Comparator.comparingInt(dist::get));
        pq.add(startStationId);

        while (!pq.isEmpty()) {
            String u = pq.poll();
            if (u.equals(goalStationId)) break;

            Station uStation = net.getStationById(u);
            if (uStation == null) continue;

            for (Departure edge : net.getDeparturesFrom(uStation)) {
                String v = edge.getTo().getId();

                if (skipEdge != null && skipEdge.test(u, v)) continue;

                int du = dist.getOrDefault(u, Integer.MAX_VALUE);
                if (du == Integer.MAX_VALUE) continue;

                int w = weightFn.applyAsInt(edge);
                int alt = du + w;

                int dv = dist.getOrDefault(v, Integer.MAX_VALUE);
                if (alt < dv) {
                    dist.put(v, alt);
                    prevStation.put(v, u);
                    prevEdge.put(v, edge);

                    pq.remove(v);
                    pq.add(v);
                }
            }
        }
    }

    private Optional<Route> bestRouteWithSkip(City startCity, City goalCity, OptimizationCriteria crit, BiPredicate<String, String> skipEdge) {
        List<Station> starts = net.getStationsInCity(startCity);
        List<Station> goals = net.getStationsInCity(goalCity);

        Route best = null;
        int bestScore = Integer.MAX_VALUE;

        for (Station s : starts) {
            for (Station g : goals) {
                Map<String, String> prevStation = new HashMap<>();
                Map<String, Departure> prevEdge = new HashMap<>();
                Map<String, Integer> dist = new HashMap<>();

                dijkstra(
                        s.getId(), g.getId(),
                        (ToIntFunction<Departure>) e -> RouteUtils.edgeWeight(e, crit),
                        skipEdge,
                        prevStation, prevEdge, dist
                );

                if (!s.getId().equals(g.getId()) && prevStation.get(g.getId()) == null) {
                    continue;
                }
                Route r = reconstructRoute(s.getId(), g.getId(), prevStation, prevEdge);
                if (r != null) {
                    int score = RouteUtils.calculateScore(r, crit);
                    if (score < bestScore) {
                        best = r;
                        bestScore = score;
                    }
                }
            }
        }
        return Optional.ofNullable(best);
    }

    private Route reconstructRoute(String startStationId, String goalStationId, Map<String, String> prevStation, Map<String, Departure> prevEdge) {
        Station startStation = net.getStationById(startStationId);
        Station goalStation = net.getStationById(goalStationId);
        if (startStation == null || goalStation == null) return null;

        City startCity = startStation.getCity();
        City goalCity = goalStation.getCity();

        List<Departure> edges = new ArrayList<>();
        String cur = goalStationId;
        while (!cur.equals(startStationId)) {
            Departure e = prevEdge.get(cur);
            if (e == null) break;
            edges.add(e);
            cur = prevStation.get(cur);
            if (cur == null) break;
        }
        Collections.reverse(edges);

        if (edges.isEmpty() && !startStationId.equals(goalStationId)) {
            return null; // Nema putanje
        }

        Route route = new Route(startCity, goalCity);

        LocalTime arrivalPrev = null;
        for (int i = 0; i < edges.size(); i++) {
            Departure e = edges.get(i);

            int wait = 0;
            if (arrivalPrev != null) {
                LocalTime depTime = e.getDepartureTime();
                long diff = Duration.between(arrivalPrev, depTime).toMinutes();
                if (diff < 0) diff += 24 * 60;
                wait = (int) Math.max(diff, 0);
                wait = Math.max(wait, e.getMinTransferTime());
            }

            route.addSegment(new RouteSegment(e, wait));
            LocalTime segArrival = e.getDepartureTime().plusMinutes(e.getDuration());
            arrivalPrev = segArrival;
        }

        return route;
    }
}