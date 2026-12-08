import java.time.LocalDateTime;

public class BikeTrip {
    long tripId;
    String sourceId;
    String bikeId;
    String rideableType;
    LocalDateTime startTime;
    LocalDateTime endTime;
    int durationSeconds;
    String startStationId;
    String startStationName;
    String endStationId;
    String endStationName;
    String memberType;
    double startLatitude;
    double startLongitude;
    double endLatitude;
    double endLongitude;

    BikeTrip() {
        this.tripId = 0;
        this.sourceId = "";
        this.bikeId = "";
        this.rideableType = "";
        this.startTime = null;
        this.endTime = null;
        this.durationSeconds = 0;
        this.startStationId = "";
        this.startStationName = "";
        this.endStationId = "";
        this.endStationName = "";
        this.memberType = "";

        // NaN means the coordinate is not available.
        this.startLatitude = Double.NaN;
        this.startLongitude = Double.NaN;
        this.endLatitude = Double.NaN;
        this.endLongitude = Double.NaN;
    }

    public String key() {
        return Long.toString(this.tripId);
    }

    public double distanceKm() {
        return Station.distanceKm(
                this.startLatitude,
                this.startLongitude,
                this.endLatitude,
                this.endLongitude);
    }
}