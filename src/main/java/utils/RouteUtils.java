package utils;

import model.*;

/**
 * Utility klasa za rad sa rutama.
 * Sadrzi pomoćne metode za racunanje potpisa rute i skorova.
 */
public class RouteUtils {
    
    /**
     * Generise jedinstveni potpis rute na osnovu sekvence stanica.
     * @param route ruta za koju se generiše potpis
     * @return string potpis u formatu "stanica1->stanica2->stanica3"
     */
    public static String getRouteSignature(Route route) {
        if (route == null || route.getSegments().isEmpty()) {
            return "";
        }
        
        StringBuilder sb = new StringBuilder();
        for (RouteSegment seg : route.getSegments()) {
            if (sb.length() > 0) {
                sb.append("->");
            }
            sb.append(seg.getFromStation().getId());
        }
        
        // Dodaj poslednju stanicu
        sb.append("->").append(route.getSegments()
                .get(route.getSegments().size() - 1)
                .getToStation().getId());
        
        return sb.toString();
    }
    
    /**
     * Racuna skor rute prema zadatom kriterijumu.
     * @param route ruta za koju se računa skor
     * @param criteria kriterijum optimizacije
     * @return numerički skor rute
     */
    public static int calculateScore(Route route, OptimizationCriteria criteria) {
        if (route == null || criteria == null) {
            return Integer.MAX_VALUE;
        }
        
        return switch (criteria) {
            case SHORTEST_TIME -> route.getTotalDuration();
            case LOWEST_COST   -> route.getTotalPrice();
            case MIN_TRANSFERS -> route.getTransferCount();
        };
    }
	
	public static int edgeWeight(Departure e, OptimizationCriteria criteria) {
        return switch (criteria) {
            case SHORTEST_TIME -> e.getDuration();
            case LOWEST_COST   -> e.getPrice();
            case MIN_TRANSFERS -> 1;
        };
    }
}