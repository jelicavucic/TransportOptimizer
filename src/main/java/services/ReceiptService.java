package services;

import model.Route;
import model.RouteSegment;

import java.io.*;
import java.nio.file.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Servis za generisanje i čuvanje računa u folder racuni/,
 * kao i za čitanje statistike - broj prodatih i ukupan prihod
 */
public class ReceiptService {

    /** Statistika prodaje */
    public static class Stats {
        public final int sold;
        public final int revenue;

        public Stats(int sold, int revenue) {
            this.sold = sold;
            this.revenue = revenue;
        }
    }

    private static final Path RECEIPTS_DIR = Path.of("racuni");
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final Pattern PRICE_PATTERN = Pattern.compile("\\bcijena\\s+(\\d+)\\b");

    public ReceiptService() {
        try {
            Files.createDirectories(RECEIPTS_DIR);
        } catch (IOException ex) {
            throw new RuntimeException("Nemoguce kreirati folder: " + RECEIPTS_DIR, ex);
        }
    }

    /**
     * Generisanje racuna
     */
    public void saveReceipt(Route route) {
        String fileName = "racun_" + LocalDateTime.now().format(TS) + ".txt";
        Path file = RECEIPTS_DIR.resolve(fileName);

        try (BufferedWriter w = Files.newBufferedWriter(file)) {
            w.write("=== RACUN ===\n");
            w.write("Relacija: " + route.getStartCity().getId() + " -> " + route.getEndCity().getId() + "\n");
            w.write("Datum kupovine: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")) + "\n");
            w.write("Ukupno: trajanje " + route.getTotalDuration() + " min, cijena " + route.getTotalPrice() + ", presjedanja " + route.getTransferCount() + "\n");
            w.write("\nSegmenti:\n");

            int segmentNum = 1;
            for (RouteSegment s : route.getSegments()) {
                w.write(segmentNum + ". " + s + "\n");
                segmentNum++;
            }

            w.write("\n=== KRAJ RACUNA ===\n");
        } catch (IOException ex) {
            throw new RuntimeException("Greška prilikom čuvanja računa: " + file, ex);
        }
    }

    /**
     * Ucitavanje statistike
     */
    public Stats loadStats() {
        if (!Files.exists(RECEIPTS_DIR)) {
            return new Stats(0, 0);
        }

        int count = 0;
        int sum = 0;

        try (var stream = Files.list(RECEIPTS_DIR)) {
            for (Path p : (Iterable<Path>) stream::iterator) {
                if (!Files.isRegularFile(p) || !p.getFileName().toString().endsWith(".txt")) {
                    continue;
                }
                count++;
                sum += extractPriceFromReceipt(p);
            }
        } catch (IOException ex) {
            System.err.println("Greška pri učitavanju statistike: " + ex.getMessage());
            ex.printStackTrace();
        }

        return new Stats(count, sum);
    }

    /**
     * Dohavatnje cijene iz racuna
     */
    private int extractPriceFromReceipt(Path file) {
        try (BufferedReader r = Files.newBufferedReader(file)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("Ukupno:")) {
                    Matcher m = PRICE_PATTERN.matcher(line);
                    if (m.find()) {
                        return Integer.parseInt(m.group(1));
                    }
                }
            }
        } catch (IOException ex) {
            System.err.println("Greška pri čitanju fajla " + file + ": " + ex.getMessage());
        } catch (NumberFormatException ex) {
            System.err.println("Neispravna cena u fajlu " + file + ": " + ex.getMessage());
        }

        return 0;
    }

    /**
     * Metoda za brisanje svih racuna
     */
    public void clearAllReceipts() throws IOException {
        if (Files.exists(RECEIPTS_DIR)) {
            try (var stream = Files.list(RECEIPTS_DIR)) {
                for (Path p : (Iterable<Path>) stream::iterator) {
                    if (Files.isRegularFile(p)) {
                        Files.delete(p);
                    }
                }
            }
        }
    }
}