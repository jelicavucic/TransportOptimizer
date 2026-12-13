package model;
/**
 * Predstavlja autobusku stanicu
 */

public class BusStation extends Station{

    public BusStation(String id, City city){
        super(id, city);
    }

    @Override
    public String getType(){
        return "BUS";
    }
}