package model;

/**
 * Predastavlja grad u transportnoj mrezi.
 * Svaki grad ima koordinate (x, y) u matrici i jedinstveni indetifikator.
 */

public class City{
    private final String id; // formate: G_X_Y
    private final int x;     // X koordinata u matrici
    private final int y;     // Y koordinata u matrici

    public City(String id, int x, int y){
        this.id = id;
        this.x = x;
        this.y = y;
    }

    public  String getId(){
        return id;
    }

    public int getX(){
        return x;
    }

    public int getY(){
        return y;
    }

    @Override
    public boolean equals(Object obj){
        if(obj == null){
            return false;
        }
        if( getClass() != obj.getClass()){
            return false;
        }
        final City city = (City) obj;
        return id.equals(city.id);
    }

    @Override
    public int hashCode(){
        return id.hashCode();
    }

    @Override
    public String toString(){
        return id;
    }
}