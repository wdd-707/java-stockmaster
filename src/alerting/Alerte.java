package alerting;
import logistique.Priorite;
import structure_geographique.Zone;
import java.time.LocalDate;
import java.util.UUID;

public class Alerte {

    private UUID id;

    private AlerteType type;

    private String message;

    private Priorite niveau;

    private LocalDate date;

    private Zone zone;

    public Alerte(AlerteType type,
                  String message,
                  Priorite niveau) {

        this.id = UUID.randomUUID();
        this.type = type;
        this.message = message;
        this.niveau = niveau;
        this.date = LocalDate.now();
    }

    public Alerte(AlerteType type,
                  String message,
                  Priorite niveau,
                  Zone zone) {

        this(type, message, niveau);
        this.zone = zone;
    }

    public UUID getId() {
        return id;
    }

    public AlerteType getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }

    public Priorite getNiveau() {
        return niveau;
    }

    public LocalDate getDate() {
        return date;
    }


    public Zone getZone() {
        return zone;
    }
}