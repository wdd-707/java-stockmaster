package structure_geographique;

public class FrontiereGeographique {

    private GeoPoint centre;
    private double rayonKm;

    public FrontiereGeographique(GeoPoint centre, double rayonKm) {
        this.centre = centre;
        this.rayonKm = rayonKm;
    }

    public boolean contient(GeoPoint point) {
        if (centre == null || point == null || rayonKm < 0) {
            return false;
        }

        return calculerDistanceKm(centre, point) <= rayonKm;
    }

    private double calculerDistanceKm(GeoPoint a, GeoPoint b) {
        double rayonTerreKm = 6371;

        double lat1 = Math.toRadians(a.getLatitude());
        double lat2 = Math.toRadians(b.getLatitude());

        double dLat = Math.toRadians(b.getLatitude() - a.getLatitude());
        double dLon = Math.toRadians(b.getLongitude() - a.getLongitude());

        double x = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(x), Math.sqrt(1 - x));

        return rayonTerreKm * c;
    }

    public GeoPoint getCentre() {
        return centre;
    }

    public void setCentre(GeoPoint centre) {
        this.centre = centre;
    }

    public double getRayonKm() {
        return rayonKm;
    }

    public void setRayonKm(double rayonKm) {
        this.rayonKm = rayonKm;
    }
}
