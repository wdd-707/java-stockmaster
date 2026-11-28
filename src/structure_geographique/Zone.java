package structure_geographique;

import java.util.List;

public abstract class Zone {
    protected String nom;
    protected ZoneType type;

    public Zone(String nom, ZoneType type) {
        this.nom = nom;
        this.type = type;
    }

    public String getNom() {
        return nom;
    }

    public ZoneType getType() {
        return type;
    }

    public void addChild(Zone z) {
        throw new UnsupportedOperationException("Opération non supportée");
    }

    public void removeChild(Zone z) {
        throw new UnsupportedOperationException("Opération non supportée");
    }

    public abstract List<Site> getAllSites();

    public abstract double getStockTotal();
}
