package app;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import stock.CategorieProduit;
import stock.Lot;
import stock.Produit;
import stock.Stock;
import structure_geographique.GeoPoint;
import structure_geographique.Site;

public class InitialisationData {

    public static List<Site> initSites() {

        List<Site> sites = new ArrayList<>();

        // =====================
        // SITE 1
        // =====================
        Site s1 = new Site(
                "Site Bordeaux",
                "Centre ville",
                10,
                new GeoPoint(44.8378, -0.5792)
        );

        s1.setStock(new Stock());

        Produit p1 = new Produit("Riz", CategorieProduit.ALIMENTAIRE, "kg");
        Produit p2 = new Produit("Doliprane", CategorieProduit.MEDICAL, "boite");

        s1.getStock().ajouterLot(
                new Lot(p1, LocalDate.now().plusDays(10), 3)
        );

        s1.getStock().ajouterLot(
                new Lot(p2, LocalDate.now().plusDays(20), 2)
        );

        sites.add(s1);

        // =====================
        // SITE 2
        // =====================
        Site s2 = new Site(
                "Site Toulouse",
                "Zone Nord",
                20,
                new GeoPoint(43.6047, 1.4442)
        );

        s2.setStock(new Stock());

        Produit p3 = new Produit("Eau", CategorieProduit.ALIMENTAIRE, "litre");

        s2.getStock().ajouterLot(
                new Lot(p3, LocalDate.now().plusDays(15), 5)
        );

        sites.add(s2);

        return sites;
    }
}