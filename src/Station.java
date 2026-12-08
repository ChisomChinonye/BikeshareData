public class Station {
    String stationId;
    String stationName;
    double latitude;
    double longitude;
    int totalDocks;
    int availableBikes;
    int availableDocks;
    boolean active;
    String statusTime;
    int totalTrips;
    int departures;
    int arrivals;
    int[] hourlyDepartures;
    double totalDistanceKm;
    int distanceCount;
    int graphIndex;

    Station(String id, String name) {
        this.stationId = id;
        this.stationName = name;
        this.latitude = -999;
        this.longitude = -999;
        this.totalDocks = -1;
        this.availableBikes = -1;
        this.availableDocks = -1;
        this.active = false;
        this.statusTime = "";
        this.totalTrips = 0;
        this.departures = 0;
        this.arrivals = 0;
        this.hourlyDepartures = new int[24];
        this.totalDistanceKm = 0;
        this.distanceCount = 0;
        this.graphIndex = 0;
    }

    public boolean hasStatus() {
        if (active
                && totalDocks > 0
                && availableBikes >= 0
                && availableDocks >= 0
                && availableBikes + availableDocks <= totalDocks) {
            return true;
        } else {
            return false;
        }
    }

    public boolean hasCoordinates() {
        if (latitude >= -90 && latitude <= 90
                && longitude >= -180 && longitude <= 180) {
            return true;
        } else {
            return false;
        }
    }

    public double averageDistanceKm() {
        if (distanceCount == 0) {
            return -1;
        } else {
            return totalDistanceKm / distanceCount;
        }
    }

    // Estimates straight-line distance in the Washington, DC area.
    public static double distanceKm(double lat1, double lon1,
                                    double lat2, double lon2) {
        if (lat1 >= -90 && lat1 <= 90
                && lon1 >= -180 && lon1 <= 180
                && lat2 >= -90 && lat2 <= 90
                && lon2 >= -180 && lon2 <= 180) {

            double northSouth = (lat2 - lat1) * 111.2;
            double eastWest = (lon2 - lon1) * 86.4;

            double distanceSquared =
                    northSouth * northSouth + eastWest * eastWest;

            return Math.sqrt(distanceSquared);
        } else {
            return -1;
        }
    }
}