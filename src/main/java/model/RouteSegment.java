package model;

/**
 * Predstavlja jedan segment unutar rute.
 */

public class RouteSegment {
    private final Departure departure; //podaci o polasku
    private final int waitTime; //vrijeme cekanje prije ovog segmenta

    public RouteSegment(Departure departure, int waitTime){
        this.departure = departure;
        this.waitTime = waitTime;
    }

    public Departure getDeparture() {
        return departure;
    }

    public int getWaitTime(){
        return waitTime;
    }

    public Station getFromStation(){
        return departure.getFrom();
    }

    public Station getToStation(){
        return departure.getTo();
    }

    @Override
    public String toString(){
        return departure + " (cekanje: " + waitTime + " min)";
    }
}