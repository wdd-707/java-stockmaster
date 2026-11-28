package structure_geographique;

import stock.Stock;

import java.util.ArrayList;
import java.util.List;

public class Site extends Zone {

    private String adresse;
    private double capacite;
    private GeoPoint coordonnees;

    private Stock stock;

    public Site(String nom, String adresse, double capacite, GeoPoint coordonnees) {
        super(nom, ZoneType.SITE);
        this.adresse = adresse;
        this.capacite = capacite;
        this.coordonnees = coordonnees;
        this.stock = new Stock();
    }


    @Override
    public List<Site> getAllSites() {
        List<Site> sites = new ArrayList<>();
        sites.add(this);
        return sites;
    }

    @Override
    public double getStockTotal() {
        if (stock == null) return 0;
        return stock.getQuantiteTotale();
    }


    public double getQuantiteUtilisee() {
        if (stock == null) return 0;
        return stock.getQuantiteTotale();
    }

    public boolean peutAjouter(double quantite) {
        return getQuantiteUtilisee() + quantite <= capacite;
    }

    public double getTauxOccupation() {
        if (capacite == 0) return 0;
        return (getQuantiteUtilisee() / capacite) * 100;
    }

    public String getAdresse() {
        return adresse;
    }

    public double getCapacite() {
        return capacite;
    }

    public GeoPoint getCoordonnees() {
        return coordonnees;
    }

    public Stock getStock() {
        return stock;
    }

    public void setStock(Stock stock) {
        this.stock = stock;
    }
}