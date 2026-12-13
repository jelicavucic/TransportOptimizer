package model;

import java.time.LocalTime;

/**
 * Predstavlja polazak sa stanice (autobus ili voz)
 */

public class Departure{
    private final Station from; //polazna stanica
    private final Station to; //odredisna stanica
    private final LocalTime departureTime; //vrijeme polaska
    private final LocalTime arrivalTime; //vrijeme dolaska
    private final int duration; //trajanje u minutama
    private final int price; //cijena karte
    private final int minTransferTime; // minimalno vrijeme za transfer u minutama

    public Departure(Station from, Station to, LocalTime departureTime, int duration, int price, int minTransferTime){
        this.from = from;
        this.to = to;
        this.departureTime = departureTime;
        this.duration = duration;
        this.arrivalTime = departureTime.plusMinutes(duration);
        this.price = price;
        this.minTransferTime = minTransferTime;
    }

    public Station getFrom() {
        return from;
    }

    public Station getTo() {
        return to;
    }

    public LocalTime getDepartureTime() {
        return departureTime;
    }

    public LocalTime getArrivalTime() {
        return arrivalTime;
    }

    public int getDuration(){
        return duration;
    }

    public int getPrice(){
        return price;
    }

    public int getMinTransferTime(){
        return minTransferTime;
    }

    @Override
    public String toString() {
        return from.getId() + " -> " + to.getId() + " (" + departureTime + "-" + arrivalTime + "), Cijena: " + price;
    }
}