package app;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

import structure_geographique.*;
import stock.*;
import logistique.*;
import alerting.*;

public class MainSwingFork extends JFrame {

    // ── Shared state ────────────────────────────────────────────
    private List<Zone>    zones    = new ArrayList<>();
    private List<Site>    sites;
    private List<Mission> missions = new ArrayList<>();
    private AlerteService alerteService = new AlerteService();

    // ── Settings ────────────────────────────────────────────────
    private boolean unitIsM3 = true;
    private final Map<String, String> catDisplayNames = new LinkedHashMap<>();
    private final List<String> productUnits = new ArrayList<>(
            Arrays.asList("kg", "L", "m³", "boite", "unite", "palette"));

    // ── Tab Geographie ──────────────────────────────────────────
    private JTextField    fZoneNom;
    private JTextField    fSiteNom, fSiteAdresse, fSiteCap, fSiteLat, fSiteLon;
    private JComboBox<String> cboDistA, cboDistB;
    private JLabel        lblDist;
    private DefaultTableModel mdlSites;

    // ── Tab Stock ───────────────────────────────────────────────
    private JTextField    fProdNom, fProdQte;
    private JTextField    fProdJour, fProdMois, fProdAnnee;
    private JComboBox<String> cboProdCat, cboProdSite, cboProdUnite;
    private DefaultTableModel mdlStock;

    // ── Tab Missions ─────────────────────────────────────────────
    private JComboBox<String>  cboMissSite;
    private JComboBox<Integer> cboMissIdx;
    private JComboBox<String>  cboMissStat;
    private DefaultTableModel  mdlMiss;

    // ── Tab Alertes ──────────────────────────────────────────────
    private DefaultTableModel mdlAlertes;

    // ── Tab Carte ────────────────────────────────────────────────
    private MapPanelFork      mapPanel;
    private JLabel            mapInfoLabel;
    private JComboBox<String> cboZoneEdit;
    private int               waypointCount = 0;

    // Carte right panel widgets
    private JComboBox<String>  cboPathFrom, cboPathTo;
    private JLabel             lblPathResult;
    private JTextArea          taPathDetail;
    private DefaultTableModel  mdlRoutes;

    // ── Accessibility toolbar buttons (wired after mapPanel exists)
    private JButton btnA, btnAp, btnApp;

    // ── Settings sub-tab refs ────────────────────────────────────
    private JRadioButton radM3, radL;
    private DefaultTableModel mdlCatNames;

    // ─────────────────────────────────────────────────────────────

    public MainSwingFork() {
        super("STOCK MASTER — Fork");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 760);
        setMinimumSize(new Dimension(860, 580));
        setLocationRelativeTo(null);

        catDisplayNames.put("ALIMENTAIRE", "Alimentaire");
        catDisplayNames.put("MEDICAL",     "Medical");
        catDisplayNames.put("HYGIENE",     "Hygiene");
        catDisplayNames.put("EQUIPEMENT",  "Equipement");

        sites = InitialisationData.initSites();

        // ── Global accessibility top bar ────────────────────────
        btnA   = new JButton("A");
        btnAp  = new JButton("A+");
        btnApp = new JButton("A++");
        btnA.setToolTipText("Police normale");
        btnAp.setToolTipText("Police grande");
        btnApp.setToolTipText("Police tres grande");

        JComboBox<String> cboUnit = new JComboBox<>(new String[]{"m³", "L"});
        cboUnit.setToolTipText("Unité de capacité globale");

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        topBar.setBorder(BorderFactory.createEtchedBorder());
        topBar.add(new JLabel("Taille:"));
        topBar.add(btnA); topBar.add(btnAp); topBar.add(btnApp);
        topBar.add(new JSeparator(SwingConstants.VERTICAL));
        topBar.add(new JLabel("Unité:"));
        topBar.add(cboUnit);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Geographie", buildGeoTab());
        tabs.addTab("Stock",      buildStockTab());
        tabs.addTab("Missions",   buildMissTab());
        tabs.addTab("Alertes",    buildAlertesTab());
        tabs.addTab("Carte",      buildCarteTab());
        tabs.addTab("Parametres", buildParamTab());

        // Refresh map when switching to Carte tab (index 4)
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedIndex() == 4) refreshMap();
        });

        add(topBar, BorderLayout.NORTH);
        add(tabs,   BorderLayout.CENTER);

        // Wire accessibility buttons (mapPanel now created)
        btnA.addActionListener(e -> {
            if (mapPanel != null) mapPanel.setFontScale(1.0f);
        });
        btnAp.addActionListener(e -> {
            if (mapPanel != null) mapPanel.setFontScale(1.3f);
        });
        btnApp.addActionListener(e -> {
            if (mapPanel != null) mapPanel.setFontScale(1.6f);
        });

        cboUnit.addActionListener(e -> {
            unitIsM3 = cboUnit.getSelectedIndex() == 0;
            if (mapPanel != null) mapPanel.setUnitIsM3(unitIsM3);
            if (radM3 != null) { if (unitIsM3) radM3.setSelected(true); else radL.setSelected(true); }
            refreshStockTable();
        });

        // ── Keyboard shortcuts ──────────────────────────────────
        JRootPane rp = getRootPane();
        for (int i = 0; i < Math.min(tabs.getTabCount(), 6); i++) {
            final int idx = i;
            rp.registerKeyboardAction(e -> tabs.setSelectedIndex(idx),
                    KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, InputEvent.CTRL_DOWN_MASK),
                    JComponent.WHEN_IN_FOCUSED_WINDOW);
        }
        rp.registerKeyboardAction(e -> { if (mapPanel != null) mapPanel.setEditMode(MapPanelFork.EditMode.NORMAL); },
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        rp.registerKeyboardAction(e -> refreshMap(),
                KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        rp.registerKeyboardAction(e -> { refreshMap(); if (mapPanel != null) mapPanel.fitView(); },
                KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        rp.registerKeyboardAction(e -> {
            tabs.setSelectedIndex(0);
            if (fSiteNom != null) fSiteNom.requestFocusInWindow();
        },
                KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /* ============================================================
       TAB 1 – GEOGRAPHIE
    ============================================================ */
    private JPanel buildGeoTab() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel pZone = titled("Ajouter une zone");
        pZone.setLayout(new GridBagLayout());
        fZoneNom = new JTextField(15);
        JButton btnAddZone = new JButton("Ajouter zone");
        addRow(pZone, 0, "Nom :", fZoneNom);
        addFull(pZone, 1, btnAddZone);

        JPanel pSite = titled("Ajouter un site (seul Nom requis)");
        pSite.setLayout(new GridBagLayout());
        fSiteNom     = new JTextField(14);
        fSiteAdresse = new JTextField(14);
        fSiteCap     = new JTextField(7);
        fSiteLat     = new JTextField(7);
        fSiteLon     = new JTextField(7);
        JButton btnAddSite = new JButton("Ajouter site");
        addRow(pSite, 0, "Nom * :",      fSiteNom);
        addRow(pSite, 1, "Adresse :",    fSiteAdresse);
        addRow(pSite, 2, "Capacite :",   fSiteCap);
        addRow(pSite, 3, "Latitude :",   fSiteLat);
        addRow(pSite, 4, "Longitude :",  fSiteLon);
        addFull(pSite, 5, btnAddSite);

        JPanel forms = new JPanel(new GridLayout(1, 2, 10, 0));
        forms.add(pZone);
        forms.add(pSite);

        JPanel pDist = titled("Distance entre deux sites");
        pDist.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 6));
        cboDistA = new JComboBox<>();
        cboDistB = new JComboBox<>();
        lblDist  = new JLabel("—");
        JButton btnDist = new JButton("Calculer");
        pDist.add(new JLabel("Site A :")); pDist.add(cboDistA);
        pDist.add(new JLabel("  Site B :")); pDist.add(cboDistB);
        pDist.add(btnDist); pDist.add(lblDist);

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

        btnAddZone.addActionListener(e -> onAddZone());
        btnAddSite.addActionListener(e -> onAddSite());
        btnDist.addActionListener(e -> onCalcDist());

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
            @Override public List<Site> getAllSites() { return new ArrayList<>(); }
            @Override public double getStockTotal()   { return 0; }
        };
        zones.add(z);
        fZoneNom.setText("");
        if (cboZoneEdit != null) cboZoneEdit.addItem(nom);
        JOptionPane.showMessageDialog(this, "Zone \"" + nom + "\" ajoutee !");
    }

    private void onAddSite() {
        String nom     = fSiteNom.getText().trim();
        if (nom.isEmpty()) { err("Le nom est requis."); return; }

        String adresse = fSiteAdresse.getText().trim();
        if (adresse.isEmpty()) adresse = "—";

        String capS = fSiteCap.getText().trim();
        double cap;
        if (capS.isEmpty()) {
            cap = 100.0;
        } else {
            try { cap = Double.parseDouble(capS.replace(',', '.')); }
            catch (NumberFormatException ex) { err("Capacite doit etre un nombre."); return; }
        }

        String latS = fSiteLat.getText().trim();
        String lonS = fSiteLon.getText().trim();
        double lat, lon;
        if (latS.isEmpty() || lonS.isEmpty()) {
            double[] center = (mapPanel != null) ? mapPanel.getMapCenterLatLon() : new double[]{0,0};
            lat = center[0]; lon = center[1];
        } else {
            try {
                lat = Double.parseDouble(latS.replace(',', '.'));
                lon = Double.parseDouble(lonS.replace(',', '.'));
            } catch (NumberFormatException ex) {
                err("Latitude et Longitude doivent etre des nombres."); return;
            }
        }

        Site site = new Site(nom, adresse, cap, new GeoPoint(lat, lon));
        site.setStock(new Stock());
        sites.add(site);
        fSiteNom.setText(""); fSiteAdresse.setText("");
        fSiteCap.setText(""); fSiteLat.setText(""); fSiteLon.setText("");
        refreshSiteTable();
        refreshSiteCombos();
        refreshPathCombos();
        refreshMap();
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
                    s.getNom(), s.getAdresse(),
                    formatCapacity(s.getCapacite(), unitIsM3),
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

    private void refreshPathCombos() {
        if (cboPathFrom == null || cboPathTo == null) return;
        String selFrom = (String) cboPathFrom.getSelectedItem();
        String selTo   = (String) cboPathTo.getSelectedItem();
        cboPathFrom.removeAllItems();
        cboPathTo.removeAllItems();
        for (Site s : sites) { cboPathFrom.addItem(s.getNom()); cboPathTo.addItem(s.getNom()); }
        if (selFrom != null) cboPathFrom.setSelectedItem(selFrom);
        if (selTo   != null) cboPathTo.setSelectedItem(selTo);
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
        fProdQte   = new JTextField(8);
        fProdJour  = new JTextField(4);
        fProdMois  = new JTextField(4);
        fProdAnnee = new JTextField(6);

        cboProdUnite = new JComboBox<>(productUnits.toArray(new String[0]));
        cboProdUnite.setEditable(true);

        cboProdCat  = new JComboBox<>(catDisplayNames.values().toArray(new String[0]));
        cboProdSite = new JComboBox<>();
        for (Site s : sites) cboProdSite.addItem(s.getNom());

        addRow(form, 0, "Nom :",       fProdNom);
        addRow(form, 1, "Unite :",     cboProdUnite);
        addRow(form, 2, "Categorie :", cboProdCat);
        addRow(form, 3, "Quantite :",  fProdQte);
        addRow(form, 4, "Site :",      cboProdSite);

        GridBagConstraints gl = new GridBagConstraints();
        gl.insets = new Insets(4, 6, 4, 6);
        gl.gridx = 0; gl.gridy = 5; gl.anchor = GridBagConstraints.WEST;
        form.add(new JLabel("Expiration (J/M/A) :"), gl);
        JPanel pExp = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pExp.add(fProdJour); pExp.add(new JLabel("/"));
        pExp.add(fProdMois); pExp.add(new JLabel("/"));
        pExp.add(fProdAnnee);
        GridBagConstraints gf2 = new GridBagConstraints();
        gf2.insets = new Insets(4, 0, 4, 6); gf2.gridx = 1; gf2.gridy = 5;
        gf2.fill = GridBagConstraints.HORIZONTAL; gf2.weightx = 1;
        form.add(pExp, gf2);

        JButton btnAdd = new JButton("Ajouter produit");
        addFull(form, 6, btnAdd);

        mdlStock = new DefaultTableModel(
                new Object[]{"Site", "Produit", "Categorie", "Unite", "Quantite",
                             "Expiration", "Occupation %"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JScrollPane sp = new JScrollPane(new JTable(mdlStock));
        sp.setBorder(titled2("Produits en stock"));

        root.add(form, BorderLayout.NORTH);
        root.add(sp,   BorderLayout.CENTER);

        btnAdd.addActionListener(e -> onAddProduit());
        refreshStockTable();
        return root;
    }

    private void onAddProduit() {
        String nom    = fProdNom.getText().trim();
        Object uniteObj = cboProdUnite.getEditor().getItem();
        String unite  = uniteObj != null ? uniteObj.toString().trim() : "";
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

        String[] catKeys = catDisplayNames.keySet().toArray(new String[0]);
        int catIdx = cboProdCat.getSelectedIndex();
        CategorieProduit cat;
        String catKey = (catIdx >= 0 && catIdx < catKeys.length) ? catKeys[catIdx] : "ALIMENTAIRE";
        switch (catKey) {
            case "MEDICAL":    cat = CategorieProduit.MEDICAL;    break;
            case "HYGIENE":    cat = CategorieProduit.HYGIENE;    break;
            case "EQUIPEMENT": cat = CategorieProduit.EQUIPEMENT; break;
            default:           cat = CategorieProduit.ALIMENTAIRE;
        }

        LocalDate exp;
        try { exp = LocalDate.of(annee, mois, jour); }
        catch (Exception ex) { err("Date invalide (verifiez jour/mois/annee)."); return; }

        Produit p = new Produit(nom, cat, unite);
        sites.get(sIdx).getStock().ajouterLot(new Lot(p, exp, qte));

        fProdNom.setText(""); fProdQte.setText("");
        fProdJour.setText(""); fProdMois.setText(""); fProdAnnee.setText("");

        refreshStockTable();
        refreshMap();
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
                        catDisplayNames.getOrDefault(lot.getProduit().getCategorie().name(),
                                lot.getProduit().getCategorie().name()),
                        lot.getProduit().getUnite(),
                        lot.getQuantite(),
                        lot.getDateExpiration(),
                        String.format("%.1f%%", site.getTauxOccupation())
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

        JPanel pCreate = titled("Creer une mission");
        pCreate.setLayout(new GridBagLayout());
        cboMissSite = new JComboBox<>();
        for (Site s : sites) cboMissSite.addItem(s.getNom());
        JButton btnCreate = new JButton("Creer mission");
        addRow(pCreate, 0, "Site depart :", cboMissSite);
        addFull(pCreate, 1, btnCreate);

        JPanel pModif = titled("Modifier une mission");
        pModif.setLayout(new GridBagLayout());
        cboMissIdx  = new JComboBox<>();
        cboMissStat = new JComboBox<>(new String[]{"PLANIFIEE", "EN_COURS", "TERMINEE"});
        JButton btnModif = new JButton("Modifier statut");
        addRow(pModif, 0, "Mission # :",     cboMissIdx);
        addRow(pModif, 1, "Nouveau statut :", cboMissStat);
        addFull(pModif, 2, btnModif);

        JPanel forms = new JPanel(new GridLayout(1, 2, 10, 0));
        forms.add(pCreate); forms.add(pModif);

        mdlMiss = new DefaultTableModel(
                new Object[]{"#", "Statut", "Priorite", "Debut", "Fin"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JScrollPane sp = new JScrollPane(new JTable(mdlMiss));
        sp.setBorder(titled2("Missions"));

        root.add(forms, BorderLayout.NORTH);
        root.add(sp,    BorderLayout.CENTER);

        btnCreate.addActionListener(e -> onCreateMission());
        btnModif.addActionListener(e -> onModifMission());
        return root;
    }

    private void onCreateMission() {
        int idx = cboMissSite.getSelectedIndex();
        if (idx < 0 || idx >= sites.size()) { err("Selectionnez un site."); return; }
        Mission m = new Mission(LocalDate.now(), LocalDate.now().plusDays(5),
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
       TAB 4 – ALERTES
    ============================================================ */
    private JPanel buildAlertesTab() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        toolbar.setBorder(BorderFactory.createEtchedBorder());
        JButton btnDetectAll  = new JButton("Analyser tous les sites");
        JButton btnDetectMiss = new JButton("Analyser missions");
        JButton btnClear      = new JButton("Effacer la liste");
        toolbar.add(btnDetectAll); toolbar.add(btnDetectMiss); toolbar.add(btnClear);

        mdlAlertes = new DefaultTableModel(
                new Object[]{"Type", "Niveau", "Zone", "Message", "Date"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tableAlertes = new JTable(mdlAlertes);
        tableAlertes.getColumnModel().getColumn(3).setPreferredWidth(300);
        JScrollPane sp = new JScrollPane(tableAlertes);
        sp.setBorder(titled2("Alertes detectees"));

        root.add(toolbar, BorderLayout.NORTH);
        root.add(sp,      BorderLayout.CENTER);

        btnDetectAll.addActionListener(e -> {
            for (Site site : sites) {
                if (site.getStock() != null) {
                    alerteService.detecterPeremption(site.getStock());
                    alerteService.detecterRupture(site.getStock());
                }
            }
            refreshAlertesTable();
            JOptionPane.showMessageDialog(this,
                    alerteService.getAlertes().size() + " alerte(s) au total.");
        });
        btnDetectMiss.addActionListener(e -> {
            for (Mission m : missions) alerteService.detecterRetard(m);
            refreshAlertesTable();
            JOptionPane.showMessageDialog(this, "Missions analysees.");
        });
        btnClear.addActionListener(e -> {
            alerteService = new AlerteService();
            refreshAlertesTable();
        });

        return root;
    }

    private void refreshAlertesTable() {
        mdlAlertes.setRowCount(0);
        for (Alerte a : alerteService.getAlertes()) {
            String zone = a.getZone() != null ? a.getZone().getNom() : "—";
            mdlAlertes.addRow(new Object[]{
                    a.getType(), a.getNiveau(), zone, a.getMessage(), a.getDate()
            });
        }
    }

    /* ============================================================
       TAB 5 – CARTE
    ============================================================ */
    private JPanel buildCarteTab() {
        JPanel root = new JPanel(new BorderLayout(0, 0));

        // ── Toolbar row 1 ─────────────────────────────────────────
        JPanel tb1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        tb1.setBorder(BorderFactory.createEtchedBorder());
        JButton btnRefresh = new JButton("Rafraichir");
        JButton btnFit     = new JButton("Ajuster vue");
        JCheckBox chkOcc   = new JCheckBox("Occupation", true);
        JCheckBox chkZones = new JCheckBox("Zones", true);
        JButton btnBg      = new JButton("Fond...");
        JButton btnBgClear = new JButton("- Fond");
        tb1.add(btnRefresh); tb1.add(btnFit);
        tb1.add(new JSeparator(SwingConstants.VERTICAL));
        tb1.add(chkOcc); tb1.add(chkZones);
        tb1.add(new JSeparator(SwingConstants.VERTICAL));
        tb1.add(btnBg); tb1.add(btnBgClear);

        // ── Toolbar row 2: edit modes ──────────────────────────────
        JPanel tb2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        tb2.setBackground(new Color(245, 245, 252));
        JButton btnModeNormal  = new JButton("Normal");
        JButton btnModeCreate  = new JButton("+ Site");
        JButton btnModeWp      = new JButton("+ Noeud");
        JButton btnModeMove    = new JButton("Deplacer");
        JButton btnModeRoute   = new JButton("Route");
        JButton btnClearRoutes = new JButton("Eff. routes");
        JButton btnModePoly    = new JButton("Polygone zone");
        cboZoneEdit            = new JComboBox<>();
        for (Zone z : zones) cboZoneEdit.addItem(z.getNom());
        JButton btnPolyEnd     = new JButton("Terminer");
        JButton btnPolyClear   = new JButton("Eff. poly");
        btnPolyEnd.setEnabled(false); btnPolyClear.setEnabled(false);
        btnModeNormal.setFont(btnModeNormal.getFont().deriveFont(Font.BOLD));

        tb2.add(new JLabel("Mode:"));
        tb2.add(btnModeNormal); tb2.add(btnModeCreate); tb2.add(btnModeWp);
        tb2.add(btnModeMove);   tb2.add(btnModeRoute);  tb2.add(btnClearRoutes);
        tb2.add(new JSeparator(SwingConstants.VERTICAL));
        tb2.add(btnModePoly); tb2.add(cboZoneEdit);
        tb2.add(btnPolyEnd);  tb2.add(btnPolyClear);

        JPanel tbPanel = new JPanel(new GridLayout(2, 1, 0, 0));
        tbPanel.add(tb1); tbPanel.add(tb2);

        // ── Map ────────────────────────────────────────────────────
        mapPanel = new MapPanelFork(sites, zones);
        mapPanel.setUnitIsM3(unitIsM3);
        mapPanel.setPreferredSize(new Dimension(700, 500));
        mapPanel.setOnCreateSiteAt(ll -> showCreateSiteDialog(ll[0], ll[1]));

        mapInfoLabel = new JLabel(
                "<html><font color='gray'><i>Cliquez sur un site</i></font></html>");
        mapInfoLabel.setBorder(new EmptyBorder(4, 8, 4, 8));
        mapPanel.setInfoLabel(mapInfoLabel);

        // ── Right panel ────────────────────────────────────────────
        JPanel rightPanel = buildCarteRightPanel();
        rightPanel.setMinimumSize(new Dimension(180, 0));
        rightPanel.setPreferredSize(new Dimension(230, 0));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, mapPanel, rightPanel);
        split.setResizeWeight(0.8);
        split.setDividerLocation(0.8);

        JPanel south = new JPanel(new BorderLayout());
        south.add(mapInfoLabel, BorderLayout.CENTER);
        south.add(buildLegend(), BorderLayout.EAST);

        root.add(tbPanel, BorderLayout.NORTH);
        root.add(split,   BorderLayout.CENTER);
        root.add(south,   BorderLayout.SOUTH);

        // ── Waypoint callback ──────────────────────────────────────
        mapPanel.setOnCreateWaypointAt(ll -> {
            String defaultName = "N" + String.format("%02d", ++waypointCount);
            String name = (String) JOptionPane.showInputDialog(
                    this, "Nom du noeud routier:", "Nouveau noeud",
                    JOptionPane.PLAIN_MESSAGE, null, null, defaultName);
            if (name == null || name.trim().isEmpty()) { waypointCount--; return; }
            Site wp = new Site(name.trim(), "Noeud routier", 1.0, new GeoPoint(ll[0], ll[1]));
            sites.add(wp);
            mapPanel.markAsWaypoint(wp);
            refreshSiteTable(); refreshSiteCombos(); refreshPathCombos(); refreshMap();
        });

        // ── Listeners ──────────────────────────────────────────────
        btnRefresh.addActionListener(e -> refreshMap());
        btnFit.addActionListener(e -> { refreshMap(); mapPanel.fitView(); });
        chkOcc.addActionListener(e -> mapPanel.setShowOccupation(chkOcc.isSelected()));
        chkZones.addActionListener(e -> mapPanel.setShowZoneBubbles(chkZones.isSelected()));

        btnBg.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                    "Images (JPG, PNG, GIF, BMP)", "jpg", "jpeg", "png", "gif", "bmp"));
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    BufferedImage img = ImageIO.read(fc.getSelectedFile());
                    if (img == null) { err("Format d'image non reconnu."); return; }
                    mapPanel.setBgImage(img);
                } catch (Exception ex) {
                    err("Impossible de charger l'image : " + ex.getMessage());
                }
            }
        });
        btnBgClear.addActionListener(e -> mapPanel.setBgImage(null));

        JButton[] modeBtns = {btnModeNormal, btnModeCreate, btnModeWp,
                              btnModeMove, btnModeRoute, btnModePoly};

        btnModeNormal.addActionListener(e -> {
            activateModeButton(btnModeNormal, modeBtns);
            btnPolyEnd.setEnabled(false); btnPolyClear.setEnabled(false);
            mapPanel.setEditMode(MapPanelFork.EditMode.NORMAL);
        });
        btnModeCreate.addActionListener(e -> {
            activateModeButton(btnModeCreate, modeBtns);
            btnPolyEnd.setEnabled(false); btnPolyClear.setEnabled(false);
            mapPanel.setEditMode(MapPanelFork.EditMode.CREATE_SITE);
        });
        btnModeWp.addActionListener(e -> {
            activateModeButton(btnModeWp, modeBtns);
            btnPolyEnd.setEnabled(false); btnPolyClear.setEnabled(false);
            mapPanel.setEditMode(MapPanelFork.EditMode.CREATE_WAYPOINT);
        });
        btnModeMove.addActionListener(e -> {
            activateModeButton(btnModeMove, modeBtns);
            btnPolyEnd.setEnabled(false); btnPolyClear.setEnabled(false);
            mapPanel.setEditMode(MapPanelFork.EditMode.MOVE_SITE);
        });
        btnModeRoute.addActionListener(e -> {
            if (sites.size() < 2) { err("Il faut au moins 2 sites pour creer une route."); return; }
            activateModeButton(btnModeRoute, modeBtns);
            btnPolyEnd.setEnabled(false); btnPolyClear.setEnabled(false);
            mapPanel.setEditMode(MapPanelFork.EditMode.ADD_ROUTE);
        });
        btnClearRoutes.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "Supprimer toutes les routes ?",
                    "Confirmation", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
                mapPanel.clearRoutes();
        });
        btnModePoly.addActionListener(e -> {
            if (zones.isEmpty()) { err("Creez d'abord une zone dans l'onglet Geographie."); return; }
            int idx = cboZoneEdit.getSelectedIndex();
            if (idx < 0 || idx >= zones.size()) return;
            activateModeButton(btnModePoly, modeBtns);
            btnPolyEnd.setEnabled(true); btnPolyClear.setEnabled(true);
            mapPanel.startEditPolygon(zones.get(idx));
        });
        btnPolyEnd.addActionListener(e -> {
            activateModeButton(btnModeNormal, modeBtns);
            btnPolyEnd.setEnabled(false); btnPolyClear.setEnabled(false);
            mapPanel.stopEditPolygon();
        });
        btnPolyClear.addActionListener(e -> {
            int idx = cboZoneEdit.getSelectedIndex();
            if (idx >= 0 && idx < zones.size()) mapPanel.clearZonePolygon(zones.get(idx));
        });

        mapPanel.setOnPolygonEditDone(() -> {
            activateModeButton(btnModeNormal, modeBtns);
            btnPolyEnd.setEnabled(false); btnPolyClear.setEnabled(false);
        });

        return root;
    }

    private JPanel buildCarteRightPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(4, 4, 4, 4));

        // ── Section: Plus court chemin ─────────────────────────────
        JPanel secPath = titled("Plus court chemin");
        secPath.setLayout(new GridBagLayout());

        cboPathFrom = new JComboBox<>();
        cboPathTo   = new JComboBox<>();
        for (Site s : sites) { cboPathFrom.addItem(s.getNom()); cboPathTo.addItem(s.getNom()); }

        lblPathResult = new JLabel(" ");
        taPathDetail  = new JTextArea(3, 14);
        taPathDetail.setEditable(false);
        taPathDetail.setFont(new Font("Monospaced", Font.PLAIN, 11));
        taPathDetail.setLineWrap(true);
        taPathDetail.setWrapStyleWord(true);

        JButton btnCalcPath  = new JButton("Calculer");
        JButton btnClearPath = new JButton("Effacer chemin");

        addRow(secPath, 0, "De :",  cboPathFrom);
        addRow(secPath, 1, "Vers :", cboPathTo);
        addFull(secPath, 2, btnCalcPath);
        addFull(secPath, 3, lblPathResult);
        addFull(secPath, 4, new JScrollPane(taPathDetail));
        addFull(secPath, 5, btnClearPath);

        btnCalcPath.addActionListener(e -> {
            int fromIdx = cboPathFrom.getSelectedIndex();
            int toIdx   = cboPathTo.getSelectedIndex();
            if (fromIdx < 0 || toIdx < 0 || fromIdx >= sites.size() || toIdx >= sites.size()) return;
            Site src  = sites.get(fromIdx);
            Site dest = sites.get(toIdx);
            List<Site> path = new ArrayList<>();
            double cost = MapPanelFork.computePath(sites, mapPanel.getRoutes(), src, dest, path);
            if (cost >= Double.MAX_VALUE) {
                lblPathResult.setText("Aucun chemin trouve");
                taPathDetail.setText("");
                mapPanel.setHighlightPath(null);
            } else {
                lblPathResult.setText(String.format("Distance: %.1f km", cost));
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < path.size(); i++) {
                    if (i > 0) sb.append(" → ");
                    sb.append(path.get(i).getNom());
                }
                taPathDetail.setText(sb.toString());
                mapPanel.setHighlightPath(path);
            }
        });
        btnClearPath.addActionListener(e -> {
            mapPanel.setHighlightPath(null);
            lblPathResult.setText(" ");
            taPathDetail.setText("");
        });

        // ── Section: Routes ────────────────────────────────────────
        JPanel secRoutes = titled("Routes");
        secRoutes.setLayout(new BorderLayout(4, 4));

        mdlRoutes = new DefaultTableModel(
                new Object[]{"Nom", "Source", "Dest", "Type", "Etat"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tblRoutes = new JTable(mdlRoutes);
        tblRoutes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane spRoutes = new JScrollPane(tblRoutes);
        spRoutes.setPreferredSize(new Dimension(200, 120));

        JButton btnRefRoutes = new JButton("Rafraichir");
        btnRefRoutes.addActionListener(e -> refreshRoutesTable());

        tblRoutes.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = tblRoutes.getSelectedRow();
                    if (row < 0 || row >= mapPanel.getRoutes().size()) return;
                    MapPanelFork.MapRoute r = mapPanel.getRoutes().get(row);
                    String[] stateLabels = {"Normal", "Ralenti", "Paralysé"};
                    String chosen = (String) JOptionPane.showInputDialog(
                            MainSwingFork.this, "Etat de la route \"" + r.nom + "\":",
                            "Modifier etat", JOptionPane.PLAIN_MESSAGE, null,
                            stateLabels, stateLabels[r.state.ordinal()]);
                    if (chosen == null) return;
                    for (int i = 0; i < stateLabels.length; i++) {
                        if (stateLabels[i].equals(chosen)) {
                            r.state = MapPanelFork.MapRoute.RouteState.values()[i]; break;
                        }
                    }
                    refreshRoutesTable();
                    mapPanel.repaint();
                }
            }
        });

        secRoutes.add(spRoutes,      BorderLayout.CENTER);
        secRoutes.add(btnRefRoutes,  BorderLayout.SOUTH);

        // ── Section: Filtres ───────────────────────────────────────
        JPanel secFiltres = titled("Filtres");
        secFiltres.setLayout(new BoxLayout(secFiltres, BoxLayout.Y_AXIS));

        JCheckBox chkWp  = new JCheckBox("Noeuds routiers", true);
        JCheckBox chkLog = new JCheckBox("Sites logistiques", true);
        chkWp.addActionListener(e  -> mapPanel.setShowWaypoints(chkWp.isSelected()));
        chkLog.addActionListener(e -> mapPanel.setShowLogisticSites(chkLog.isSelected()));
        secFiltres.add(chkWp);
        secFiltres.add(chkLog);

        panel.add(secPath);
        panel.add(Box.createRigidArea(new Dimension(0, 4)));
        panel.add(secRoutes);
        panel.add(Box.createRigidArea(new Dimension(0, 4)));
        panel.add(secFiltres);
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private void refreshRoutesTable() {
        if (mdlRoutes == null || mapPanel == null) return;
        mdlRoutes.setRowCount(0);
        for (MapPanelFork.MapRoute r : mapPanel.getRoutes()) {
            String stateLabel;
            switch (r.state) {
                case SLOWED:    stateLabel = "Ralenti";  break;
                case PARALYZED: stateLabel = "Paralysé"; break;
                default:        stateLabel = "Normal";
            }
            mdlRoutes.addRow(new Object[]{
                    r.nom, r.source.getNom(), r.destination.getNom(),
                    r.type.name(), stateLabel
            });
        }
    }

    private void activateModeButton(JButton active, JButton[] all) {
        for (JButton b : all) b.setFont(b.getFont().deriveFont(Font.PLAIN));
        active.setFont(active.getFont().deriveFont(Font.BOLD));
    }

    private void showCreateSiteDialog(double lat, double lon) {
        JTextField fNom     = new JTextField(14);
        JTextField fAdresse = new JTextField(14);
        JTextField fCap     = new JTextField(7);
        JTextField fLat     = new JTextField(String.format(Locale.US, "%.5f", lat), 10);
        JTextField fLon     = new JTextField(String.format(Locale.US, "%.5f", lon), 10);

        JPanel p = new JPanel(new GridLayout(5, 2, 6, 4));
        p.add(new JLabel("Nom * :"));    p.add(fNom);
        p.add(new JLabel("Adresse :"));  p.add(fAdresse);
        p.add(new JLabel("Capacite :")); p.add(fCap);
        p.add(new JLabel("Latitude :")); p.add(fLat);
        p.add(new JLabel("Longitude :")); p.add(fLon);

        int res = JOptionPane.showConfirmDialog(this, p, "Nouveau site",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        String nom = fNom.getText().trim();
        if (nom.isEmpty()) { err("Le nom est requis."); return; }
        String adresse = fAdresse.getText().trim();
        if (adresse.isEmpty()) adresse = "—";
        String capS = fCap.getText().trim();
        double cap = capS.isEmpty() ? 100.0 : 0;
        double la, lo;
        try {
            if (!capS.isEmpty()) cap = Double.parseDouble(capS.replace(',', '.'));
            la = Double.parseDouble(fLat.getText().trim().replace(',', '.'));
            lo = Double.parseDouble(fLon.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            err("Capacite, Latitude et Longitude doivent etre des nombres."); return;
        }
        Site site = new Site(nom, adresse, cap, new GeoPoint(la, lo));
        site.setStock(new Stock());
        sites.add(site);
        refreshSiteTable(); refreshSiteCombos(); refreshPathCombos(); refreshMap();
    }

    private JPanel buildLegend() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        p.setBorder(new EmptyBorder(4, 8, 4, 8));
        p.add(legendDot(new Color(40, 110, 200)));  p.add(new JLabel(" <60%  "));
        p.add(legendDot(new Color(210, 135, 30)));  p.add(new JLabel(" 60-85%  "));
        p.add(legendDot(new Color(200, 65, 65)));   p.add(new JLabel(" >85%  "));
        p.add(legendDot(new Color(130, 130, 145))); p.add(new JLabel(" vide"));
        return p;
    }

    private JLabel legendDot(Color c) {
        JLabel l = new JLabel("●");
        l.setForeground(c);
        return l;
    }

    private void refreshMap() {
        if (mapPanel != null) mapPanel.refresh(sites, zones);
    }

    /* ============================================================
       TAB 6 – PARAMETRES
    ============================================================ */
    private JPanel buildParamTab() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(new EmptyBorder(10, 10, 10, 10));

        JTabbedPane inner = new JTabbedPane();

        // ── Sub-tab: Unités ────────────────────────────────────────
        JPanel pUnites = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        pUnites.setBorder(titled2("Unite de capacite"));
        radM3 = new JRadioButton("m³", unitIsM3);
        radL  = new JRadioButton("L",  !unitIsM3);
        ButtonGroup bg = new ButtonGroup();
        bg.add(radM3); bg.add(radL);
        pUnites.add(radM3); pUnites.add(radL);
        radM3.addActionListener(e -> {
            unitIsM3 = true;
            if (mapPanel != null) mapPanel.setUnitIsM3(true);
            refreshStockTable();
        });
        radL.addActionListener(e -> {
            unitIsM3 = false;
            if (mapPanel != null) mapPanel.setUnitIsM3(false);
            refreshStockTable();
        });
        inner.addTab("Unites", pUnites);

        // ── Sub-tab: Catégories ────────────────────────────────────
        JPanel pCat = new JPanel(new BorderLayout(6, 6));
        pCat.setBorder(new EmptyBorder(8, 8, 8, 8));
        String[] catCols = {"Categorie", "Nom affiche"};
        mdlCatNames = new DefaultTableModel(catCols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == 1; }
        };
        for (Map.Entry<String, String> entry : catDisplayNames.entrySet())
            mdlCatNames.addRow(new Object[]{entry.getKey(), entry.getValue()});
        JTable tblCat = new JTable(mdlCatNames);
        mdlCatNames.addTableModelListener(e -> {
            for (int i = 0; i < mdlCatNames.getRowCount(); i++) {
                String key  = (String) mdlCatNames.getValueAt(i, 0);
                String val  = (String) mdlCatNames.getValueAt(i, 1);
                if (val != null) catDisplayNames.put(key, val.trim());
            }
            refreshCboProdCat();
        });
        pCat.add(new JScrollPane(tblCat), BorderLayout.CENTER);
        inner.addTab("Categories", pCat);

        // ── Sub-tab: Unités produit ────────────────────────────────
        JPanel pProdUnits = new JPanel(new BorderLayout(6, 6));
        pProdUnits.setBorder(new EmptyBorder(8, 8, 8, 8));

        DefaultListModel<String> listModel = new DefaultListModel<>();
        productUnits.forEach(listModel::addElement);
        JList<String> jList = new JList<>(listModel);
        jList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTextField fNewUnit = new JTextField(10);
        JButton btnAddUnit  = new JButton("Ajouter");
        JButton btnDelUnit  = new JButton("Supprimer");

        btnAddUnit.addActionListener(e -> {
            String u = fNewUnit.getText().trim();
            if (u.isEmpty()) return;
            if (!productUnits.contains(u)) {
                productUnits.add(u);
                listModel.addElement(u);
                refreshCboProdUnite();
            }
            fNewUnit.setText("");
        });
        btnDelUnit.addActionListener(e -> {
            int idx = jList.getSelectedIndex();
            if (idx >= 0) {
                productUnits.remove(idx);
                listModel.remove(idx);
                refreshCboProdUnite();
            }
        });

        JPanel botRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        botRow.add(fNewUnit); botRow.add(btnAddUnit); botRow.add(btnDelUnit);
        pProdUnits.add(new JScrollPane(jList), BorderLayout.CENTER);
        pProdUnits.add(botRow, BorderLayout.SOUTH);
        inner.addTab("Unites produit", pProdUnits);

        root.add(inner, BorderLayout.CENTER);
        return root;
    }

    private void refreshCboProdCat() {
        if (cboProdCat == null) return;
        int sel = cboProdCat.getSelectedIndex();
        cboProdCat.removeAllItems();
        for (String v : catDisplayNames.values()) cboProdCat.addItem(v);
        if (sel >= 0 && sel < cboProdCat.getItemCount()) cboProdCat.setSelectedIndex(sel);
    }

    private void refreshCboProdUnite() {
        if (cboProdUnite == null) return;
        Object cur = cboProdUnite.getEditor().getItem();
        cboProdUnite.removeAllItems();
        for (String u : productUnits) cboProdUnite.addItem(u);
        if (cur != null) cboProdUnite.getEditor().setItem(cur);
    }

    /* ============================================================
       HELPERS
    ============================================================ */
    private static String formatCapacity(double m3, boolean isM3) {
        return isM3 ? String.format("%.1f m³", m3)
                    : String.format("%.0f L", m3 * 1000);
    }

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
        gl.gridx = 0; gl.gridy = row; gl.anchor = GridBagConstraints.WEST;
        p.add(new JLabel(label), gl);
        GridBagConstraints gf = new GridBagConstraints();
        gf.insets = new Insets(4, 0, 4, 6);
        gf.gridx = 1; gf.gridy = row;
        gf.fill = GridBagConstraints.HORIZONTAL; gf.weightx = 1;
        p.add(field, gf);
    }

    private static void addFull(JPanel p, int row, JComponent comp) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.gridx = 0; g.gridy = row; g.gridwidth = 2;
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
        SwingUtilities.invokeLater(() -> new MainSwingFork().setVisible(true));
    }
}
