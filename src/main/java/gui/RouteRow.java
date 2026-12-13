package gui;

public class RouteRow {
    private final String from;
    private final String to;
    private final String dep;
    private final String arr;
    private final int duration;
    private final int price;
    private final int transfers; // nova kolona za broj presjedanja

    public RouteRow(String from, String to, String dep, String arr, int duration, int price) {
        this(from, to, dep, arr, duration, price, 0); // default 0 presjedanja za postojeće pozive
    }

    public RouteRow(String from, String to, String dep, String arr, int duration, int price, int transfers) {
        this.from = from;
        this.to = to;
        this.dep = dep;
        this.arr = arr;
        this.duration = duration;
        this.price = price;
        this.transfers = transfers;
    }

    public String getFrom() { return from; }
    public String getTo() { return to; }
    public String getDep() { return dep; }
    public String getArr() { return arr; }
    public int getDuration() { return duration; }
    public int getPrice() { return price; }
    public int getTransfers() { return transfers; } // getter za presjedanja
}