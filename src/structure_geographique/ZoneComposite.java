package structure_geographique;

import java.util.ArrayList;
import java.util.List;

public class ZoneComposite extends Zone {

    private List<Zone> enfants;
    private FrontiereGeographique frontiere;

    public ZoneComposite(String nom, ZoneType type) {
        super(nom, type);
        this.enfants = new ArrayList<>();
    }

    @Override
    public void addChild(Zone z) {
        if (z != null && !enfants.contains(z)) {
            enfants.add(z);
        }
    }

    @Override
    public void removeChild(Zone z) {
        enfants.remove(z);
    }

    @Override
    public List<Site> getAllSites() {
        List<Site> sites = new ArrayList<>();

        for (Zone enfant : enfants) {
            sites.addAll(enfant.getAllSites());
        }

        return sites;
    }

    @Override
    public double getStockTotal() {
        double total = 0;

        for (Zone enfant : enfants) {
            total += enfant.getStockTotal();
        }

        return total;
    }

    public List<Zone> getEnfants() {
        return enfants;
    }

    public FrontiereGeographique getFrontiere() {
        return frontiere;
    }

    public void setFrontiere(FrontiereGeographique frontiere) {
        this.frontiere = frontiere;
    }

    public boolean contientSite(Site site) {
        return frontiere != null
                && site != null
                && frontiere.contient(site.getCoordonnees());
    }
}
