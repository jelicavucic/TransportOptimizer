package model;

import java.util.ArrayList;
import java.time.LocalTime;
import java.util.List;

/**
 * Predstavlja kompletnu rutu od polazista do odredista
 */

public class Route{
    private final ArrayList<RouteSegment> segments = new ArrayList<>();
    private final City startCity;
    private final City endCity;

    public Route(City startCity, City endCity){
        this.startCity = startCity;
        this.endCity = endCity;
    }

    public void addSegment(RouteSegment segment){
        segments.add(segment);
    }

    public List<RouteSegment> getSegments(){
        return segments;
    }

    public City getStartCity(){
        return startCity;
    }

    public City getEndCity() {
        return endCity;
    }

    public int getTotalPrice(){
        return segments.stream().mapToInt(s -> s.getDeparture().getPrice()).sum();
    }

    /**
	* Računa ukupno trajanje putovanja uključujući vremena čekanja.
	* @return ukupno trajanje u minutama
	*/
	public int getTotalDuration() {
		return segments.stream()
            .mapToInt(s -> s.getDeparture().getDuration() + s.getWaitTime())
            .sum();
	}

	/**
	* Računa broj presedanja u ruti.
	* @return broj presedanja (broj segmenata - 1)
	*/
	public int getTransferCount() {
		return Math.max(0, segments.size() - 1);
	}

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Ruta od ").append(startCity).append(" do ").append(endCity).append(":\n");
        for (RouteSegment segment : segments) {
            sb.append("  ").append(segment).append("\n");
        }
        sb.append("Ukupno: ").append(getTotalDuration()).append(" min, ")
                .append(getTotalPrice()).append(" novčanih jedinica, ")
                .append(getTransferCount()).append(" presjedanja");
        return sb.toString();
    }
}
