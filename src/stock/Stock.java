package stock;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Stock {

    private UUID id;

    private List<Lot> lots;

    public Stock() {

        this.id = UUID.randomUUID();
        this.lots = new ArrayList<>();
    }

    public void ajouterLot(Lot lot) {

        lots.add(lot);
    }

    public void retirerQuantite(
            Produit produit,
            double quantiteDemandee) {

        double restant = quantiteDemandee;

        for (Lot lot : lots) {

            if (!lot.getProduit().equals(produit)) {
                continue;
            }

            if (restant <= 0) {
                break;
            }

            double disponible = lot.getQuantite();

            if (disponible >= restant) {

                lot.setQuantite(
                        disponible - restant
                );

                restant = 0;
            }

            else {

                restant -= disponible;

                lot.setQuantite(0);
            }
        }
    }

    public double getQuantiteTotale(
            Produit produit) {

        double total = 0;

        for (Lot lot : lots) {

            if (lot.getProduit().equals(produit)) {

                total += lot.getQuantite();
            }
        }

        return total;
    }

    public double getQuantiteTotale() {

        double total = 0;

        for (Lot lot : lots) {

            total += lot.getQuantite();
        }

        return total;
    }

    public List<Lot> getLotsCritiques() {

        List<Lot> critiques =
                new ArrayList<>();

        for (Lot lot : lots) {

            if (lot.joursAvantExpiration() <= 30) {

                critiques.add(lot);
            }
        }

        return critiques;
    }

    public UUID getId() {
        return id;
    }

    public List<Lot> getLots() {
        return lots;
    }
}