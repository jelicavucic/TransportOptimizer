package model;

/**
 * Apstraktna klasa koja predstavlja stanicu (autobusku ili zeljeznicku) u gradu.
 */
public abstract class Station {
    protected final String id; // format: A_X_Y za autobus, Z_X_Y za voz
    protected final City city; // grad u kojem se nalazi stanica

    public Station(String id, City city) {
        this.id = id;
        this.city = city;
    }

    // Apstraktna metoda koja vraca da li je stanica autobuska ili zeljeznicka
    public abstract String getType();

    public String getId() {
        return id;
    }

    public City getCity() {
        return city;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Station station = (Station) obj;
        return id.equals(station.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id + " (" + getType() + ")";
    }
}