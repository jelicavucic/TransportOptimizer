package model;

import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalTime;
import java.util.*;

/**
 * Generator podataka o transportnoj mreži (gradovi, stanice, polasci).
 */
public class TransportDataGenerator {
    private final int rows;
    private final int cols;
    private static final int DEPARTURES_PER_STATION = 5;
    private static final Random random = new Random();

    public TransportDataGenerator(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
    }

    /**
     * Generise kompletne podatke (mapa, stanice, polasci).
     */
    public TransportNetwork generateData() {
        City[][] countryMap = generateCountryMap();
        List<Station> stations = generateStations(countryMap);
        List<Departure> departures = generateDepartures(stations, countryMap);
        return new TransportNetwork(countryMap, stations, departures);
    }

    /**
     * Generise matricu gradova n × m.
     */
    private City[][] generateCountryMap() {
        City[][] countryMap = new City[rows][cols];
        for (int x = 0; x < rows; x++) {
            for (int y = 0; y < cols; y++) {
                countryMap[x][y] = new City("G_" + x + "_" + y, x, y);
            }
        }
        return countryMap;
    }

    /**
     * Generise stanice (autobuske i zeljeznicke) za svaki grad.
     */
    private List<Station> generateStations(City[][] countryMap) {
        List<Station> stations = new ArrayList<>();
        for (int x = 0; x < rows; x++) {
            for (int y = 0; y < cols; y++) {
                City city = countryMap[x][y];
                stations.add(new BusStation("A_" + x + "_" + y, city));
                stations.add(new TrainStation("Z_" + x + "_" + y, city));
            }
        }
        return stations;
    }

    /**
     * Generise polaske za sve stanice.
     */
    private List<Departure> generateDepartures(List<Station> stations, City[][] countryMap) {
        List<Departure> departures = new ArrayList<>();

        Map<String, Station> stationMap = new HashMap<>();
        for (Station station : stations) {
            stationMap.put(station.getId(), station);
        }

        for (Station station : stations) {
            int x = station.getCity().getX();
            int y = station.getCity().getY();

            for (int i = 0; i < DEPARTURES_PER_STATION; i++) {
                departures.add(generateDeparture(station, x, y, countryMap, stationMap));
            }
        }
        return departures;
    }

    /**
     * Generise jedan polazak sa zadate stanice.
     */
    private Departure generateDeparture(Station from, int x, int y, City[][] countryMap,
                                        Map<String, Station> stationMap) {
        List<City> neighbors = getNeighbors(x, y, countryMap);

        City targetCity = neighbors.isEmpty() ? from.getCity()
                : neighbors.get(random.nextInt(neighbors.size()));

        Station to;
        String busStationId = "A_" + targetCity.getX() + "_" + targetCity.getY();
        String trainStationId = "Z_" + targetCity.getX() + "_" + targetCity.getY();

        if (random.nextBoolean()) {
            to = stationMap.get(busStationId);
        } else {
            to = stationMap.get(trainStationId);
        }

        if (to == null) {
            to = from;
        }

        int hour = random.nextInt(24);
        int minute = random.nextInt(12) * 5;
        LocalTime departureTime = LocalTime.of(hour, minute);

        int duration = 30 + random.nextInt(151);
        duration = (duration / 5) * 5;

        int price = 100 + random.nextInt(901);
        price = (price / 10) * 10;

        int minTransferTime = 5 + random.nextInt(26);
        minTransferTime = (minTransferTime / 5) * 5;

        return new Departure(from, to, departureTime, duration, price, minTransferTime);
    }

    /**
     * Pronalazi susjedne gradove (gore, dolje, lijevo, desno).
     */
    private List<City> getNeighbors(int x, int y, City[][] countryMap) {
        List<City> neighbors = new ArrayList<>();
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        for (int[] dir : directions) {
            int nx = x + dir[0];
            int ny = y + dir[1];
            if (nx >= 0 && nx < rows && ny >= 0 && ny < cols) {
                neighbors.add(countryMap[nx][ny]);
            }
        }
        return neighbors;
    }

    /**
     * cuva podatke u JSON fajl.
     */
    public void saveToJson(TransportNetwork data, String filename) {
        try (FileWriter file = new FileWriter(filename, java.nio.charset.StandardCharsets.UTF_8)) {
            StringBuilder json = new StringBuilder();
            json.append("{\n");

            json.append("  \"countryMap\": [\n");
            for (int i = 0; i < rows; i++) {
                json.append("    [");
                for (int j = 0; j < cols; j++) {
                    json.append("\"").append(data.getCityById("G_" + i + "_" + j).getId()).append("\"");
                    if (j < cols - 1) json.append(", ");
                }
                json.append("]");
                if (i < rows - 1) json.append(",");
                json.append("\n");
            }
            json.append("  ],\n");

            json.append("  \"stations\": [\n");
            List<Station> stations = data.getStations();
            for (int i = 0; i < stations.size(); i++) {
                Station s = stations.get(i);
                json.append("    {")
                        .append("\"id\": \"").append(s.getId()).append("\", ")
                        .append("\"city\": \"").append(s.getCity().getId()).append("\", ")
                        .append("\"type\": \"").append(s.getType()).append("\"")
                        .append("}");
                if (i < stations.size() - 1) json.append(",");
                json.append("\n");
            }
            json.append("  ],\n");

            json.append("  \"departures\": [\n");
            List<Departure> departures = data.getDepartures();
            for (int i = 0; i < departures.size(); i++) {
                Departure d = departures.get(i);
                json.append("    {")
                        .append("\"from\": \"").append(d.getFrom().getId()).append("\", ")
                        .append("\"to\": \"").append(d.getTo().getId()).append("\", ")
                        .append("\"departureTime\": \"").append(d.getDepartureTime()).append("\", ")
                        .append("\"duration\": ").append(d.getDuration()).append(", ")
                        .append("\"price\": ").append(d.getPrice()).append(", ")
                        .append("\"minTransferTime\": ").append(d.getMinTransferTime())
                        .append("}");
                if (i < departures.size() - 1) json.append(",");
                json.append("\n");
            }
            json.append("  ]\n");

            json.append("}");
            file.write(json.toString());

        } catch (IOException e) {
            System.err.println("Greška pri čuvanju JSON fajla: " + filename);
            e.printStackTrace();
        }
    }
}