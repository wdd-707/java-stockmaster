package logistique;

import java.time.LocalDate;
import java.util.UUID;

public class Mission {

    private UUID id;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private Priorite priorite;
    private MissionStatus statut;

    // =====================
    // CONSTRUCTEUR
    // =====================
    public Mission(LocalDate dateDebut,
                   LocalDate dateFin,
                   Priorite priorite,
                   Object zoneDepart) {

        this.id = UUID.randomUUID();
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.priorite = priorite;
        this.statut = MissionStatus.PLANIFIEE;
    }

    // =====================
    // GETTERS
    // =====================

    public UUID getId() {
        return id;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public Priorite getPriorite() {
        return priorite;
    }

    public MissionStatus getStatut() {
        return statut;
    }

    // =====================
    // SETTERS
    // =====================

    public void setStatut(MissionStatus statut) {
        this.statut = statut;
    }

    public void setPriorite(Priorite priorite) {
        this.priorite = priorite;
    }
}