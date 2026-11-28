package logistique;

import stock.Lot;

import java.util.UUID;

public class Livraison {

    private UUID id;

    private LivraisonStatus statut;

    private Chargement chargement;

    public Livraison(Chargement chargement) {

        this.id = UUID.randomUUID();
        this.chargement = chargement;
        this.statut = LivraisonStatus.EN_PREPARATION;
    }

    public void valider() {
        this.statut = LivraisonStatus.EN_TRANSIT;
    }

    public void marquerLivree() {
        this.statut = LivraisonStatus.LIVREE;
    }

    public Chargement getChargement() {
        return chargement;
    }

    public LivraisonStatus getStatut() {
        return statut;
    }

    public UUID getId() {
        return id;
    }
}