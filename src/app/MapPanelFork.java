package app;

import structure_geographique.GeoPoint;
import structure_geographique.Site;
import structure_geographique.Zone;
import structure_geographique.ZoneComposite;
import structure_geographique.FrontiereGeographique;
import stock.Stock;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

public class MapPanelFork extends JPanel {

    // ── Inner class: route ────────────────────────────────────────

    public static class MapRoute {
        public enum RType { ROUTE, AUTOROUTE, CHEMIN, AERIEN, FLUVIAL }
        public enum RouteState { NORMAL, SLOWED, PARALYZED }

        public final Site    source, destination;
        public       boolean orientee;
        public       RType   type;
        public       Color   color;
        public       String  nom;
        public       RouteState state = RouteState.NORMAL;

        public MapRoute(String nom, Site src, Site dst, boolean orientee, RType type) {
            this.nom         = nom;
            this.source      = src;
            this.destination = dst;
            this.orientee    = orientee;
            this.type        = type;
            this.color       = typeColor(type);
        }

        public static Color typeColor(RType t) {
            switch (t) {
                case AUTOROUTE: return new Color( 50,  50, 180);
                case CHEMIN:    return new Color(130,  90,  50);
                case AERIEN:    return new Color(140,  60, 200);
                case FLUVIAL:   return new Color( 30, 130, 200);
                default:        return new Color( 80,  80,  80);
            }
        }

        public double getWeight(double km) {
            double typeM;
            switch (type) {
                case AUTOROUTE: typeM = 0.8; break;
                case CHEMIN:    typeM = 1.5; break;
                case FLUVIAL:   typeM = 1.2; break;
                case AERIEN:    typeM = 0.6; break;
                default:        typeM = 1.0;
            }
            double stateM;
            switch (state) {
                case SLOWED:    stateM = 2.5; break;
                case PARALYZED: stateM = Double.POSITIVE_INFINITY; break;
                default:        stateM = 1.0;
            }
            return km * typeM * stateM;
        }
    }

    // ── Data ─────────────────────────────────────────────────────
    private List<Site>     sites;
    private List<Zone>     zones;
    private List<MapRoute> routes = new ArrayList<>();

    // ── Waypoints ─────────────────────────────────────────────────
    private Set<Site>  waypointSites       = new HashSet<>();
    private boolean    showWaypoints       = true;
    private boolean    showLogisticSites   = true;
    private List<Site> highlightPath       = null;
    private boolean    unitIsM3            = true;

    // ── Camera ───────────────────────────────────────────────────
    private double zoom = 1.0;
    private double panX = 0, panY = 0;
    private int    dragStartX, dragStartY;
    private double panStartX,  panStartY;

    // ── Selection / info ─────────────────────────────────────────
    private Site   selectedSite = null;
    private JLabel infoLabel    = null;

    // ── Display toggles ──────────────────────────────────────────
    private boolean showOccupation  = true;
    private boolean showZoneBubbles = true;

    // ── Accessibility ─────────────────────────────────────────────
    private float fontScale = 1.0f;

    // ── Background image ─────────────────────────────────────────
    private BufferedImage bgImage = null;

    // ── Per-object visual overrides ───────────────────────────────
    private final Map<Site, Color>          siteColors   = new HashMap<>();
    private final Map<Site, String>         siteShapes   = new HashMap<>();
    private final Map<Zone, Color>          zoneColors   = new HashMap<>();
    private final Map<Zone, List<GeoPoint>> zonePolygons = new HashMap<>();

    // ── Edit mode ─────────────────────────────────────────────────
    public enum EditMode { NORMAL, CREATE_SITE, CREATE_WAYPOINT, MOVE_SITE, EDIT_POLYGON, ADD_ROUTE }
    private EditMode editMode         = EditMode.NORMAL;
    private Site     movingSite       = null;
    private Zone     editingZone      = null;
    private int      draggedVertexIdx = -1;
    private Site     routeStart       = null;

    // ── Callbacks ─────────────────────────────────────────────────
    private Consumer<double[]> onCreateSiteAt     = null;
    private Consumer<double[]> onCreateWaypointAt = null;
    private Runnable           onPolygonEditDone  = null;

    // ── Geo bounds ────────────────────────────────────────────────
    private double minLon, maxLon, minLat, maxLat;
    private static final int PAD = 60;

    // ─────────────────────────────────────────────────────────────

    public MapPanelFork(List<Site> sites, List<Zone> zones) {
        this.sites = sites != null ? sites : new ArrayList<>();
        this.zones = zones != null ? zones : new ArrayList<>();
        setBackground(new Color(232, 244, 255));
        setToolTipText("");
        computeBounds();
        addListeners();
    }

    // ── Public API ───────────────────────────────────────────────

    public void setInfoLabel(JLabel lbl)                    { infoLabel = lbl; }
    public void setShowOccupation(boolean b)                { showOccupation  = b; repaint(); }
    public void setShowZoneBubbles(boolean b)               { showZoneBubbles = b; repaint(); }
    public void setFontScale(float s)                       { fontScale = s; repaint(); }
    public void setBgImage(BufferedImage img)               { bgImage = img; repaint(); }
    public void setOnCreateSiteAt(Consumer<double[]> cb)    { onCreateSiteAt = cb; }
    public void setOnCreateWaypointAt(Consumer<double[]> cb){ onCreateWaypointAt = cb; }
    public void setOnPolygonEditDone(Runnable r)            { onPolygonEditDone = r; }

    public void setSiteColor(Site s, Color c)   { siteColors.put(s, c); repaint(); }
    public void setSiteShape(Site s, String sh) { siteShapes.put(s, sh); repaint(); }
    public void setZoneColor(Zone z, Color c)   { zoneColors.put(z, c); repaint(); }
    public void clearZonePolygon(Zone z)        { zonePolygons.remove(z); repaint(); }

    public List<MapRoute> getRoutes()           { return routes; }
    public void clearRoutes()                   { routes.clear(); repaint(); }

    public EditMode getEditMode() { return editMode; }

    public void markAsWaypoint(Site s)    { waypointSites.add(s); repaint(); }
    public void unmarkAsWaypoint(Site s)  { waypointSites.remove(s); repaint(); }
    public boolean isWaypoint(Site s)     { return waypointSites.contains(s); }
    public void setShowWaypoints(boolean b)      { showWaypoints = b; repaint(); }
    public void setShowLogisticSites(boolean b)  { showLogisticSites = b; repaint(); }
    public void setHighlightPath(List<Site> path){ highlightPath = path; repaint(); }
    public void setUnitIsM3(boolean b)           { unitIsM3 = b; repaint(); }

    public double[] getMapCenterLatLon() {
        return new double[]{(minLat + maxLat) / 2, (minLon + maxLon) / 2};
    }

    public void setEditMode(EditMode mode) {
        editMode  = mode;
        movingSite = null;
        routeStart = null;
        if (mode != EditMode.EDIT_POLYGON) { editingZone = null; draggedVertexIdx = -1; }
        updateCursor();
        repaint();
    }

    public void startEditPolygon(Zone z) {
        editMode    = EditMode.EDIT_POLYGON;
        editingZone = z;
        routeStart  = null;
        zonePolygons.putIfAbsent(z, new ArrayList<>());
        updateCursor();
        repaint();
    }

    public void stopEditPolygon() {
        editMode         = EditMode.NORMAL;
        editingZone      = null;
        draggedVertexIdx = -1;
        updateCursor();
        if (onPolygonEditDone != null) onPolygonEditDone.run();
        repaint();
    }

    public void refresh(List<Site> sites, List<Zone> zones) {
        this.sites = sites != null ? sites : new ArrayList<>();
        this.zones = zones != null ? zones : new ArrayList<>();
        computeBounds();
        repaint();
    }

    public void fitView() {
        computeBounds();
        zoom = 1.0; panX = 0; panY = 0;
        repaint();
    }

    // ── Coordinate helpers ───────────────────────────────────────

    private void computeBounds() {
        if (sites.isEmpty()) { minLon = -1; maxLon = 1; minLat = -1; maxLat = 1; return; }
        minLon = Double.MAX_VALUE; maxLon = -Double.MAX_VALUE;
        minLat = Double.MAX_VALUE; maxLat = -Double.MAX_VALUE;
        for (Site s : sites) {
            GeoPoint p = s.getCoordonnees();
            if (p.getLongitude() < minLon) minLon = p.getLongitude();
            if (p.getLongitude() > maxLon) maxLon = p.getLongitude();
            if (p.getLatitude()  < minLat) minLat = p.getLatitude();
            if (p.getLatitude()  > maxLat) maxLat = p.getLatitude();
        }
        double dLon = Math.max(maxLon - minLon, 0.01);
        double dLat = Math.max(maxLat - minLat, 0.01);
        minLon -= dLon * 0.25; maxLon += dLon * 0.25;
        minLat -= dLat * 0.25; maxLat += dLat * 0.25;
    }

    private Point2D.Double toWorld(double lon, double lat) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return new Point2D.Double(0, 0);
        double x = PAD + (lon - minLon) / (maxLon - minLon) * (w - 2.0 * PAD);
        double y = PAD + (1.0 - (lat - minLat) / (maxLat - minLat)) * (h - 2.0 * PAD);
        return new Point2D.Double(x, y);
    }

    private Point2D.Double screenToWorld(int sx, int sy) {
        return new Point2D.Double((sx - panX) / zoom, (sy - panY) / zoom);
    }

    private double[] screenToLatLon(int sx, int sy) {
        int w = getWidth(), h = getHeight();
        double wx = (sx - panX) / zoom;
        double wy = (sy - panY) / zoom;
        double lon = minLon + (wx - PAD) / (w - 2.0 * PAD) * (maxLon - minLon);
        double lat = minLat + (1.0 - (wy - PAD) / (h - 2.0 * PAD)) * (maxLat - minLat);
        return new double[]{lat, lon};
    }

    private double latDegreesPerPixel() {
        int h = getHeight();
        if (h == 0) return 1;
        return (maxLat - minLat) / (h - 2.0 * PAD);
    }

    private void updateCursor() {
        switch (editMode) {
            case CREATE_SITE: case CREATE_WAYPOINT:
            case EDIT_POLYGON: case ADD_ROUTE:
                setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR)); break;
            case MOVE_SITE:
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR)); break;
            default:
                setCursor(Cursor.getDefaultCursor());
        }
    }

    // ── Capacity formatting ───────────────────────────────────────

    private String formatCapacity(double m3) {
        return unitIsM3 ? String.format("%.1f m³", m3)
                        : String.format("%.0f L", m3 * 1000);
    }

    // ── Painting ─────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.translate(panX, panY);
        g2.scale(zoom, zoom);

        if (sites.isEmpty()) {
            g2.setFont(sf(Font.ITALIC, 13));
            g2.setColor(new Color(120, 120, 140));
            g2.drawString("Aucun site — ajoutez des sites dans l'onglet Geographie", 20, 40);
            g2.dispose();
            drawModeOverlay(g);
            return;
        }

        if (bgImage != null) {
            Point2D.Double tl = toWorld(minLon, maxLat);
            Point2D.Double br = toWorld(maxLon, minLat);
            g2.drawImage(bgImage, (int) tl.x, (int) tl.y,
                    (int)(br.x - tl.x), (int)(br.y - tl.y), null);
        }

        drawGrid(g2);
        if (showZoneBubbles) drawAllZones(g2);
        if (!routes.isEmpty()) drawRoutes(g2);
        drawHighlightPath(g2);
        for (Site s : sites) {
            if (waypointSites.contains(s)) {
                if (showWaypoints) drawWaypoint(g2, s);
            } else {
                if (showLogisticSites) drawSite(g2, s);
            }
        }
        drawCompass(g2);
        g2.dispose();
        drawModeOverlay(g);
    }

    private Font sf(int style, float size) {
        return new Font("SansSerif", style, Math.max(1, Math.round(size * fontScale)));
    }

    private void drawGrid(Graphics2D g2) {
        g2.setColor(new Color(180, 205, 230, bgImage != null ? 130 : 70));
        g2.setStroke(new BasicStroke(0.5f));
        double step = chooseDegreeStep();
        for (double lon = Math.floor(minLon / step) * step; lon <= maxLon; lon += step) {
            Point2D.Double a = toWorld(lon, minLat), b = toWorld(lon, maxLat);
            g2.drawLine((int) a.x, (int) a.y, (int) b.x, (int) b.y);
        }
        for (double lat = Math.floor(minLat / step) * step; lat <= maxLat; lat += step) {
            Point2D.Double a = toWorld(minLon, lat), b = toWorld(maxLon, lat);
            g2.drawLine((int) a.x, (int) a.y, (int) b.x, (int) b.y);
        }
    }

    private double chooseDegreeStep() {
        double span = Math.max(maxLon - minLon, maxLat - minLat);
        if (span > 10) return 2;
        if (span > 3)  return 1;
        if (span > 1)  return 0.5;
        return 0.25;
    }

    // ── Zone drawing ─────────────────────────────────────────────

    private void drawAllZones(Graphics2D g2) {
        for (Zone z : zones) {
            List<GeoPoint> poly = zonePolygons.get(z);
            if (poly != null && !poly.isEmpty()) drawZonePolygon(g2, z, poly);
            else if (z instanceof ZoneComposite)  drawZoneBubble(g2, z, (ZoneComposite) z);
        }
    }

    private void drawZoneBubble(Graphics2D g2, Zone z, ZoneComposite zc) {
        FrontiereGeographique f = zc.getFrontiere();
        if (f == null || f.getCentre() == null) return;
        double latPx = (f.getRayonKm() / 111.0) / Math.max(latDegreesPerPixel(), 1e-9);
        Point2D.Double centre = toWorld(f.getCentre().getLongitude(), f.getCentre().getLatitude());
        int r = (int) latPx;
        Color zc2 = zoneColors.getOrDefault(z, new Color(100, 160, 230));
        g2.setColor(new Color(zc2.getRed(), zc2.getGreen(), zc2.getBlue(), 35));
        g2.fillOval((int)(centre.x - r), (int)(centre.y - r), r * 2, r * 2);
        g2.setColor(new Color(zc2.getRed(), zc2.getGreen(), zc2.getBlue(), 90));
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{4, 3}, 0));
        g2.drawOval((int)(centre.x - r), (int)(centre.y - r), r * 2, r * 2);
        g2.setFont(sf(Font.ITALIC, 9));
        g2.setColor(new Color(60, 100, 170, 150));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(z.getNom(), (int)(centre.x - fm.stringWidth(z.getNom()) / 2.0),
                (int)(centre.y - r - 4));
    }

    private void drawZonePolygon(Graphics2D g2, Zone z, List<GeoPoint> pts) {
        Color zc = zoneColors.getOrDefault(z, new Color(100, 160, 230));
        Path2D.Double path = new Path2D.Double();
        Point2D.Double first = toWorld(pts.get(0).getLongitude(), pts.get(0).getLatitude());
        path.moveTo(first.x, first.y);
        for (int i = 1; i < pts.size(); i++) {
            Point2D.Double p = toWorld(pts.get(i).getLongitude(), pts.get(i).getLatitude());
            path.lineTo(p.x, p.y);
        }
        boolean closed = pts.size() >= 3;
        if (closed) path.closePath();
        if (closed) {
            g2.setColor(new Color(zc.getRed(), zc.getGreen(), zc.getBlue(), 30));
            g2.fill(path);
        }
        g2.setColor(new Color(zc.getRed(), zc.getGreen(), zc.getBlue(), 180));
        g2.setStroke(new BasicStroke(1.8f));
        g2.draw(path);

        double cx = 0, cy = 0;
        for (GeoPoint gp : pts) { cx += gp.getLongitude(); cy += gp.getLatitude(); }
        cx /= pts.size(); cy /= pts.size();
        Point2D.Double lp = toWorld(cx, cy);
        g2.setFont(sf(Font.BOLD | Font.ITALIC, 10));
        g2.setColor(new Color(zc.getRed(), zc.getGreen(), zc.getBlue(), 210));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(z.getNom(), (int)(lp.x - fm.stringWidth(z.getNom()) / 2.0), (int) lp.y);

        if (z == editingZone) {
            for (int i = 0; i < pts.size(); i++) {
                Point2D.Double p = toWorld(pts.get(i).getLongitude(), pts.get(i).getLatitude());
                boolean dragged = (i == draggedVertexIdx);
                g2.setColor(dragged ? new Color(255, 220, 0) : Color.WHITE);
                g2.fillOval((int) p.x - 6, (int) p.y - 6, 12, 12);
                g2.setColor(dragged ? new Color(160, 80, 0) : new Color(60, 100, 180));
                g2.setStroke(new BasicStroke(dragged ? 2f : 1.5f));
                g2.drawOval((int) p.x - 6, (int) p.y - 6, 12, 12);
                g2.setFont(sf(Font.BOLD, 8));
                g2.setColor(new Color(30, 30, 90));
                g2.drawString(String.valueOf(i), (int) p.x - 3, (int) p.y + 4);
            }
        }
    }

    // ── Route drawing ─────────────────────────────────────────────

    private void drawRoutes(Graphics2D g2) {
        for (MapRoute r : routes) {
            Point2D.Double a = toWorld(r.source.getCoordonnees().getLongitude(),
                                       r.source.getCoordonnees().getLatitude());
            Point2D.Double b = toWorld(r.destination.getCoordonnees().getLongitude(),
                                       r.destination.getCoordonnees().getLatitude());

            Color drawColor;
            Stroke drawStroke;
            if (r.state == MapRoute.RouteState.SLOWED) {
                drawColor  = new Color(220, 140, 0);
                drawStroke = new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                        1f, new float[]{8, 4}, 0);
            } else if (r.state == MapRoute.RouteState.PARALYZED) {
                drawColor  = new Color(200, 40, 40);
                drawStroke = new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                        1f, new float[]{4, 3}, 0);
            } else {
                drawColor  = r.color;
                drawStroke = routeStroke(r.type);
            }

            g2.setColor(drawColor);
            g2.setStroke(drawStroke);
            g2.drawLine((int) a.x, (int) a.y, (int) b.x, (int) b.y);

            if (r.state == MapRoute.RouteState.PARALYZED) {
                int mx = (int)((a.x + b.x) / 2), my = (int)((a.y + b.y) / 2);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(mx - 7, my - 7, mx + 7, my + 7);
                g2.drawLine(mx + 7, my - 7, mx - 7, my + 7);
            }

            if (r.orientee) {
                g2.setColor(drawColor);
                drawArrowHead(g2, a, b, 9);
            }

            String prefix = r.state == MapRoute.RouteState.SLOWED ? "~ " :
                            r.state == MapRoute.RouteState.PARALYZED ? "✕ " : "";
            String label = prefix + ((r.nom != null && !r.nom.isEmpty()) ? r.nom : r.type.name());
            g2.setFont(sf(Font.PLAIN, 9));
            g2.setColor(new Color(40, 40, 70, 200));
            g2.setStroke(new BasicStroke(1f));
            int mx2 = (int)((a.x + b.x) / 2) + 4;
            int my2 = (int)((a.y + b.y) / 2) - 4;
            g2.drawString(label, mx2, my2);
        }

        if (routeStart != null) {
            Point2D.Double w = toWorld(routeStart.getCoordonnees().getLongitude(),
                                       routeStart.getCoordonnees().getLatitude());
            g2.setColor(new Color(255, 150, 0, 200));
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, new float[]{5, 3}, 0));
            g2.drawOval((int) w.x - 18, (int) w.y - 18, 36, 36);
        }
    }

    private Stroke routeStroke(MapRoute.RType t) {
        switch (t) {
            case AUTOROUTE: return new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
            case AERIEN:    return new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, new float[]{7, 4}, 0);
            case CHEMIN:    return new BasicStroke(1.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, new float[]{3, 3}, 0);
            case FLUVIAL:   return new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
            default:        return new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        }
    }

    private void drawArrowHead(Graphics2D g2, Point2D.Double from, Point2D.Double to, int size) {
        double dx = to.x - from.x, dy = to.y - from.y;
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len < 1) return;
        double mx = (from.x + to.x) / 2, my = (from.y + to.y) / 2;
        double ux = dx / len, uy = dy / len;
        int[] xs = {(int) mx,
                (int)(mx - size * ux + size * 0.4 * uy),
                (int)(mx - size * ux - size * 0.4 * uy)};
        int[] ys = {(int) my,
                (int)(my - size * uy - size * 0.4 * ux),
                (int)(my - size * uy + size * 0.4 * ux)};
        g2.fillPolygon(xs, ys, 3);
    }

    // ── Highlight path drawing ─────────────────────────────────────

    private void drawHighlightPath(Graphics2D g2) {
        if (highlightPath == null || highlightPath.size() < 2) return;
        g2.setColor(new Color(0, 200, 100, 200));
        g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < highlightPath.size() - 1; i++) {
            Point2D.Double a = toWorld(highlightPath.get(i).getCoordonnees().getLongitude(),
                                       highlightPath.get(i).getCoordonnees().getLatitude());
            Point2D.Double b = toWorld(highlightPath.get(i+1).getCoordonnees().getLongitude(),
                                       highlightPath.get(i+1).getCoordonnees().getLatitude());
            g2.drawLine((int)a.x, (int)a.y, (int)b.x, (int)b.y);
        }
        for (int i = 0; i < highlightPath.size(); i++) {
            Point2D.Double p = toWorld(highlightPath.get(i).getCoordonnees().getLongitude(),
                                       highlightPath.get(i).getCoordonnees().getLatitude());
            int r = (i == 0 || i == highlightPath.size() - 1) ? 8 : 6;
            g2.setColor(new Color(0, 200, 100, 200));
            g2.fillOval((int)p.x - r, (int)p.y - r, r*2, r*2);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval((int)p.x - r, (int)p.y - r, r*2, r*2);
        }
    }

    // ── Waypoint drawing ──────────────────────────────────────────

    private void drawWaypoint(Graphics2D g2, Site s) {
        Point2D.Double w = toWorld(s.getCoordonnees().getLongitude(),
                                   s.getCoordonnees().getLatitude());
        int cx = (int) w.x, cy = (int) w.y;
        int r = 6;
        boolean sel = (s == selectedSite);

        g2.setColor(new Color(0, 0, 0, 30));
        g2.fillPolygon(new int[]{cx+1, cx+r+1, cx+1, cx-r+1},
                       new int[]{cy-r+2, cy+2, cy+r+2, cy+2}, 4);

        g2.setColor(sel ? new Color(180, 180, 200) : new Color(160, 160, 175));
        g2.fillPolygon(new int[]{cx, cx+r, cx, cx-r},
                       new int[]{cy-r, cy, cy+r, cy}, 4);

        g2.setColor(sel ? new Color(255, 215, 0) : new Color(100, 100, 120));
        g2.setStroke(new BasicStroke(sel ? 2f : 1.2f));
        g2.drawPolygon(new int[]{cx, cx+r, cx, cx-r},
                       new int[]{cy-r, cy, cy+r, cy}, 4);

        if (sel) {
            g2.setFont(sf(Font.BOLD, 10));
            FontMetrics fm = g2.getFontMetrics();
            String name = s.getNom();
            int tw = fm.stringWidth(name), th = fm.getHeight();
            int lx = cx - tw / 2, ly = cy - r - 5;
            g2.setColor(new Color(255, 255, 255, 160));
            g2.fillRoundRect(lx - 2, ly - th + 4, tw + 4, th + 2, 4, 4);
            g2.setColor(new Color(60, 60, 80));
            g2.drawString(name, lx, ly);
        }
    }

    // ── Site drawing ─────────────────────────────────────────────

    private void drawSite(Graphics2D g2, Site s) {
        Point2D.Double w = toWorld(s.getCoordonnees().getLongitude(),
                                   s.getCoordonnees().getLatitude());
        int cx = (int) w.x, cy = (int) w.y;
        boolean sel    = (s == selectedSite);
        boolean moving = (s == movingSite && editMode == EditMode.MOVE_SITE);
        boolean pending = (s == routeStart);
        int r = (sel || moving) ? 14 : 10;

        Color  base  = siteColors.getOrDefault(s, defaultSiteColor(s));
        String shape = siteShapes.getOrDefault(s, "circle");

        if (sel || moving || pending) {
            Color glow = moving  ? new Color(255, 165, 0, 110) :
                         pending ? new Color(255, 150, 0, 90)  :
                                   new Color(255, 215, 0, 90);
            g2.setColor(glow);
            fillShape(g2, cx, cy, r + 5, shape);
        }
        g2.setColor(new Color(0, 0, 0, 40));
        fillShape(g2, cx + 2, cy + 3, r, shape);
        g2.setColor(base);
        fillShape(g2, cx, cy, r, shape);
        Color ring = sel    ? new Color(255, 215, 0)  :
                     moving ? new Color(255, 165, 0)  :
                     pending? new Color(255, 150, 0)  : Color.WHITE;
        g2.setColor(ring);
        g2.setStroke(new BasicStroke((sel || moving || pending) ? 2.5f : 1.5f));
        drawShapeOutline(g2, cx, cy, r, shape);

        if (showOccupation && s.getStock() != null) {
            double occ = s.getTauxOccupation();
            int bw = 28, bh = 5, bx = cx - bw / 2, by = cy + r + 4;
            g2.setColor(new Color(190, 190, 190));
            g2.fillRect(bx, by, bw, bh);
            Color barC = occ > 85 ? new Color(210, 55, 55) :
                         occ > 60 ? new Color(215, 145, 25) :
                                    new Color(55, 175, 80);
            g2.setColor(barC);
            g2.fillRect(bx, by, (int)(bw * Math.min(occ, 100) / 100.0), bh);
            g2.setColor(new Color(80, 80, 80));
            g2.setStroke(new BasicStroke(0.7f));
            g2.drawRect(bx, by, bw, bh);
        }

        g2.setFont(sf(Font.BOLD, 11));
        FontMetrics fm = g2.getFontMetrics();
        String name = s.getNom();
        int tw = fm.stringWidth(name), th = fm.getHeight();
        int lx = cx - tw / 2, ly = cy - r - 6;
        g2.setColor(new Color(255, 255, 255, 160));
        g2.fillRoundRect(lx - 2, ly - th + 4, tw + 4, th + 2, 4, 4);
        g2.setColor(sel ? new Color(10, 10, 100) : new Color(20, 20, 50));
        g2.drawString(name, lx, ly);
    }

    private Color defaultSiteColor(Site s) {
        Stock st = s.getStock();
        if (st == null || st.getLots().isEmpty()) return new Color(130, 130, 145);
        double occ = s.getTauxOccupation();
        if (occ > 85) return new Color(200, 65, 65);
        if (occ > 60) return new Color(210, 135, 30);
        return new Color(40, 110, 200);
    }

    private void fillShape(Graphics2D g2, int cx, int cy, int r, String shape) {
        switch (shape) {
            case "square":
                g2.fillRect(cx - r, cy - r, r * 2, r * 2); break;
            case "diamond":
                g2.fillPolygon(new int[]{cx, cx+r, cx, cx-r},
                               new int[]{cy-r, cy, cy+r, cy}, 4); break;
            case "triangle":
                g2.fillPolygon(new int[]{cx, cx+r, cx-r},
                               new int[]{cy-r, cy+r, cy+r}, 3); break;
            default: g2.fillOval(cx - r, cy - r, r * 2, r * 2);
        }
    }

    private void drawShapeOutline(Graphics2D g2, int cx, int cy, int r, String shape) {
        switch (shape) {
            case "square":
                g2.drawRect(cx - r, cy - r, r * 2, r * 2); break;
            case "diamond":
                g2.drawPolygon(new int[]{cx, cx+r, cx, cx-r},
                               new int[]{cy-r, cy, cy+r, cy}, 4); break;
            case "triangle":
                g2.drawPolygon(new int[]{cx, cx+r, cx-r},
                               new int[]{cy-r, cy+r, cy+r}, 3); break;
            default: g2.drawOval(cx - r, cy - r, r * 2, r * 2);
        }
    }

    private void drawCompass(Graphics2D g2) {
        int w = getWidth(), h = getHeight();
        int cx = (int)((w - 30) / zoom), cy = (int)(30 / zoom);
        g2.setFont(sf(Font.BOLD, Math.max(1f, (float)(11 / zoom))));
        g2.setColor(new Color(80, 80, 100, 180));
        g2.drawString("N", cx - (int)(4 / zoom), cy + (int)(4 / zoom));
        g2.setStroke(new BasicStroke((float)(1.5 / zoom)));
        g2.drawLine(cx, cy + (int)(8 / zoom), cx, cy + (int)(18 / zoom));
    }

    private void drawModeOverlay(Graphics g) {
        if (editMode == EditMode.NORMAL) return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(new Font("SansSerif", Font.BOLD, Math.round(12 * fontScale)));
        String text; Color bg;
        switch (editMode) {
            case CREATE_SITE:
                text = " Mode: Creer site — cliquez sur la carte ";
                bg   = new Color(30, 120, 30, 210); break;
            case CREATE_WAYPOINT:
                text = " Mode: Noeud routier — cliquez pour placer ";
                bg   = new Color(120, 70, 0, 210); break;
            case MOVE_SITE:
                text = " Mode: Deplacer — glissez un site ";
                bg   = new Color(160, 100, 0, 210); break;
            case EDIT_POLYGON:
                String zn = editingZone != null ? editingZone.getNom() : "?";
                text = " Polygone [" + zn
                        + "] — clic=ajouter  clic-droit=suppr. sommet  double-clic=terminer ";
                bg   = new Color(80, 30, 160, 210); break;
            case ADD_ROUTE:
                text = routeStart != null
                        ? " Route: [" + routeStart.getNom() + "] — cliquez sur la destination "
                        : " Route: cliquez sur le site source (clic-droit=annuler) ";
                bg   = new Color(20, 90, 20, 210); break;
            default: g2.dispose(); return;
        }
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(text), th = fm.getHeight();
        int x = (getWidth() - tw) / 2, y = getHeight() - 10;
        g2.setColor(bg);
        g2.fillRoundRect(x - 6, y - th, tw + 12, th + 6, 10, 10);
        g2.setColor(Color.WHITE);
        g2.drawString(text, x, y);
        g2.dispose();
    }

    // ── Hit detection ─────────────────────────────────────────────

    private Site findSiteAt(int sx, int sy) {
        if (sites.isEmpty()) return null;
        Point2D.Double wm = screenToWorld(sx, sy);
        Site best = null; double bestD = 18;
        for (Site s : sites) {
            if (waypointSites.contains(s) && !showWaypoints) continue;
            if (!waypointSites.contains(s) && !showLogisticSites) continue;
            Point2D.Double wp = toWorld(s.getCoordonnees().getLongitude(),
                                       s.getCoordonnees().getLatitude());
            double d = wm.distance(wp);
            if (d < bestD) { bestD = d; best = s; }
        }
        return best;
    }

    public MapRoute findRouteAt(int sx, int sy) {
        Point2D.Double wm = screenToWorld(sx, sy);
        double threshold = 12.0;
        MapRoute best = null; double bestD = threshold;
        for (MapRoute r : routes) {
            Point2D.Double a = toWorld(r.source.getCoordonnees().getLongitude(),
                                       r.source.getCoordonnees().getLatitude());
            Point2D.Double b = toWorld(r.destination.getCoordonnees().getLongitude(),
                                       r.destination.getCoordonnees().getLatitude());
            double d = pointToSegmentDist(wm.x, wm.y, a.x, a.y, b.x, b.y);
            if (d < bestD) { bestD = d; best = r; }
        }
        return best;
    }

    private double pointToSegmentDist(double px, double py,
                                      double ax, double ay, double bx, double by) {
        double dx = bx - ax, dy = by - ay;
        double lenSq = dx*dx + dy*dy;
        if (lenSq == 0) return Math.hypot(px - ax, py - ay);
        double t = Math.max(0, Math.min(1, ((px-ax)*dx + (py-ay)*dy) / lenSq));
        return Math.hypot(px - (ax + t*dx), py - (ay + t*dy));
    }

    private int findVertexAt(int sx, int sy, List<GeoPoint> pts) {
        Point2D.Double wm = screenToWorld(sx, sy);
        for (int i = 0; i < pts.size(); i++) {
            Point2D.Double wp = toWorld(pts.get(i).getLongitude(), pts.get(i).getLatitude());
            if (wm.distance(wp) < 10) return i;
        }
        return -1;
    }

    // ── Info label ────────────────────────────────────────────────

    private String buildInfo(Site s) {
        if (s == null)
            return "<html><font color='gray'><i>Cliquez sur un site</i></font></html>";
        StringBuilder sb = new StringBuilder("<html><b>").append(s.getNom()).append("</b>");
        sb.append(" | ").append(s.getAdresse());
        sb.append(" | Cap: <b>").append(formatCapacity(s.getCapacite())).append("</b>");
        Stock st = s.getStock();
        if (st != null) {
            sb.append(String.format(" | Occ: <b>%.1f%%</b>", s.getTauxOccupation()));
            sb.append(" | ").append(st.getLots().size()).append(" lot(s)");
            int exp = st.getLotsCritiques().size();
            if (exp > 0)
                sb.append(" <font color='red'>&#9888; ").append(exp).append(" &le;30j</font>");
        } else sb.append(" | <font color='gray'>pas de stock</font>");
        sb.append(" | ").append(s.getCoordonnees());
        return sb.append("</html>").toString();
    }

    // ── Tooltip ───────────────────────────────────────────────────

    @Override
    public String getToolTipText(MouseEvent e) {
        Site s = findSiteAt(e.getX(), e.getY());
        if (s == null) return null;
        Stock st = s.getStock();
        String occ = st != null ? String.format("%.1f%%", s.getTauxOccupation()) : "—";
        return "<html><b>" + s.getNom() + "</b><br>"
                + s.getAdresse() + "<br>Cap: " + formatCapacity(s.getCapacite())
                + " | Occ: " + occ + "</html>";
    }

    // ── Context menus ─────────────────────────────────────────────

    private void showSiteContextMenu(Site site, int x, int y) {
        JPopupMenu menu = new JPopupMenu();

        JMenuItem itemColor = new JMenuItem("Couleur...");
        itemColor.addActionListener(e -> {
            Color c = JColorChooser.showDialog(this, "Couleur : " + site.getNom(),
                    siteColors.getOrDefault(site, defaultSiteColor(site)));
            if (c != null) { siteColors.put(site, c); repaint(); }
        });

        JMenu menuShape = new JMenu("Forme");
        String[] shapes = {"circle", "square", "diamond", "triangle"};
        String[] labels = {"Cercle", "Carre",  "Losange", "Triangle"};
        for (int i = 0; i < shapes.length; i++) {
            final String sh = shapes[i];
            JMenuItem mi = new JMenuItem(labels[i]);
            mi.addActionListener(e -> { siteShapes.put(site, sh); repaint(); });
            menuShape.add(mi);
        }

        JMenuItem itemReset = new JMenuItem("Reinitialiser apparence");
        itemReset.addActionListener(e -> { siteColors.remove(site); siteShapes.remove(site); repaint(); });

        menu.add(itemColor); menu.add(menuShape); menu.addSeparator(); menu.add(itemReset);
        menu.show(this, x, y);
    }

    private void showRouteContextMenu(MapRoute route, int x, int y) {
        JPopupMenu menu = new JPopupMenu();

        JMenu stateMenu = new JMenu("Etat");
        MapRoute.RouteState[] states = MapRoute.RouteState.values();
        String[] stateLabels = {"Normal", "Ralenti", "Paralysé"};
        for (int i = 0; i < states.length; i++) {
            final MapRoute.RouteState st = states[i];
            JMenuItem mi = new JMenuItem(stateLabels[i]);
            if (route.state == st) mi.setFont(mi.getFont().deriveFont(Font.BOLD));
            mi.addActionListener(e -> { route.state = st; repaint(); });
            stateMenu.add(mi);
        }
        menu.add(stateMenu);
        menu.addSeparator();

        JMenuItem itemColor = new JMenuItem("Couleur...");
        itemColor.addActionListener(e -> {
            Color c = JColorChooser.showDialog(this, "Couleur route", route.color);
            if (c != null) { route.color = c; repaint(); }
        });
        menu.add(itemColor);

        JMenuItem itemDel = new JMenuItem("Supprimer");
        itemDel.addActionListener(e -> { routes.remove(route); repaint(); });
        menu.add(itemDel);

        menu.show(this, x, y);
    }

    private void showMapContextMenu(int sx, int sy) {
        JPopupMenu menu = new JPopupMenu();

        if (onCreateSiteAt != null) {
            double[] ll = screenToLatLon(sx, sy);
            JMenuItem itemCreate = new JMenuItem(String.format(
                    java.util.Locale.US, "Creer un site ici (%.4f, %.4f)...", ll[0], ll[1]));
            itemCreate.addActionListener(e -> onCreateSiteAt.accept(ll));
            menu.add(itemCreate);
        }
        if (onCreateWaypointAt != null) {
            double[] ll = screenToLatLon(sx, sy);
            JMenuItem itemWp = new JMenuItem("Placer un noeud routier ici...");
            itemWp.addActionListener(e -> onCreateWaypointAt.accept(ll));
            menu.add(itemWp);
        }

        if (!zones.isEmpty()) {
            JMenu menuZoneColor = new JMenu("Couleur de zone");
            for (Zone z : zones) {
                JMenuItem mi = new JMenuItem(z.getNom());
                mi.addActionListener(e -> {
                    Color c = JColorChooser.showDialog(this, "Couleur : " + z.getNom(),
                            zoneColors.getOrDefault(z, new Color(100, 160, 230)));
                    if (c != null) { zoneColors.put(z, c); repaint(); }
                });
                menuZoneColor.add(mi);
            }
            menu.add(menuZoneColor);
        }

        if (menu.getComponentCount() > 0) menu.show(this, sx, sy);
    }

    // ── Add-route dialog ─────────────────────────────────────────

    private void showAddRouteDialog(Site src, Site dst) {
        JTextField fNom = new JTextField(12);
        JComboBox<MapRoute.RType> cboType = new JComboBox<>(MapRoute.RType.values());
        JCheckBox chkOrientee = new JCheckBox("Orientee (sens unique)", false);
        final Color[] chosen = {MapRoute.typeColor(MapRoute.RType.ROUTE)};
        JButton btnColor = new JButton("   ");
        btnColor.setBackground(chosen[0]);
        btnColor.addActionListener(ev -> {
            Color c = JColorChooser.showDialog(this, "Couleur", chosen[0]);
            if (c != null) { chosen[0] = c; btnColor.setBackground(c); }
        });
        cboType.addActionListener(ev -> {
            chosen[0] = MapRoute.typeColor((MapRoute.RType) cboType.getSelectedItem());
            btnColor.setBackground(chosen[0]);
        });

        JPanel p = new JPanel(new GridLayout(4, 2, 6, 4));
        p.add(new JLabel("Nom :")); p.add(fNom);
        p.add(new JLabel("Type :")); p.add(cboType);
        p.add(new JLabel("Couleur :")); p.add(btnColor);
        p.add(new JLabel("")); p.add(chkOrientee);

        String title = src.getNom() + " → " + dst.getNom();
        int res = JOptionPane.showConfirmDialog(this, p, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        MapRoute route = new MapRoute(fNom.getText().trim(), src, dst,
                chkOrientee.isSelected(), (MapRoute.RType) cboType.getSelectedItem());
        route.color = chosen[0];
        routes.add(route);
        repaint();
    }

    // ── Static Dijkstra ───────────────────────────────────────────

    public static double computePath(List<Site> allSites, List<MapRoute> allRoutes,
                                     Site source, Site dest, List<Site> pathOut) {
        Map<Site, Double> dist = new HashMap<>();
        Map<Site, Site>   prev = new HashMap<>();
        for (Site s : allSites) dist.put(s, Double.MAX_VALUE);
        dist.put(source, 0.0);

        PriorityQueue<Site> pq = new PriorityQueue<>(
                Comparator.comparingDouble(s -> dist.getOrDefault(s, Double.MAX_VALUE)));
        pq.add(source);

        // Build adjacency
        Map<Site, List<MapRoute>> adj = new HashMap<>();
        for (Site s : allSites) adj.put(s, new ArrayList<>());
        for (MapRoute r : allRoutes) {
            if (adj.containsKey(r.source))      adj.get(r.source).add(r);
            if (!r.orientee && adj.containsKey(r.destination)) {
                // create virtual reverse for undirected
                MapRoute rev = new MapRoute(r.nom, r.destination, r.source, false, r.type);
                rev.state = r.state;
                adj.get(r.destination).add(rev);
            }
        }

        Set<Site> visited = new HashSet<>();
        while (!pq.isEmpty()) {
            Site u = pq.poll();
            if (!visited.add(u)) continue;
            if (u == dest) break;
            double du = dist.getOrDefault(u, Double.MAX_VALUE);
            if (du == Double.MAX_VALUE) break;
            for (MapRoute r : adj.getOrDefault(u, Collections.emptyList())) {
                Site v = r.destination;
                double km = haversineKm(u.getCoordonnees(), v.getCoordonnees());
                double w  = r.getWeight(km);
                if (Double.isInfinite(w)) continue;
                double nd = du + w;
                if (nd < dist.getOrDefault(v, Double.MAX_VALUE)) {
                    dist.put(v, nd);
                    prev.put(v, u);
                    pq.add(v);
                }
            }
        }

        double cost = dist.getOrDefault(dest, Double.MAX_VALUE);
        if (pathOut != null) {
            pathOut.clear();
            if (cost < Double.MAX_VALUE) {
                LinkedList<Site> path = new LinkedList<>();
                Site cur = dest;
                while (cur != null) { path.addFirst(cur); cur = prev.get(cur); }
                pathOut.addAll(path);
            }
        }
        return cost;
    }

    private static double haversineKm(GeoPoint a, GeoPoint b) {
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

    // ── Listeners ─────────────────────────────────────────────────

    private void addListeners() {
        ToolTipManager.sharedInstance().registerComponent(this);

        addMouseWheelListener(e -> {
            double factor  = e.getWheelRotation() < 0 ? 1.12 : 1.0 / 1.12;
            double newZoom = Math.max(0.15, Math.min(zoom * factor, 14.0));
            panX = e.getX() - (e.getX() - panX) * (newZoom / zoom);
            panY = e.getY() - (e.getY() - panY) * (newZoom / zoom);
            zoom = newZoom;
            repaint();
        });

        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragStartX = e.getX(); dragStartY = e.getY();
                panStartX  = panX;    panStartY  = panY;
                if (editMode == EditMode.MOVE_SITE)
                    movingSite = findSiteAt(e.getX(), e.getY());
                else if (editMode == EditMode.EDIT_POLYGON && editingZone != null) {
                    List<GeoPoint> pts = zonePolygons.get(editingZone);
                    if (pts != null) draggedVertexIdx = findVertexAt(e.getX(), e.getY(), pts);
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (editMode == EditMode.MOVE_SITE && movingSite != null) {
                    double[] ll = screenToLatLon(e.getX(), e.getY());
                    movingSite.getCoordonnees().setLatitude(ll[0]);
                    movingSite.getCoordonnees().setLongitude(ll[1]);
                    repaint();
                } else if (editMode == EditMode.EDIT_POLYGON
                        && draggedVertexIdx >= 0 && editingZone != null) {
                    List<GeoPoint> pts = zonePolygons.get(editingZone);
                    if (pts != null && draggedVertexIdx < pts.size()) {
                        double[] ll = screenToLatLon(e.getX(), e.getY());
                        pts.get(draggedVertexIdx).setLatitude(ll[0]);
                        pts.get(draggedVertexIdx).setLongitude(ll[1]);
                        repaint();
                    }
                } else {
                    panX = panStartX + (e.getX() - dragStartX);
                    panY = panStartY + (e.getY() - dragStartY);
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                movingSite = null; draggedVertexIdx = -1;
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (Math.abs(e.getX() - dragStartX) > 5
                 || Math.abs(e.getY() - dragStartY) > 5) return;

                int btn = e.getButton();

                if (editMode == EditMode.CREATE_SITE) {
                    if (btn == MouseEvent.BUTTON1 && onCreateSiteAt != null)
                        onCreateSiteAt.accept(screenToLatLon(e.getX(), e.getY()));
                    return;
                }

                if (editMode == EditMode.CREATE_WAYPOINT) {
                    if (btn == MouseEvent.BUTTON1 && onCreateWaypointAt != null)
                        onCreateWaypointAt.accept(screenToLatLon(e.getX(), e.getY()));
                    return;
                }

                if (editMode == EditMode.ADD_ROUTE) {
                    if (btn == MouseEvent.BUTTON3) { routeStart = null; repaint(); return; }
                    if (btn == MouseEvent.BUTTON1) {
                        Site hit = findSiteAt(e.getX(), e.getY());
                        if (hit == null) return;
                        if (routeStart == null) {
                            routeStart = hit; repaint();
                        } else if (hit != routeStart) {
                            showAddRouteDialog(routeStart, hit);
                            routeStart = null; repaint();
                        }
                    }
                    return;
                }

                if (editMode == EditMode.EDIT_POLYGON && editingZone != null) {
                    List<GeoPoint> pts = zonePolygons.get(editingZone);
                    if (pts == null) return;
                    if (btn == MouseEvent.BUTTON3) {
                        int vi = findVertexAt(e.getX(), e.getY(), pts);
                        if (vi >= 0) { pts.remove(vi); repaint(); }
                    } else if (btn == MouseEvent.BUTTON1) {
                        if (e.getClickCount() == 2) {
                            if (!pts.isEmpty()) pts.remove(pts.size() - 1);
                            stopEditPolygon();
                        } else {
                            int vi = findVertexAt(e.getX(), e.getY(), pts);
                            if (vi < 0) {
                                double[] ll = screenToLatLon(e.getX(), e.getY());
                                pts.add(new GeoPoint(ll[0], ll[1])); repaint();
                            }
                        }
                    }
                    return;
                }

                // NORMAL mode
                if (btn == MouseEvent.BUTTON3) {
                    Site hit = findSiteAt(e.getX(), e.getY());
                    if (hit != null) {
                        showSiteContextMenu(hit, e.getX(), e.getY());
                    } else {
                        MapRoute rHit = findRouteAt(e.getX(), e.getY());
                        if (rHit != null) showRouteContextMenu(rHit, e.getX(), e.getY());
                        else              showMapContextMenu(e.getX(), e.getY());
                    }
                } else if (btn == MouseEvent.BUTTON1) {
                    selectedSite = findSiteAt(e.getX(), e.getY());
                    if (infoLabel != null) infoLabel.setText(buildInfo(selectedSite));
                    repaint();
                }
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }
}
