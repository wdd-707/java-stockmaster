package stock;

import java.util.UUID;

public class Produit {

    private UUID id;
    private String nom;
    private CategorieProduit categorie;
    private String unite;

    public Produit(String nom,
                   CategorieProduit categorie,
                   String unite) {

        this.id = UUID.randomUUID();
        this.nom = nom;
        this.categorie = categorie;
        this.unite = unite;
    }

    public boolean estPerissable() {

        return categorie == CategorieProduit.ALIMENTAIRE
                || categorie == CategorieProduit.MEDICAL;
    }

    public int getDureeVie() {

        switch (categorie) {

            case ALIMENTAIRE:
                return 365;

            case MEDICAL:
                return 730;

            case HYGIENE:
                return 1095;

            case EQUIPEMENT:
                return Integer.MAX_VALUE;

            default:
                return 0;
        }
    }

    public UUID getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public CategorieProduit getCategorie() {
        return categorie;
    }

    public String getUnite() {
        return unite;
    }

    @Override
    public String toString() {
        return nom;
    }
}