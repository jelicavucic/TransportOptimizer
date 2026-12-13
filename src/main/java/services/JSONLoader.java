package services;

import model.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Klasa za učitavanje transportne mreže iz JSON fajla.
 * JSON fajl se generiše pomoću {@code TransportDataGenerator}.
 * Podaci uključuju matricu gradova, stanice i polaske.
 */
public class JSONLoader {

    /**
     * Učitava transportnu mrežu iz JSON fajla.
     *
     * @param jsonPath putanja do JSON fajla
     * @return instanca {@link TransportNetwork}, prazna ako dođe do greške
     */
    public TransportNetwork load(String jsonPath) {
        TransportNetwork net = new TransportNetwork();

        String json;
        try {
            json = Files.readString(Path.of(jsonPath));
            System.out.println("Uspješno učitan JSON fajl: " + jsonPath);
        } catch (IOException e) {
            System.err.println("Nemoguće učitati JSON fajl: " + e.getMessage());
            return net;
        }

        try {
            String countryMapStr = extractArraySection(json, "countryMap");
            String stationsStr   = extractArraySection(json, "stations");
            String departuresStr = extractArraySection(json, "departures");

            parseCountryMap(countryMapStr, net);
            parseStations(stationsStr, net);
            parseDepartures(departuresStr, net);

            System.out.println("JSON uspješno parsiran. Gradovi: " + net.getAllCities().size() + 
                             ", Stanice: " + net.getTotalStations() + 
                             ", Polasci: " + net.getTotalDepartures());

            return net;
        } catch (Exception ex) {
            System.err.println("Greška pri obradi JSON sadržaja: " + ex.getMessage());
            ex.printStackTrace();
            return net;
        }
    }

    /**
     * Vraća dio JSON stringa koji odgovara nizu pod datim ključem.
     *
     * @param json cijeli JSON string
     * @param key ključ koji se traži
     * @return izdvojeni niz kao string
     */
    private String extractArraySection(String json, String key) {
        if (json == null || key == null) return "[]";
        int k = json.indexOf("\"" + key + "\"");
        if (k < 0) {
            System.err.println("Ključ \"" + key + "\" nije pronađen u JSON-u.");
            return "[]";
        }
        int start = json.indexOf("[", k);
        int end   = findMatchingBracket(json, start);
        if (start < 0 || end < 0 || end <= start) {
            System.err.println("Nevažeća struktura za ključ \"" + key + "\".");
            return "[]";
        }
        return json.substring(start, end + 1);
    }

    /**
     * Traži odgovarajuću zatvarajuću zagradu za polaznu poziciju.
     *
     * @param s string koji se pretražuje
     * @param openPos pozicija početne zagrade
     * @return indeks zatvarajuće zagrade ili -1 ako nije pronađena
     */
    private int findMatchingBracket(String s, int openPos) {
        if (openPos < 0 || openPos >= s.length() || s.charAt(openPos) != '[') return -1;
        int depth = 0;
        for (int i = openPos; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    /**
     * Parsira matricu gradova i dodaje gradove i stanice u mrežu.
     *
     * @param mapStr JSON sekcija sa matricom gradova
     * @param net transportna mreža u koju se dodaju podaci
     * @return dvodimenzionalni niz gradova
     */
    private City[][] parseCountryMap(String mapStr, TransportNetwork net) {
        List<List<String>> rows = new ArrayList<>();
        int idx = 0;

        try {
            while (idx < mapStr.length()) {
                int start = mapStr.indexOf("[", idx);
                if (start == -1) break;
                int end = mapStr.indexOf("]", start);
                if (end == -1) break;

                String row = mapStr.substring(start + 1, end);
                String[] ids = row.split(",");

                List<String> rowList = new ArrayList<>();
                for (String id : ids) {
                    String cleaned = (id == null) ? "" : id.trim().replace("\"", "");
                    if (!cleaned.isEmpty()) rowList.add(cleaned);
                }
                if (!rowList.isEmpty()) rows.add(rowList);
                idx = end + 1;
            }

            int R = rows.size();
            int C = (R == 0) ? 0 : rows.get(0).size();
            City[][] grid = new City[R][C];

            System.out.println("Parsiranje mape gradova: " + R + "x" + C);

            for (int i = 0; i < R; i++) {
                for (int j = 0; j < Math.min(C, rows.get(i).size()); j++) {
                    String cityId = rows.get(i).get(j);
                    if (cityId == null || cityId.isBlank()) continue;

                    // Parsiranje koordinata iz ID-ja u formatu G_X_Y
                    int x = i;  
                    int y = j;
                    String[] dijelovi = cityId.split("_");
                    if (dijelovi.length >= 3) {
                        try {
                            x = Integer.parseInt(dijelovi[1]);
                            y = Integer.parseInt(dijelovi[2]);
                        } catch (NumberFormatException e) {
                            System.err.println("Neispravne koordinate u ID gradu: " + cityId + ". Koristim matricu poziciju (" + i + "," + j + ")");
                            x = i;
                            y = j;
                        }
                    }

                    City c = new City(cityId, x, y);
                    grid[i][j] = c;
                    net.addCity(c);

                    try {
                        Station bus   = new BusStation(cityId + "_BUS", c);
                        Station train = new TrainStation(cityId + "_TRAIN", c);
                        net.addStation(bus);
                        net.addStation(train);
                    } catch (Exception es) {
                        System.err.println("Nemoguće kreirati stanice za grad " + cityId + ": " + es.getMessage());
                    }
                }
            }
            return grid;

        } catch (Exception e) {
            System.err.println("Greška pri parsiranju countryMap: " + e.getMessage());
            e.printStackTrace();
            return new City[0][0];
        }
    }

    /**
     * Parsira sekciju stanica ako je dostupna.
     *
     * @param stationsStr JSON sekcija sa stanicama
     * @param net transportna mreža
     */
    private void parseStations(String stationsStr, TransportNetwork net) {
        if (stationsStr == null || stationsStr.isBlank() || "[]".equals(stationsStr.trim())) {
            System.out.println("Sekcija stanica je prazna ili ne postoji");
            return;
        }
    }

    /**
     * Parsira sekciju polazaka i dodaje objekte Departure u mrežu.
     *
     * @param departuresStr JSON sekcija sa polascima
     * @param net transportna mreža
     */
    private void parseDepartures(String departuresStr, TransportNetwork net) {
        if (departuresStr == null || departuresStr.isBlank() || "[]".equals(departuresStr.trim())) {
            System.out.println("Sekcija polazaka je prazna ili ne postoji");
            return;
        }

        int idx = 0;
        int brojPolazaka = 0;
        while (idx < departuresStr.length()) {
            int objStart = departuresStr.indexOf("{", idx);
            if (objStart < 0) break;
            int objEnd = departuresStr.indexOf("}", objStart);
            if (objEnd < 0) break;

            String obj = departuresStr.substring(objStart + 1, objEnd);

            String fromId      = extractJsonValue(obj, "from");
            String toId        = extractJsonValue(obj, "to");
            String depTimeStr  = extractJsonValue(obj, "departureTime");
            String durationStr = extractJsonValue(obj, "duration");
            String priceStr    = extractJsonValue(obj, "price");
            String minTransStr = extractJsonValue(obj, "minTransferTime");

            if (fromId == null || fromId.isBlank() || toId == null || toId.isBlank()) {
                System.err.println("Preskačem polazak zbog nevalidnih stanica: from='" + fromId + "', to='" + toId + "'");
                idx = objEnd + 1;
                continue;
            }

            Station from = net.getStationById(fromId);
            Station to   = net.getStationById(toId);

            if (from == null || to == null) {
                System.err.println("Nemoguće pronaći stanice za polazak: from='" + fromId + "', to='" + toId + "'");
                idx = objEnd + 1;
                continue;
            }

            LocalTime departureTime = safeParseTime(depTimeStr, LocalTime.MIDNIGHT, "departureTime");
            int duration            = safeParseInt(durationStr, 0, "duration");
            int price               = safeParseInt(priceStr, 0, "price");
            int minTransfer         = safeParseInt(minTransStr, 0, "minTransfer");

            try {
                Departure d = new Departure(from, to, departureTime, duration, price, minTransfer);
                net.addDeparture(d);
                brojPolazaka++;
            } catch (Exception ex) {
                System.err.println("Nemoguće dodati polazak (" + fromId + " -> " + toId + "): " + ex.getMessage());
            }

            idx = objEnd + 1;
        }
        
        System.out.println("Uspješno parsirano " + brojPolazaka + " polazaka");
    }

    /**
     * Izvlači vrijednost polja iz JSON objekta.
     *
     * @param obj JSON objekat kao string
     * @param key ime ključa
     * @return vrijednost kao string ili null
     */
    private String extractJsonValue(String obj, String key) {
        int k = obj.indexOf("\"" + key + "\"");
        if (k < 0) return null;

        int colon = obj.indexOf(":", k);
        if (colon < 0) return null;

        int vStart = colon + 1;
        while (vStart < obj.length() && Character.isWhitespace(obj.charAt(vStart))) vStart++;

        if (vStart >= obj.length()) return null;

        char first = obj.charAt(vStart);
        if (first == '"') {
            int vEnd = obj.indexOf("\"", vStart + 1);
            if (vEnd < 0) return null;
            return obj.substring(vStart + 1, vEnd);
        } else {
            int vEnd = vStart;
            while (vEnd < obj.length() && ",}".indexOf(obj.charAt(vEnd)) == -1) vEnd++;
            return obj.substring(vStart, vEnd).trim();
        }
    }

    /**
     * Sigurno parsira cijeli broj.
     *
     * @param s string vrijednost
     * @param def podrazumijevana vrijednost ako je parsiranje neuspješno
     * @param fieldName ime polja (za ispis greške)
     * @return parsirani broj ili podrazumijevana vrijednost
     */
    private int safeParseInt(String s, int def, String fieldName) {
        if (s == null || s.isBlank()) {
            System.err.println("Prazno polje za broj (" + fieldName + "). Koristim " + def);
            return def;
        }
        try {
            int rezultat = Integer.parseInt(s.trim());
            if (rezultat < 0) {
                System.err.println("Negativna vrijednost za '" + fieldName + "': " + rezultat + 
                                  ". Koristim apsolutnu vrijednost.");
                return Math.abs(rezultat);
            }
            return rezultat;
        } catch (NumberFormatException ex) {
            System.err.println("Nevalidan broj za '" + fieldName + "': '" + s + "'. Koristim " + def);
            return def;
        }
    }

    /**
     * Sigurno parsira vrijeme.
     *
     * @param s string vrijednost
     * @param def podrazumijevano vrijeme ako je parsiranje neuspješno
     * @param fieldName ime polja (za ispis greške)
     * @return parsirano vrijeme ili podrazumijevana vrijednost
     */
    private LocalTime safeParseTime(String s, LocalTime def, String fieldName) {
        if (s == null || s.isBlank()) {
            System.err.println("Prazno polje za vrijeme (" + fieldName + "). Koristim " + def);
            return def;
        }
        try {
            return LocalTime.parse(s.trim());
        } catch (Exception ex) {
            System.err.println("Nevalidno vrijeme za '" + fieldName + "': '" + s + 
                              "'. Format treba biti HH:MM ili HH:MM:SS. Koristim " + def);
            return def;
        }
    }
}