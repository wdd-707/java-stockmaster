package logistique;

public class ContrainteLogistique {

    private ContrainteType type;
    private double valeur;

    public ContrainteLogistique(ContrainteType type, double valeur) {
        this.type = type;
        this.valeur = valeur;
    }

    public ContrainteType getType() {
        return type;
    }

    public double getValeur() {
        return valeur;
    }
}