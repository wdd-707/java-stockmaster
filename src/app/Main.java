package app;

import alerting.*;
import structure_geographique.*;
import stock.*;
import logistique.*;
import alerting.*;

import java.time.LocalDate;
import java.util.*;

public class Main {

    private static Scanner scanner = new Scanner(System.in);

    private static List<Zone> zones = new ArrayList<>();
    private static List<Site> sites = new ArrayList<>();
    private static List<Mission> missions = new ArrayList<>();
    private static AlerteService alerteService = new AlerteService();

    // =========================
    // MAIN
    // =========================
    public static void main(String[] args) {
        sites = InitialisationData.initSites();
        while (true) {
            afficherMenuPrincipal();
            int choix = scanner.nextInt();
            if (choix == 0) {
                System.out.println("Merci d'avoir choisi STOCK MASTER");
                break;
            }
            switch (choix) {
                case 1: menuGeo(); break;
                case 2: menuStock(); break;
                case 3: menuMission(); break;
                case 4: menuAlertes(); break;
                default: System.out.println("Choix invalide");
            }
        }
    }

    // =========================
    // MENU PRINCIPAL
    // =========================
    public static void afficherMenuPrincipal() {
        System.out.println("\n========================");
        System.out.println(" STOCK MASTER");
        System.out.println("========================");
        System.out.println("1 - Structure géographique");
        System.out.println("2 - Gestion des stocks");
        System.out.println("3 - Missions");
        System.out.println("4 - Alertes");
        System.out.println("0 - Quitter");
        System.out.print("Choix : ");
    }

    // =====================================================
    // ================== GEOGRAPHIE =======================
    // =====================================================
    public static void menuGeo() {
        while (true) {
            System.out.println("\n--- STRUCTURE GEOGRAPHIQUE ---");
            System.out.println("1 - Ajouter zone");
            System.out.println("2 - Ajouter site");
            System.out.println("3 - Zone d'un site");
            System.out.println("4 - Distance entre 2 sites");
            System.out.println("5 - Définir frontière d'une zone");
            System.out.println("6 - Affecter sites selon frontière");
            System.out.println("7 - Détecter alertes d'une zone");
            System.out.println("0 - Retour");
            System.out.print("Choix : ");
            int choix = scanner.nextInt();
            switch (choix) {

                case 1: ajouterZone(); break;

                case 2: ajouterSite(); break;

                case 3: zoneDunSite(); break;

                case 4: distanceEntreSites(); break;

                case 5: definirFrontiereZone(); break;

                case 6: affecterSitesSelonFrontiere(); break;

                case 7: detecterAlertesZone(); break;

                case 0:
                    return;

                default:
                    System.out.println("Erreur");
            }
        }
    }

    public static void ajouterZone() {

        scanner.nextLine();

        System.out.print("Nom zone : ");
        String nom = scanner.nextLine();

        ZoneType type = choisirTypeZone();

        Zone zone = new ZoneComposite(nom, type);

        zones.add(zone);

        Zone parent = choisirZoneParent(zone);

        if (parent != null) {
            parent.addChild(zone);
        }

        System.out.println("Zone ajoutée !");
    }

    public static void ajouterSite() {
        scanner.nextLine();
        System.out.print("Nom site : ");
        String nom = scanner.nextLine();
        System.out.print("Adresse : ");
        String adresse = scanner.nextLine();
        System.out.print("Capacité : ");
        double cap = scanner.nextDouble();
        System.out.print("Latitude : ");
        double lat = scanner.nextDouble();
        System.out.print("Longitude : ");
        double lon = scanner.nextDouble();
        Site site = new Site(nom, adresse, cap, new GeoPoint(lat, lon));
        site.setStock(new Stock());
        sites.add(site);
        Zone parent = choisirZoneParent(site);
        if (parent != null) {
            parent.addChild(site);
        }
        System.out.println("Site ajouté !");
    }

    public static void zoneDunSite() {
        if (sites.isEmpty()) {
            System.out.println("Aucun site");
            return;
        }
        for (int i = 0; i < sites.size(); i++) {
            System.out.println(i + " - " + sites.get(i).getNom());
        }
        System.out.print("Choix site : ");
        int i = scanner.nextInt();
        if (i < 0 || i >= sites.size()) {
            System.out.println("Choix invalide");
            return;
        }
        Site site = sites.get(i);
        List<Zone> zonesDuSite = chercherZonesDuSite(site);

        if (zonesDuSite.isEmpty()) {
            System.out.println("Zone : aucune zone parente");
            return;
        }

        System.out.println("Zones parentes :");

        for (Zone zone : zonesDuSite) {
            System.out.println("- " + zone.getNom() + " (" + zone.getType() + ")");
        }
    }

    public static ZoneType choisirTypeZone() {

        System.out.println("Type zone :");
        System.out.println("1 - Secteur");
        System.out.println("2 - Sous-secteur");
        System.out.print("Choix : ");

        int choix = scanner.nextInt();

        if (choix == 2) {
            return ZoneType.SOUS_SECTEUR;
        }

        return ZoneType.SECTEUR;
    }

    public static Zone choisirZoneParent(Zone zoneIgnoree) {

        if (zones.isEmpty()) {
            return null;
        }

        System.out.println("Zone parente :");
        System.out.println("-1 - Aucune");

        for (int i = 0; i < zones.size(); i++) {
            Zone zone = zones.get(i);

            if (zone != zoneIgnoree) {
                System.out.println(i + " - " + zone.getNom() + " (" + zone.getType() + ")");
            }
        }

        System.out.print("Choix : ");
        int choix = scanner.nextInt();

        if (choix < 0 || choix >= zones.size() || zones.get(choix) == zoneIgnoree) {
            return null;
        }

        return zones.get(choix);
    }

    public static List<Zone> chercherZonesDuSite(Site site) {

        List<Zone> resultats = new ArrayList<>();

        for (Zone zone : zones) {
            if (zone.getAllSites().contains(site)) {
                resultats.add(zone);
            }
        }

        return resultats;
    }

    public static void definirFrontiereZone() {

        ZoneComposite zone = choisirZoneComposite();

        if (zone == null) {
            System.out.println("Aucune zone sélectionnée");
            return;
        }

        System.out.print("Latitude du centre : ");
        double latitude = scanner.nextDouble();

        System.out.print("Longitude du centre : ");
        double longitude = scanner.nextDouble();

        System.out.print("Rayon en km : ");
        double rayonKm = scanner.nextDouble();

        zone.setFrontiere(
                new FrontiereGeographique(
                        new GeoPoint(latitude, longitude),
                        rayonKm
                )
        );

        System.out.println("Frontière définie pour " + zone.getNom());
    }

    public static void affecterSitesSelonFrontiere() {

        ZoneComposite zone = choisirZoneComposite();

        if (zone == null) {
            System.out.println("Aucune zone sélectionnée");
            return;
        }

        if (zone.getFrontiere() == null) {
            System.out.println("Cette zone n'a pas de frontière");
            return;
        }

        retirerSitesDirects(zone);

        int nbSitesAjoutes = 0;

        for (Site site : sites) {
            if (zone.contientSite(site)) {
                zone.addChild(site);
                nbSitesAjoutes++;
            }
        }

        System.out.println(nbSitesAjoutes + " site(s) affecté(s) à " + zone.getNom());
    }

    public static ZoneComposite choisirZoneComposite() {

        if (zones.isEmpty()) {
            return null;
        }

        for (int i = 0; i < zones.size(); i++) {
            Zone zone = zones.get(i);

            if (zone instanceof ZoneComposite) {
                System.out.println(i + " - " + zone.getNom() + " (" + zone.getType() + ")");
            }
        }

        System.out.print("Choix zone : ");
        int choix = scanner.nextInt();

        if (choix < 0 || choix >= zones.size()) {
            return null;
        }

        Zone zone = zones.get(choix);

        if (zone instanceof ZoneComposite) {
            return (ZoneComposite) zone;
        }

        return null;
    }

    public static void retirerSitesDirects(ZoneComposite zone) {

        List<Zone> enfantsARetirer = new ArrayList<>();

        for (Zone enfant : zone.getEnfants()) {
            if (enfant instanceof Site) {
                enfantsARetirer.add(enfant);
            }
        }

        for (Zone enfant : enfantsARetirer) {
            zone.removeChild(enfant);
        }
    }

    public static void detecterAlertesZone() {

        ZoneComposite zone = choisirZoneComposite();

        if (zone == null) {
            System.out.println("Aucune zone sélectionnée");
            return;
        }

        AlerteService service = new AlerteService();
        service.detecterAlertesZone(zone);

        List<Alerte> alertes = service.getAlertesParZone(zone);

        if (alertes.isEmpty()) {
            System.out.println("Aucune alerte pour " + zone.getNom());
            return;
        }

        System.out.println(alertes.size() + " alerte(s) détectée(s) pour " + zone.getNom());
    }

    public static void distanceEntreSites() {
        if (sites.size() < 2) {
            System.out.println("Pas assez de sites");
            return;
        }
        for (int i = 0; i < sites.size(); i++) {
            System.out.println(i + " - " + sites.get(i).getNom());
        }
        System.out.print("Site A : ");
        int a = scanner.nextInt();
        System.out.print("Site B : ");
        int b = scanner.nextInt();
        if (a < 0 || a >= sites.size() || b < 0 || b >= sites.size()) {
            System.out.println("Choix invalide");
            return;
        }
        Site s1 = sites.get(a);
        Site s2 = sites.get(b);
        double d = calculerDistance(s1.getCoordonnees(), s2.getCoordonnees());
        System.out.println("Distance = " + String.format("%.2f", d) + " km");
    }

    public static double calculerDistance(GeoPoint a, GeoPoint b) {
        double R = 6371;
        double lat1 = Math.toRadians(a.getLatitude());
        double lat2 = Math.toRadians(b.getLatitude());
        double dLat = Math.toRadians(b.getLatitude() - a.getLatitude());
        double dLon = Math.toRadians(b.getLongitude() - a.getLongitude());
        double x = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(x), Math.sqrt(1 - x));
        return R * c;
    }

    // =====================================================
    // ==================== STOCK ==========================
    // =====================================================
    public static void menuStock() {
        while (true) {
            System.out.println("\n--- STOCK ---");
            System.out.println("1 - Ajouter produit");
            System.out.println("2 - Lister produits par site");
            System.out.println("0 - Retour");
            System.out.print("Choix : ");
            int choix = scanner.nextInt();
            switch (choix) {
                case 1: ajouterProduit(); break;
                case 2: listerProduits(); break;
                case 0: return;
                default: System.out.println("Choix invalide");
            }
        }
    }

    public static void ajouterProduit() {
        scanner.nextLine();
        System.out.print("Nom produit : ");
        String nom = scanner.nextLine();
        System.out.println("Categorie : 1-ALIMENTAIRE 2-MEDICAL 3-HYGIENE 4-EQUIPEMENT");
        int c = scanner.nextInt();
        CategorieProduit cat;
        switch (c) {
            case 2: cat = CategorieProduit.MEDICAL; break;
            case 3: cat = CategorieProduit.HYGIENE; break;
            case 4: cat = CategorieProduit.EQUIPEMENT; break;
            default: cat = CategorieProduit.ALIMENTAIRE;
        }
        scanner.nextLine();
        System.out.print("Unité : ");
        String unite = scanner.nextLine();
        System.out.print("Quantité : ");
        double qte = scanner.nextDouble();

        Site site = choisirSite();
        if (site == null) return;

        // Vérification capacité
        if (!site.peutAjouter(qte)) {
            System.out.println("Capacité dépassée ! Stock actuel : "
                + site.getQuantiteUtilisee() + " / " + site.getCapacite());
            return;
        }

        Produit p = new Produit(nom, cat, unite);
        System.out.print("Jour expiration : ");
        int jour = scanner.nextInt();
        System.out.print("Mois expiration : ");
        int mois = scanner.nextInt();
        System.out.print("Année expiration : ");
        int annee = scanner.nextInt();
        LocalDate expiration = LocalDate.of(annee, mois, jour);
        Lot lot = new Lot(p, expiration, qte);
        site.getStock().ajouterLot(lot);

        // Détection alertes automatique
        alerteService.detecterPeremption(site.getStock());
        alerteService.detecterRupture(site.getStock());

        System.out.println("Produit ajouté au site !");
        System.out.println("Site : " + site.getNom());
        System.out.println("Lot ajouté : " + qte + " " + unite);
        System.out.println("Occupation : " + String.format("%.1f", site.getTauxOccupation()) + "%");
    }

    public static Site choisirSite() {
        if (sites.isEmpty()) {
            System.out.println("Aucun site disponible");
            return null;
        }
        for (int i = 0; i < sites.size(); i++) {
            System.out.println(i + " - " + sites.get(i).getNom());
        }
        System.out.print("Choix site : ");
        int i = scanner.nextInt();
        if (i < 0 || i >= sites.size()) {
            System.out.println("Choix invalide");
            return null;
        }
        return sites.get(i);
    }

    public static void listerProduits() {
        if (sites.isEmpty()) {
            System.out.println("Aucun site");
            return;
        }
        for (Site site : sites) {
            System.out.println("\nSITE : " + site.getNom()
                + " [" + String.format("%.1f", site.getTauxOccupation()) + "% occupé]");
            Stock stock = site.getStock();
            if (stock == null || stock.getLots().isEmpty()) {
                System.out.println("  Aucun stock");
                continue;
            }
            for (Lot lot : stock.getLots()) {
                String alerte = lot.joursAvantExpiration() <= 30 ? " ⚠ EXPIRE BIENTOT" : "";
                System.out.println(
                    " - " + lot.getProduit().getNom()
                    + " | " + lot.getProduit().getCategorie()
                    + " | " + lot.getQuantite() + " " + lot.getProduit().getUnite()
                    + " | Exp : " + lot.getDateExpiration()
                    + alerte
                );
            }
        }
    }

    // =====================================================
    // =================== MISSIONS ========================
    // =====================================================
    public static void menuMission() {
        while (true) {
            System.out.println("\n--- MISSIONS ---");
            System.out.println("1 - Créer mission");
            System.out.println("2 - Voir missions");
            System.out.println("3 - Modifier mission");
            System.out.println("0 - Retour");
            System.out.print("Choix : ");
            int choix = scanner.nextInt();
            switch (choix) {
                case 1: creerMission(); break;
                case 2: voirMissions(); break;
                case 3: modifierMission(); break;
                case 0: return;
                default: System.out.println("Choix invalide");
            }
        }
    }

    public static void creerMission() {
        if (sites.isEmpty()) {
            System.out.println("Aucun site");
            return;
        }

        // Site de départ
        System.out.println("--- Site de départ ---");
        for (int i = 0; i < sites.size(); i++) {
            System.out.println(i + " - " + sites.get(i).getNom());
        }
        System.out.print("Site départ : ");
        int a = scanner.nextInt();
        if (a < 0 || a >= sites.size()) {
            System.out.println("Choix invalide");
            return;
        }
        Site siteDepart = sites.get(a);

        // Site d'arrivée
        System.out.println("--- Site d'arrivée ---");
        for (int i = 0; i < sites.size(); i++) {
            System.out.println(i + " - " + sites.get(i).getNom());
        }
        System.out.print("Site arrivée : ");
        int b = scanner.nextInt();
        if (b < 0 || b >= sites.size() || b == a) {
            System.out.println("Choix invalide ou identique au départ");
            return;
        }

        // Priorité
        System.out.println("Priorité : 1-BASSE 2-MOYENNE 3-HAUTE 4-URGENTE");
        int p = scanner.nextInt();
        Priorite priorite;
        switch (p) {
            case 1: priorite = Priorite.BASSE; break;
            case 2: priorite = Priorite.MOYENNE; break;
            case 4: priorite = Priorite.URGENTE; break;
            default: priorite = Priorite.HAUTE;
        }

        // Consommer le stock
        Stock stock = siteDepart.getStock();
        if (stock == null || stock.getLots().isEmpty()) {
            System.out.println("Aucun stock disponible sur ce site !");
            return;
        }

        System.out.println("\n--- Produits disponibles sur " + siteDepart.getNom() + " ---");
        List<Lot> lots = stock.getLots();
        for (int i = 0; i < lots.size(); i++) {
            Lot lot = lots.get(i);
            System.out.println(i + " - " + lot.getProduit().getNom()
                + " | " + lot.getQuantite() + " " + lot.getProduit().getUnite());
        }

        System.out.print("Quel produit consommer ? (index) : ");
        int idx = scanner.nextInt();
        if (idx < 0 || idx >= lots.size()) {
            System.out.println("Choix invalide");
            return;
        }

        System.out.print("Quantité à consommer : ");
        double qteConsommee = scanner.nextDouble();

        Lot lotChoisi = lots.get(idx);
        if (qteConsommee > lotChoisi.getQuantite()) {
            System.out.println("Quantité insuffisante ! Disponible : " + lotChoisi.getQuantite());
            return;
        }

        stock.retirerQuantite(lotChoisi.getProduit(), qteConsommee);

        Mission m = new Mission(
            LocalDate.now(),
            LocalDate.now().plusDays(5),
            priorite,
            siteDepart
        );
        missions.add(m);

        // Vérifier rupture après consommation
        alerteService.detecterRupture(stock);

        System.out.println("\nMission créée !");
        System.out.println("De : " + siteDepart.getNom() + " → Vers : " + sites.get(b).getNom());
        System.out.println("Priorité : " + priorite);
        System.out.println(qteConsommee + " " + lotChoisi.getProduit().getUnite()
            + " de " + lotChoisi.getProduit().getNom() + " consommés du stock");
        System.out.println("Stock restant : " + lotChoisi.getQuantite() + " " + lotChoisi.getProduit().getUnite());
    }

    public static void voirMissions() {
        if (missions.isEmpty()) {
            System.out.println("Aucune mission");
            return;
        }
        System.out.println("\n--- MISSIONS ---");
        for (int i = 0; i < missions.size(); i++) {
            Mission m = missions.get(i);
            System.out.println(i + " | " + m.getStatut()
                + " | " + m.getPriorite()
                + " | " + m.getDateDebut() + " → " + m.getDateFin());
        }
    }

    public static void modifierMission() {
        if (missions.isEmpty()) {
            System.out.println("Aucune mission");
            return;
        }
        voirMissions();
        System.out.print("Choisir mission : ");
        int i = scanner.nextInt();

        // Vérification index
        if (i < 0 || i >= missions.size()) {
            System.out.println("Choix invalide");
            return;
        }

        Mission m = missions.get(i);
        System.out.println("1-PLANIFIEE 2-EN_COURS 3-TERMINEE 4-ANNULEE");
        int s = scanner.nextInt();
        switch (s) {
            case 1: m.setStatut(MissionStatus.PLANIFIEE); break;
            case 2: m.setStatut(MissionStatus.EN_COURS); break;
            case 3: m.setStatut(MissionStatus.TERMINEE); break;
            case 4: m.setStatut(MissionStatus.ANNULEE); break;
            default: System.out.println("Choix invalide"); return;
        }
        System.out.println("Mission mise à jour !");
    }

    // =====================================================
    // =================== ALERTES =========================
    // =====================================================
    public static void menuAlertes() {
        System.out.println("\n--- ALERTES ---");

        // Vérifier toutes les alertes sur tous les sites
        for (Site site : sites) {
            if (site.getStock() != null) {
                alerteService.detecterPeremption(site.getStock());
                alerteService.detecterRupture(site.getStock());
            }
        }
        for (Mission m : missions) {
            alerteService.detecterRetard(m);
        }

        List<Alerte> alertes = alerteService.getAlertes();
        if (alertes.isEmpty()) {
            System.out.println("Aucune alerte");
            return;
        }
        System.out.println(alertes.size() + " alerte(s) détectée(s) :");
        for (Alerte alerte : alertes) {
            System.out.println(" [" + alerte.getNiveau() + "] "
                + alerte.getType() + " - " + alerte.getMessage()
                + " (" + alerte.getDate() + ")");
        }
    }
}