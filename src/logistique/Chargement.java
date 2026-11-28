package logistique;

import stock.Lot;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Chargement {

    private UUID id;

    private double capaciteMax;

    private List<Lot> lots;

    private List<ContrainteLogistique> contraintes;

    public Chargement(double capaciteMax) {
        this.id = UUID.randomUUID();
        this.capaciteMax = capaciteMax;
        this.lots = new ArrayList<>();
        this.contraintes = new ArrayList<>();
    }

    public void ajouterLot(Lot lot) {

        if (getVolumeTotal() + lot.getQuantite() <= capaciteMax) {
            lots.add(lot);
        }
    }

    public void optimiserChargement() {
        // Version simple (tri futur possible)
        lots.sort((a, b) ->
                a.joursAvantExpiration() > b.joursAvantExpiration()
                        ? 1 : -1
        );
    }

    public double getVolumeTotal() {

        double total = 0;

        for (Lot lot : lots) {
            total += lot.getQuantite();
        }

        return total;
    }

    public void addContrainte(ContrainteLogistique c) {
        contraintes.add(c);
    }

    public List<Lot> getLots() {
        return lots;
    }

    public List<ContrainteLogistique> getContraintes() {
        return contraintes;
    }

    public UUID getId() {
        return id;
    }
}