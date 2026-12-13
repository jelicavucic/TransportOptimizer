package model;

import java.util.*;

public class TransportNetwork {
    private City[][] countryMap;
    private List<Station> stations;
    private List<Departure> departures;

    // Mape za brzo pronalaženje
    private final Map<String, City> citiesById = new HashMap<>();
    private final Map<String, Station> stationsById = new HashMap<>(); // cvorovi grafa
    private final Map<Station, List<Departure>> departuresByStation = new HashMap<>(); // ivice grafa

    public TransportNetwork(City[][] countryMap, List<Station> stations, List<Departure> departures) {
        this.countryMap = countryMap;
        this.stations = stations;
        this.departures = departures;

        for (City[] row : countryMap) {
            for (City city : row) {
                citiesById.put(city.getId(), city);
            }
        }

        for (Station station : stations) {
            stationsById.put(station.getId(), station);
        }

        for (Departure departure : departures) {
            departuresByStation.computeIfAbsent(departure.getFrom(), k -> new ArrayList<>()).add(departure);
        }
    }

    public TransportNetwork() {
        this.countryMap = new City[0][0];
        this.stations = new ArrayList<>();
        this.departures = new ArrayList<>();
    }

    public void addCity(City city) {
        citiesById.put(city.getId(), city);
    }

    public void addStation(Station station) {
        stations.add(station);
        stationsById.put(station.getId(), station);
    }

    public void addDeparture(Departure departure) {
        departures.add(departure);
        departuresByStation.computeIfAbsent(departure.getFrom(), k -> new ArrayList<>()).add(departure);
    }

    public City[][] getCountryMap(){
        return countryMap;
    }
    public List<Station> getStations() {
        return stations;
    }

    public List<Departure> getDepartures() {
        return departures;
    }
    public City getCityById(String cityId) {
        return citiesById.get(cityId);
    }

    public Station getStationById(String stationId) {
        return stationsById.get(stationId);
    }

    public List<Departure> getDeparturesFrom(Station station) {
        return departuresByStation.getOrDefault(station, new ArrayList<>());
    }

    public List<Station> getStationsInCity(City city) {
        List<Station> result = new ArrayList<>();
        for (Station station : stations) {
            if (station.getCity().equals(city)) {
                result.add(station);
            }
        }
        return result;
    }

    public List<Departure> getDeparturesFromStationId(String stationId) {
        Station station = getStationById(stationId);
        return station != null ? getDeparturesFrom(station) : new ArrayList<>();
    }

    public City getCityForStation(Station station) {
        return station.getCity();
    }

    public List<City> getAllCities() {
        List<City> allCities = new ArrayList<>();
        for (City[] row : countryMap) {
            for (City city : row) {
                if (city != null) {
                    allCities.add(city);
                }
            }
        }
        return allCities;
    }

    public int getTotalStations() {
        return stations.size();
    }

    public int getTotalDepartures() {
        return departures.size();
    }

    public List<City> getMatrixNeighbors(City city) {
        List<City> neighbors = new ArrayList<>();
        int x = city.getX();
        int y = city.getY();

        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] dir : directions) {
            int nx = x + dir[0];
            int ny = y + dir[1];
            if (nx >= 0 && nx < countryMap.length && ny >= 0 && ny < countryMap[0].length) {
                neighbors.add(countryMap[nx][ny]);
            }
        }
        return neighbors;
    }

    public boolean isValidCity(String cityId) {
        return citiesById.containsKey(cityId);
    }

    public boolean isValidStation(String stationId) {
        return stationsById.containsKey(stationId);
    }

    public boolean areCitiesConnected(City city1, City city2) {
        for (Station station : getStationsInCity(city1)) {
            for (Departure departure : getDeparturesFrom(station)) {
                if (departure.getTo().getCity().equals(city2)) {
                    return true;
                }
            }
        }
        return false;
    }

    public Map<String, List<Departure>> getAdjacencyByStationId() {
        Map<String, List<Departure>> adj = new HashMap<>();
        for (Map.Entry<String, Station> e : stationsById.entrySet()) {
            Station s = e.getValue();
            adj.put(e.getKey(), Collections.unmodifiableList(
                    departuresByStation.getOrDefault(s, List.of())
            ));
        }
        return Collections.unmodifiableMap(adj);
    }

    public List<String> getNeighborIds(String stationId) {
        Station s = stationsById.get(stationId);
        if (s == null) return List.of();
        List<Departure> outs = departuresByStation.getOrDefault(s, List.of());
        List<String> ids = new ArrayList<>(outs.size());
        for (Departure d : outs) ids.add(d.getTo().getId());
        return ids;
    }

    public List<Station> getGraphNeighbors(String stationId) {
        Station s = stationsById.get(stationId);
        if (s == null) return List.of();
        List<Station> res = new ArrayList<>();
        for (Departure d : departuresByStation.getOrDefault(s, List.of())) {
            res.add(d.getTo());
        }
        return res;
    }

    public List<Departure> getOutgoing(String stationId) {
        Station s = stationsById.get(stationId);
        return s == null ? List.of() : Collections.unmodifiableList(
                departuresByStation.getOrDefault(s, List.of())
        );
    }

    public List<City> getNeighborCities(City city) {
        Set<City> neighbors = new HashSet<>();
        for (Station station : getStationsInCity(city)) {
            for (Departure departure : getDeparturesFrom(station)) {
                neighbors.add(departure.getTo().getCity());
            }
        }
        return new ArrayList<>(neighbors);
    }
}