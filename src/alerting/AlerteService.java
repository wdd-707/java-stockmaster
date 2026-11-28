package alerting;

import logistique.Mission;
import logistique.Priorite;
import stock.Lot;
import stock.Stock;
import structure_geographique.Site;
import structure_geographique.Zone;

import java.util.ArrayList;
import java.util.List;

public class AlerteService {

    private List<Alerte> alertes;

    public AlerteService() {
        this.alertes = new ArrayList<>();
    }

    public void detecterPeremption(Stock stock) {

        for (Lot lot : stock.getLots()) {

            if (lot.joursAvantExpiration() <= 30) {

                Alerte alerte = new Alerte(
                        AlerteType.PEREMPTION,
                        "Lot proche de péremption",
                        logistique.Priorite.HAUTE
                );

                envoyerAlerte(alerte);
            }
        }
    }

    public void detecterRupture(Stock stock) {

        if (stock.getLots().isEmpty()) {

            Alerte alerte = new Alerte(
                    AlerteType.RUPTURE,
                    "Stock vide détecté",
                    logistique.Priorite.URGENTE
            );

            envoyerAlerte(alerte);
        }
    }

    public void detecterRetard(Mission mission) {

        if (mission.getStatut() == logistique.MissionStatus.EN_COURS) {

            // logique simple (à améliorer plus tard)
            Alerte alerte = new Alerte(
                    AlerteType.RETARD_LIVRAISON,
                    "Mission en cours - vérification nécessaire",
                    logistique.Priorite.MOYENNE
            );

            envoyerAlerte(alerte);
        }
    }

    public void detecterRupturesZone(Zone zone) {

        for (Site site : zone.getAllSites()) {
            Stock stock = site.getStock();

            if (stock == null || stock.getLots().isEmpty()) {
                envoyerAlerte(new Alerte(
                        AlerteType.RUPTURE,
                        "Rupture détectée sur le site " + site.getNom()
                                + " dans la zone " + zone.getNom(),
                        Priorite.URGENTE,
                        zone
                ));
            }
        }
    }

    public void detecterPeremptionsZone(Zone zone) {

        for (Site site : zone.getAllSites()) {
            Stock stock = site.getStock();

            if (stock == null) {
                continue;
            }

            for (Lot lot : stock.getLots()) {
                if (lot.joursAvantExpiration() <= 30) {
                    envoyerAlerte(new Alerte(
                            AlerteType.PEREMPTION,
                            "Lot proche de péremption sur le site " + site.getNom()
                                    + " dans la zone " + zone.getNom(),
                            Priorite.HAUTE,
                            zone
                    ));
                }
            }
        }
    }

    public void detecterAlertesZone(Zone zone) {
        detecterRupturesZone(zone);
        detecterPeremptionsZone(zone);
    }

    public List<Alerte> getAlertesParZone(Zone zone) {

        List<Alerte> resultats = new ArrayList<>();

        for (Alerte alerte : alertes) {
            if (alerte.getZone() == zone) {
                resultats.add(alerte);
            }
        }

        return resultats;
    }

    public void envoyerAlerte(Alerte alerte) {

        alertes.add(alerte);

        System.out.println(
                "[ALERTE] " + alerte.getType()
                        + " - " + alerte.getMessage()
        );
    }

    public List<Alerte> getAlertes() {
        return alertes;
    }
}