package model;
/**
 * Predstavlja zeljeznicku stanicu
 */

public class TrainStation extends Station{

    public TrainStation(String id, City city){
        super(id, city);
    }

    @Override
    public String getType(){
        return "TRAIN";
    }
}