package app;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import structure_geographique.*;
import stock.*;
import logistique.*;

public class MainSwing extends JFrame {

    // ── Shared state ────────────────────────────────────────────
    private List<Zone>    zones    = new ArrayList<Zone>();
    private List<Site>    sites;
    private List<Mission> missions = new ArrayList<Mission>();

    // ── Tab Geographie ──────────────────────────────────────────
    private JTextField    fZoneNom;
    private JTextField    fSiteNom, fSiteAdresse, fSiteCap, fSiteLat, fSiteLon;
    private JComboBox<String> cboDistA, cboDistB;
    private JLabel        lblDist;
    private DefaultTableModel mdlSites;

    // ── Tab Stock ───────────────────────────────────────────────
    private JTextField    fProdNom, fProdUnite, fProdQte;
    private JTextField    fProdJour, fProdMois, fProdAnnee;
    private JComboBox<String> cboProdCat, cboProdSite;
    private DefaultTableModel mdlStock;

    // ── Tab Missions ─────────────────────────────────────────────
    private JComboBox<String>  cboMissSite;
    private JComboBox<Integer> cboMissIdx;
    private JComboBox<String>  cboMissStat;
    private DefaultTableModel  mdlMiss;

    // ─────────────────────────────────────────────────────────────

    public MainSwing() {
        super("STOCK MASTER");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 660);
        setMinimumSize(new Dimension(720, 520));
        setLocationRelativeTo(null);

        sites = InitialisationData.initSites();

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Geographie", buildGeoTab());
        tabs.addTab("Stock",      buildStockTab());
        tabs.addTab("Missions",   buildMissTab());
        add(tabs);
    }

    /* ============================================================
       TAB 1 – GEOGRAPHIE
    ============================================================ */
    private JPanel buildGeoTab() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        // ── Zone form ────────────────────────────────────────
        JPanel pZone = titled("Ajouter une zone");
        pZone.setLayout(new GridBagLayout());
        fZoneNom = new JTextField(15);
        JButton btnAddZone = new JButton("Ajouter zone");
        addRow(pZone, 0, "Nom :", fZoneNom);
        addFull(pZone, 1, btnAddZone);

        // ── Site form ─────────────────────────────────────────
        JPanel pSite = titled("Ajouter un site");
        pSite.setLayout(new GridBagLayout());
        fSiteNom     = new JTextField(14);
        fSiteAdresse = new JTextField(14);
        fSiteCap     = new JTextField(7);
        fSiteLat     = new JTextField(7);
        fSiteLon     = new JTextField(7);
        JButton btnAddSite = new JButton("Ajouter site");
        addRow(pSite, 0, "Nom :",       fSiteNom);
        addRow(pSite, 1, "Adresse :",   fSiteAdresse);
        addRow(pSite, 2, "Capacite :",  fSiteCap);
        addRow(pSite, 3, "Latitude :",  fSiteLat);
        addRow(pSite, 4, "Longitude :", fSiteLon);
        addFull(pSite, 5, btnAddSite);

        JPanel forms = new JPanel(new GridLayout(1, 2, 10, 0));
        forms.add(pZone);
        forms.add(pSite);

        // ── Distance calculator ───────────────────────────────
        JPanel pDist = titled("Distance entre deux sites");
        pDist.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 6));
        cboDistA = new JComboBox<String>();
        cboDistB = new JComboBox<String>();
        lblDist  = new JLabel("—");
        JButton btnDist = new JButton("Calculer");
        pDist.add(new JLabel("Site A :"));
        pDist.add(cboDistA);
        pDist.add(new JLabel("  Site B :"));
        pDist.add(cboDistB);
        pDist.add(btnDist);
        pDist.add(lblDist);

        // ── Sites table ───────────────────────────────────────
        mdlSites = new DefaultTableModel(
                new Object[]{"Nom", "Adresse", "Capacite", "Latitude", "Longitude"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JScrollPane spSites = new JScrollPane(new JTable(mdlSites));
        spSites.setBorder(titled2("Sites enregistres"));

        JPanel center = new JPanel(new BorderLayout(4, 4));
        center.add(pDist,   BorderLayout.NORTH);
        center.add(spSites, BorderLayout.CENTER);

        root.add(forms,  BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);

        btnAddZone.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { onAddZone(); }
        });
        btnAddSite.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { onAddSite(); }
        });
        btnDist.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { onCalcDist(); }
        });

        refreshSiteTable();
        refreshSiteCombos();
        return root;
    }

    private void onAddZone() {
        String nom = fZoneNom.getText().trim();
        if (nom.isEmpty()) { err("Saisissez un nom de zone."); return; }
        Zone z = new Zone(nom, ZoneType.SECTEUR) {
            @Override public void addChild(Zone child) {}
            @Override public void removeChild(Zone child) {}
            @Override public List<Site> getAllSites() { return new ArrayList<Site>(); }
            @Override public double getStockTotal()   { return 0; }
        };
        zones.add(z);
        fZoneNom.setText("");
        JOptionPane.showMessageDialog(this, "Zone \"" + nom + "\" ajoutee !");
    }

    private void onAddSite() {
        String nom     = fSiteNom.getText().trim();
        String adresse = fSiteAdresse.getText().trim();
        String capS    = fSiteCap.getText().trim();
        String latS    = fSiteLat.getText().trim();
        String lonS    = fSiteLon.getText().trim();
        if (nom.isEmpty() || adresse.isEmpty() || capS.isEmpty()
                || latS.isEmpty() || lonS.isEmpty()) {
            err("Tous les champs sont requis."); return;
        }
        double cap, lat, lon;
        try {
            cap = Double.parseDouble(capS);
            lat = Double.parseDouble(latS);
            lon = Double.parseDouble(lonS);
        } catch (NumberFormatException ex) {
            err("Capacite, Latitude et Longitude doivent etre des nombres."); return;
        }
        Site site = new Site(nom, adresse, cap, new GeoPoint(lat, lon));
        site.setStock(new Stock());
        sites.add(site);
        fSiteNom.setText(""); fSiteAdresse.setText("");
        fSiteCap.setText(""); fSiteLat.setText(""); fSiteLon.setText("");
        refreshSiteTable();
        refreshSiteCombos();
        JOptionPane.showMessageDialog(this, "Site \"" + nom + "\" ajoute !");
    }

    private void onCalcDist() {
        int a = cboDistA.getSelectedIndex();
        int b = cboDistB.getSelectedIndex();
        if (a < 0 || b < 0 || sites.size() < 2) {
            err("Selectionnez deux sites."); return;
        }
        double d = haversine(sites.get(a).getCoordonnees(), sites.get(b).getCoordonnees());
        lblDist.setText(String.format("%.2f km", d));
    }

    private void refreshSiteTable() {
        mdlSites.setRowCount(0);
        for (Site s : sites) {
            mdlSites.addRow(new Object[]{
                    s.getNom(), s.getAdresse(), s.getCapacite(),
                    s.getCoordonnees().getLatitude(), s.getCoordonnees().getLongitude()
            });
        }
    }

    private void refreshSiteCombos() {
        refreshCombo(cboDistA);
        refreshCombo(cboDistB);
        refreshCombo(cboProdSite);
        refreshCombo(cboMissSite);
    }

    private void refreshCombo(JComboBox<String> cbo) {
        if (cbo == null) return;
        int sel = cbo.getSelectedIndex();
        cbo.removeAllItems();
        for (Site s : sites) cbo.addItem(s.getNom());
        if (sel >= 0 && sel < cbo.getItemCount()) cbo.setSelectedIndex(sel);
    }

    /* ============================================================
       TAB 2 – STOCK
    ============================================================ */
    private JPanel buildStockTab() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel form = titled("Ajouter un produit");
        form.setLayout(new GridBagLayout());

        fProdNom   = new JTextField(14);
        fProdUnite = new JTextField(8);
        fProdQte   = new JTextField(8);
        fProdJour  = new JTextField(4);
        fProdMois  = new JTextField(4);
        fProdAnnee = new JTextField(6);
        cboProdCat  = new JComboBox<String>(
                new String[]{"ALIMENTAIRE", "MEDICAL", "HYGIENE", "EQUIPEMENT"});
        cboProdSite = new JComboBox<String>();
        for (Site s : sites) cboProdSite.addItem(s.getNom());

        addRow(form, 0, "Nom :",       fProdNom);
        addRow(form, 1, "Unite :",     fProdUnite);
        addRow(form, 2, "Categorie :", cboProdCat);
        addRow(form, 3, "Quantite :",  fProdQte);
        addRow(form, 4, "Site :",      cboProdSite);

        // Expiration: three text fields inline
        GridBagConstraints gl = new GridBagConstraints();
        gl.insets = new Insets(4, 6, 4, 6);
        gl.gridx = 0; gl.gridy = 5; gl.anchor = GridBagConstraints.WEST;
        form.add(new JLabel("Expiration (J/M/A) :"), gl);
        JPanel pExp = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pExp.add(fProdJour);  pExp.add(new JLabel("/"));
        pExp.add(fProdMois);  pExp.add(new JLabel("/"));
        pExp.add(fProdAnnee);
        GridBagConstraints gf = new GridBagConstraints();
        gf.insets = new Insets(4, 0, 4, 6);
        gf.gridx = 1; gf.gridy = 5;
        gf.fill = GridBagConstraints.HORIZONTAL; gf.weightx = 1;
        form.add(pExp, gf);

        JButton btnAdd = new JButton("Ajouter produit");
        addFull(form, 6, btnAdd);

        mdlStock = new DefaultTableModel(
                new Object[]{"Site", "Produit", "Categorie", "Unite", "Quantite", "Expiration"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JScrollPane sp = new JScrollPane(new JTable(mdlStock));
        sp.setBorder(titled2("Produits en stock"));

        root.add(form, BorderLayout.NORTH);
        root.add(sp,   BorderLayout.CENTER);

        btnAdd.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { onAddProduit(); }
        });

        refreshStockTable();
        return root;
    }

    private void onAddProduit() {
        String nom    = fProdNom.getText().trim();
        String unite  = fProdUnite.getText().trim();
        String qteS   = fProdQte.getText().trim();
        String jourS  = fProdJour.getText().trim();
        String moisS  = fProdMois.getText().trim();
        String anneeS = fProdAnnee.getText().trim();
        int sIdx = cboProdSite.getSelectedIndex();

        if (nom.isEmpty() || unite.isEmpty() || qteS.isEmpty()
                || jourS.isEmpty() || moisS.isEmpty() || anneeS.isEmpty()) {
            err("Tous les champs sont requis."); return;
        }
        if (sIdx < 0 || sIdx >= sites.size()) { err("Selectionnez un site."); return; }

        double qte; int jour, mois, annee;
        try {
            qte   = Double.parseDouble(qteS);
            jour  = Integer.parseInt(jourS);
            mois  = Integer.parseInt(moisS);
            annee = Integer.parseInt(anneeS);
        } catch (NumberFormatException ex) {
            err("Quantite et date doivent etre des nombres."); return;
        }

        CategorieProduit cat;
        switch (cboProdCat.getSelectedIndex()) {
            case 1:  cat = CategorieProduit.MEDICAL;    break;
            case 2:  cat = CategorieProduit.HYGIENE;    break;
            case 3:  cat = CategorieProduit.EQUIPEMENT; break;
            default: cat = CategorieProduit.ALIMENTAIRE;
        }

        LocalDate exp;
        try { exp = LocalDate.of(annee, mois, jour); }
        catch (Exception ex) { err("Date invalide (verifiez jour/mois/annee)."); return; }

        Produit p = new Produit(nom, cat, unite);
        sites.get(sIdx).getStock().ajouterLot(new Lot(p, exp, qte));

        fProdNom.setText(""); fProdUnite.setText(""); fProdQte.setText("");
        fProdJour.setText(""); fProdMois.setText(""); fProdAnnee.setText("");

        refreshStockTable();
        JOptionPane.showMessageDialog(this,
                "Produit \"" + nom + "\" ajoute a " + sites.get(sIdx).getNom() + " !");
    }

    private void refreshStockTable() {
        mdlStock.setRowCount(0);
        for (Site site : sites) {
            if (site.getStock() == null) continue;
            for (Lot lot : site.getStock().getLots()) {
                mdlStock.addRow(new Object[]{
                        site.getNom(),
                        lot.getProduit().getNom(),
                        lot.getProduit().getCategorie(),
                        lot.getProduit().getUnite(),
                        lot.getQuantite(),
                        lot.getDateExpiration()
                });
            }
        }
    }

    /* ============================================================
       TAB 3 – MISSIONS
    ============================================================ */
    private JPanel buildMissTab() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        // ── Create form ───────────────────────────────────────
        JPanel pCreate = titled("Creer une mission");
        pCreate.setLayout(new GridBagLayout());
        cboMissSite = new JComboBox<String>();
        for (Site s : sites) cboMissSite.addItem(s.getNom());
        JButton btnCreate = new JButton("Creer mission");
        addRow(pCreate, 0, "Site depart :", cboMissSite);
        addFull(pCreate, 1, btnCreate);

        // ── Modify form ───────────────────────────────────────
        JPanel pModif = titled("Modifier une mission");
        pModif.setLayout(new GridBagLayout());
        cboMissIdx  = new JComboBox<Integer>();
        cboMissStat = new JComboBox<String>(
                new String[]{"PLANIFIEE", "EN_COURS", "TERMINEE"});
        JButton btnModif = new JButton("Modifier statut");
        addRow(pModif, 0, "Mission # :",      cboMissIdx);
        addRow(pModif, 1, "Nouveau statut :",  cboMissStat);
        addFull(pModif, 2, btnModif);

        JPanel forms = new JPanel(new GridLayout(1, 2, 10, 0));
        forms.add(pCreate);
        forms.add(pModif);

        mdlMiss = new DefaultTableModel(
                new Object[]{"#", "Statut", "Priorite", "Debut", "Fin"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JScrollPane sp = new JScrollPane(new JTable(mdlMiss));
        sp.setBorder(titled2("Missions"));

        root.add(forms, BorderLayout.NORTH);
        root.add(sp,    BorderLayout.CENTER);

        btnCreate.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { onCreateMission(); }
        });
        btnModif.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { onModifMission(); }
        });

        return root;
    }

    private void onCreateMission() {
        int idx = cboMissSite.getSelectedIndex();
        if (idx < 0 || idx >= sites.size()) { err("Selectionnez un site."); return; }
        Mission m = new Mission(
                LocalDate.now(), LocalDate.now().plusDays(5),
                Priorite.HAUTE, sites.get(idx));
        missions.add(m);
        refreshMissTable();
        JOptionPane.showMessageDialog(this, "Mission creee !");
    }

    private void onModifMission() {
        int idx = cboMissIdx.getSelectedIndex();
        if (idx < 0 || idx >= missions.size()) { err("Selectionnez une mission."); return; }
        MissionStatus st;
        switch (cboMissStat.getSelectedIndex()) {
            case 1:  st = MissionStatus.EN_COURS;  break;
            case 2:  st = MissionStatus.TERMINEE;  break;
            default: st = MissionStatus.PLANIFIEE;
        }
        missions.get(idx).setStatut(st);
        refreshMissTable();
        JOptionPane.showMessageDialog(this, "Statut mis a jour !");
    }

    private void refreshMissTable() {
        mdlMiss.setRowCount(0);
        cboMissIdx.removeAllItems();
        for (int i = 0; i < missions.size(); i++) {
            Mission m = missions.get(i);
            mdlMiss.addRow(new Object[]{
                    i, m.getStatut(), m.getPriorite(),
                    m.getDateDebut(), m.getDateFin()
            });
            cboMissIdx.addItem(i);
        }
    }

    /* ============================================================
       HELPERS
    ============================================================ */
    private static double haversine(GeoPoint a, GeoPoint b) {
        double R    = 6371;
        double dLat = Math.toRadians(b.getLatitude()  - a.getLatitude());
        double dLon = Math.toRadians(b.getLongitude() - a.getLongitude());
        double lat1 = Math.toRadians(a.getLatitude());
        double lat2 = Math.toRadians(b.getLatitude());
        double x    = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                    + Math.cos(lat1) * Math.cos(lat2)
                    * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(x), Math.sqrt(1 - x));
    }

    private void err(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    private static void addRow(JPanel p, int row, String label, JComponent field) {
        GridBagConstraints gl = new GridBagConstraints();
        gl.insets = new Insets(4, 6, 4, 6);
        gl.gridx = 0; gl.gridy = row;
        gl.anchor = GridBagConstraints.WEST;
        p.add(new JLabel(label), gl);
        GridBagConstraints gf = new GridBagConstraints();
        gf.insets = new Insets(4, 0, 4, 6);
        gf.gridx = 1; gf.gridy = row;
        gf.fill = GridBagConstraints.HORIZONTAL;
        gf.weightx = 1;
        p.add(field, gf);
    }

    private static void addFull(JPanel p, int row, JComponent comp) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.gridx = 0; g.gridy = row;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        p.add(comp, g);
    }

    private static JPanel titled(String title) {
        JPanel p = new JPanel();
        p.setBorder(BorderFactory.createTitledBorder(title));
        return p;
    }

    private static Border titled2(String title) {
        return BorderFactory.createTitledBorder(title);
    }

    /* ============================================================
       MAIN
    ============================================================ */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                new MainSwing().setVisible(true);
            }
        });
    }
}
