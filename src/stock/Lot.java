package stock;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public class Lot {

    private UUID id;

    private Produit produit;

    private LocalDate dateExpiration;

    private double quantite;

    public Lot(Produit produit,
               LocalDate dateExpiration,
               double quantite) {

        this.id = UUID.randomUUID();
        this.produit = produit;
        this.dateExpiration = dateExpiration;
        this.quantite = quantite;
    }

    public boolean estExpire() {

        return LocalDate.now()
                .isAfter(dateExpiration);
    }

    public long joursAvantExpiration() {

        return ChronoUnit.DAYS.between(
                LocalDate.now(),
                dateExpiration
        );
    }

    public UUID getId() {
        return id;
    }

    public Produit getProduit() {
        return produit;
    }

    public LocalDate getDateExpiration() {
        return dateExpiration;
    }

    public double getQuantite() {
        return quantite;
    }

    public void setQuantite(double quantite) {
        this.quantite = quantite;
    }
}