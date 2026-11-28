package stats;

import structure_geographique.Zone;
import structure_geographique.Site;
import stock.Lot;
import stock.Produit;
import stock.Stock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StatistiquesService {

    public Map<String, Double> calculerStockParZone(Zone zone) {

        Map<String, Double> resultats = new HashMap<>();

        List<structure_geographique.Site> sites = zone.getAllSites();

        for (structure_geographique.Site site : sites) {

            Stock stock = site.getStock();

            if (stock != null) {

                resultats.put(
                        site.getNom(),
                        stock.getQuantiteTotale()
                );
            }
        }

        return resultats;
    }

    public double tauxRupture(Zone zone) {

        List<structure_geographique.Site> sites = zone.getAllSites();

        int totalSites = sites.size();
        int sitesEnRupture = 0;

        for (structure_geographique.Site site : sites) {

            Stock stock = site.getStock();

            if (stock == null || stock.getLots().isEmpty()) {
                sitesEnRupture++;
            }
        }

        if (totalSites == 0) {
            return 0;
        }

        return (sitesEnRupture * 100.0) / totalSites;
    }

    public List<Produit> produitsCritiques(Zone zone) {

        List<Produit> critiques = new ArrayList<>();

        List<structure_geographique.Site> sites = zone.getAllSites();

        for (structure_geographique.Site site : sites) {

            Stock stock = site.getStock();

            if (stock == null) {
                continue;
            }

            for (Lot lot : stock.getLots()) {

                if (lot.joursAvantExpiration() <= 30) {

                    Produit p = lot.getProduit();

                    if (!critiques.contains(p)) {
                        critiques.add(p);
                    }
                }
            }
        }

        return critiques;
    }

    public Map<String, Double> historiqueConsommation(Produit produit,
                                                      Zone zone) {

        Map<String, Double> historique = new HashMap<>();

        List<structure_geographique.Site> sites = zone.getAllSites();

        for (structure_geographique.Site site : sites) {

            Stock stock = site.getStock();

            if (stock != null) {

                double total = stock.getQuantiteTotale(produit);

                historique.put(site.getNom(), total);
            }
        }

        return historique;
    }


    public double stockTotalZone(Zone zone) {
        return zone.getStockTotal();
    }

    public double tauxOccupationMoyen(Zone zone) {

        List<Site> sites = zone.getAllSites();

        if (sites.isEmpty()) {
            return 0;
        }

        double total = 0;

        for (Site site : sites) {
            total += site.getTauxOccupation();
        }

        return total / sites.size();
    }

    public List<Site> sitesEnRupture(Zone zone) {

        List<Site> resultats = new ArrayList<>();

        for (Site site : zone.getAllSites()) {
            Stock stock = site.getStock();

            if (stock == null || stock.getLots().isEmpty()) {
                resultats.add(site);
            }
        }

        return resultats;
    }

    public List<Lot> lotsCritiques(Zone zone) {

        List<Lot> resultats = new ArrayList<>();

        for (Site site : zone.getAllSites()) {
            Stock stock = site.getStock();

            if (stock != null) {
                resultats.addAll(stock.getLotsCritiques());
            }
        }

        return resultats;
    }

    public Map<String, Double> comparerStocksParZone(List<Zone> zones) {

        Map<String, Double> resultats = new HashMap<>();

        for (Zone zone : zones) {
            resultats.put(zone.getNom(), zone.getStockTotal());
        }

        return resultats;
    }

    public Zone zoneAvecPlusGrandStock(List<Zone> zones) {

        Zone meilleureZone = null;
        double stockMax = -1;

        for (Zone zone : zones) {
            double stock = zone.getStockTotal();

            if (stock > stockMax) {
                stockMax = stock;
                meilleureZone = zone;
            }
        }

        return meilleureZone;
    }

    public Map<String, Double> resumeZone(Zone zone) {

        Map<String, Double> resume = new HashMap<>();

        resume.put("stockTotal", stockTotalZone(zone));
        resume.put("tauxRupture", tauxRupture(zone));
        resume.put("tauxOccupationMoyen", tauxOccupationMoyen(zone));
        resume.put("nombreSites", (double) zone.getAllSites().size());
        resume.put("nombreProduitsCritiques", (double) produitsCritiques(zone).size());

        return resume;
    }

}
