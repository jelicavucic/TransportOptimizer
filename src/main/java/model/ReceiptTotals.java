package model;

/**
 * DTO klasa koja čuva zbirne informacije o računima:
 * - ukupan broj prodatih karata
 * - ukupan prihod od prodaje
 */
public class ReceiptTotals {
    private final int totalTickets;
    private final int totalIncome;

    public ReceiptTotals(int totalTickets, int totalIncome) {
        this.totalTickets = totalTickets;
        this.totalIncome = totalIncome;
    }

    public int getTotalTickets() {
        return totalTickets;
    }

    public int getTotalIncome() {
        return totalIncome;
    }

    @Override
    public String toString() {
        return "Ukupno karata: " + totalTickets +
                ", Ukupan prihod: " + totalIncome + " KM";
    }
}
