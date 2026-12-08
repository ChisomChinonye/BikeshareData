import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Random;

public class BikeSystem {
    TripArray trips;
    TripLinkedList linkedList;
    HashTable tripIndex;
    HashTable stationIndex;
    HashTable sourceIndex;
    TripTree tree;
    Station[] stations;
    StationGraph graph;
    TripStack deleted;
    Station[] snapshot;
    long nextId;
    String loadNotes;

    BikeSystem(DataLoader.Result loaded) {
        this.trips = loaded.trips;
        this.snapshot = loaded.stations;
        this.deleted = new TripStack();
        this.nextId = 0;

        this.loadNotes = "Loaded " + trips.size()
                + " trips. Skipped " + loaded.skipped
                + " invalid rows and " + loaded.duplicates
                + " duplicate rides.\n" + loaded.messages;

        rebuild();
    }

    public static BikeSystem load(File[] files,
                                  File snapshot) throws IOException {
        return new BikeSystem(DataLoader.load(files, snapshot));
    }

    public BikeSystem copy() {
        DataLoader.Result loaded = new DataLoader.Result();

        for (int i = 0; i < trips.size(); i++) {
            loaded.trips.add(trips.get(i));
        }

        loaded.stations = snapshot;

        BikeSystem copy = new BikeSystem(loaded);
        BikeTrip[] history = deleted.toArray();

        for (int i = history.length - 1; i >= 0; i--) {
            copy.deleted.push(history[i]);
        }

        copy.nextId = nextId;
        copy.loadNotes = loadNotes;

        return copy;
    }

    private Station station(String id, String name) {
        Station value = (Station) stationIndex.get(id);

        if (value == null) {
            if (name.isEmpty()) {
                value = new Station(id, id);
            } else {
                value = new Station(id, name);
            }

            stationIndex.put(id, value);
        }

        return value;
    }

    private void rebuild() {
        linkedList = new TripLinkedList();
        tripIndex = new HashTable();
        stationIndex = new HashTable();
        sourceIndex = new HashTable();

        for (int i = 0; i < snapshot.length; i++) {
            Station original = snapshot[i];

            Station station = station(
                    original.stationId,
                    original.stationName);

            station.latitude = original.latitude;
            station.longitude = original.longitude;
            station.totalDocks = original.totalDocks;
            station.availableBikes = original.availableBikes;
            station.availableDocks = original.availableDocks;
            station.active = original.active;
            station.statusTime = original.statusTime;
        }

        for (int i = 0; i < trips.size(); i++) {
            BikeTrip trip = trips.get(i);

            if (trip.tripId + 1 > nextId) {
                nextId = trip.tripId + 1;
            }

            linkedList.add(trip);
            tripIndex.put(trip.key(), trip);
            sourceIndex.put(trip.sourceId, true);

            Station from = station(
                    trip.startStationId,
                    trip.startStationName);

            Station to = station(
                    trip.endStationId,
                    trip.endStationName);

            if (!from.hasCoordinates()) {
                from.latitude = trip.startLatitude;
                from.longitude = trip.startLongitude;
            }

            if (!to.hasCoordinates()) {
                to.latitude = trip.endLatitude;
                to.longitude = trip.endLongitude;
            }

            from.departures = from.departures + 1;
            from.totalTrips = from.totalTrips + 1;

            int hour = trip.startTime.getHour();

            from.hourlyDepartures[hour] =
                    from.hourlyDepartures[hour] + 1;

            to.arrivals = to.arrivals + 1;

            if (from != to) {
                to.totalTrips = to.totalTrips + 1;
            }

            double distance = trip.distanceKm();

            if (distance >= 0) {
                from.totalDistanceKm =
                        from.totalDistanceKm + distance;

                from.distanceCount = from.distanceCount + 1;
            }
        }

        Object[] values = stationIndex.values();
        stations = new Station[values.length];

        for (int i = 0; i < values.length; i++) {
            stations[i] = (Station) values[i];
            stations[i].graphIndex = i;
        }

        graph = new StationGraph(stations);

        for (int i = 0; i < trips.size(); i++) {
            BikeTrip trip = trips.get(i);

            Station from = (Station) stationIndex.get(
                    trip.startStationId);

            Station to = (Station) stationIndex.get(
                    trip.endStationId);

            graph.addEdge(
                    from.graphIndex,
                    to.graphIndex,
                    trip.durationSeconds);
        }

        tree = new TripTree();
        tree.build(trips.toArray());
    }

    public int append(DataLoader.Result loaded) {
        int added = 0;

        for (int i = 0; i < loaded.trips.size(); i++) {
            BikeTrip trip = loaded.trips.get(i);

            if (sourceIndex.get(trip.sourceId) == null) {
                trip.tripId = nextId;
                this.nextId = this.nextId + 1;

                trips.add(trip);
                sourceIndex.put(trip.sourceId, true);

                added = added + 1;
            }
        }

        rebuild();

        loadNotes = "Appended " + added
                + " rides. Skipped " + loaded.skipped
                + " invalid rows.\n" + loaded.messages;

        return added;
    }

    public BikeTrip delete(long id) {
        BikeTrip trip = trips.remove(id);

        if (trip != null) {
            deleted.push(trip);
            rebuild();
        }

        return trip;
    }

    public void insert(BikeTrip trip) {
        if (trip.startTime == null
                || trip.endTime == null
                || trip.endTime.isBefore(trip.startTime)
                || trip.durationSeconds < 0
                || trip.startStationId == null
                || trip.startStationId.isBlank()
                || trip.endStationId == null
                || trip.endStationId.isBlank()) {
            throw new IllegalArgumentException(
                    "Valid trip times, duration and station IDs are required");
        }

        if (trip.sourceId == null || trip.sourceId.isBlank()) {
            trip.sourceId = "manual-" + nextId;
        }

        if (sourceIndex.get(trip.sourceId) != null) {
            throw new IllegalArgumentException(
                    "Duplicate ride ID");
        }

        trip.tripId = nextId;
        this.nextId = this.nextId + 1;

        trips.add(trip);
        rebuild();
    }

    public BikeTrip undoDelete() {
        BikeTrip trip = deleted.pop();

        if (trip != null) {
            trips.add(trip);
            rebuild();
        }

        return trip;
    }

    public BikeTrip[] filter(String field, String query) {
        TripArray found = new TripArray();

        String target = query.trim()
                .toLowerCase(Locale.ROOT);

        if (field.equals("Trip ID")) {
            BikeTrip trip = (BikeTrip) tripIndex.get(target);

            if (trip != null) {
                found.add(trip);
            }

            return found.toArray();
        }

        for (int i = 0; i < trips.size(); i++) {
            BikeTrip trip = trips.get(i);
            boolean match;

            switch (field) {
                case "Bike ID":
                    match = trip.bikeId
                            .toLowerCase(Locale.ROOT)
                            .equals(target);
                    break;

                case "Station name":
                    match = trip.startStationName
                            .toLowerCase(Locale.ROOT)
                            .contains(target)
                            || trip.endStationName
                            .toLowerCase(Locale.ROOT)
                            .contains(target);
                    break;

                case "Station ID":
                    match = trip.startStationId.equals(target)
                            || trip.endStationId.equals(target);
                    break;

                case "Trip date":
                    match = trip.startTime.toLocalDate()
                            .toString().equals(target);
                    break;

                case "Member type":
                    match = trip.memberType.equals(target);
                    break;

                case "Duration seconds":
                    match = Integer.toString(
                            trip.durationSeconds).equals(target);
                    break;

                default:
                    match = false;
            }

            if (match) {
                found.add(trip);
            }
        }

        return found.toArray();
    }

    public double demand(Station station, int hour) {
        int maximum = 0;
        int maximumHour = 0;

        for (int i = 0; i < stations.length; i++) {
            Station candidate = stations[i];

            if (candidate.departures > maximum) {
                maximum = candidate.departures;
            }

            if (candidate.hourlyDepartures[hour] > maximumHour) {
                maximumHour = candidate.hourlyDepartures[hour];
            }
        }

        double overall = 0;

        if (maximum > 0) {
            overall = (double) station.departures / maximum;
        }

        double hourly = 0;

        if (maximumHour > 0) {
            hourly = (double) station.hourlyDepartures[hour]
                    / maximumHour;
        }

        return 0.7 * overall + 0.3 * hourly;
    }

    public double priority(Station station, int hour,
                           double vehicleLat,
                           double vehicleLon) {
        if (!station.hasStatus()) {
            return -1;
        }

        double shortage = 1.0
                - (double) station.availableBikes
                / station.totalDocks;

        if (shortage < 0) {
            shortage = 0;
        }

        double emptyDocks =
                (double) station.availableDocks
                        / station.totalDocks;

        double distance = Station.distanceKm(
                vehicleLat,
                vehicleLon,
                station.latitude,
                station.longitude);

        double proximity = 0;

        if (distance >= 0) {
            proximity = 1 / (1 + distance);
        }

        return 45 * shortage
                + 20 * emptyDocks
                + 25 * demand(station, hour)
                + 10 * proximity;
    }

    public static class Allocation {
        String policy;
        int eligible;
        int stops;
        int delivered;
        double demandWeightedBikes;
        String details;

        public Allocation() {
            this.policy = "";
            this.eligible = 0;
            this.stops = 0;
            this.delivered = 0;
            this.demandWeightedBikes = 0;
            this.details = "";
        }
    }

    public Allocation allocate(boolean priority,
                               int hour,
                               int bikes,
                               int stopLimit,
                               int seed,
                               double vehicleLat,
                               double vehicleLon) {
        if (hour < 0 || hour > 23
                || bikes < 0 || stopLimit < 0) {
            throw new IllegalArgumentException(
                    "Invalid redistribution parameters");
        }

        Station[] requests = new Station[stations.length];
        int size = 0;

        for (int i = 0; i < stations.length; i++) {
            Station station = stations[i];
            int target = (station.totalDocks + 1) / 2;

            if (station.hasStatus()
                    && station.availableDocks > 0
                    && station.availableBikes < target) {
                requests[size] = station;
                size = size + 1;
            }
        }

        Random random = new Random(seed);

        for (int i = size - 1; i > 0; i--) {
            int other = random.nextInt(i + 1);

            Station temporary = requests[i];
            requests[i] = requests[other];
            requests[other] = temporary;
        }

        SimpleQueue fifo = new SimpleQueue();
        MaxHeap heap = new MaxHeap();

        for (int i = 0; i < size; i++) {
            if (priority) {
                heap.add(
                        requests[i].stationId,
                        requests[i],
                        priority(
                                requests[i],
                                hour,
                                vehicleLat,
                                vehicleLon));
            } else {
                fifo.enqueue(requests[i]);
            }
        }

        Allocation result = new Allocation();

        if (priority) {
            result.policy = "Priority queue";
        } else {
            result.policy = "FIFO";
        }

        result.eligible = size;
        int remaining = bikes;

        while (remaining > 0 && result.stops < stopLimit) {
            Station station;

            if (priority) {
                station = (Station) heap.pop();
            } else {
                station = fifo.dequeue();
            }

            if (station == null) {
                break;
            }

            int requested = (station.totalDocks + 1) / 2
                    - station.availableBikes;

            if (requested > station.availableDocks) {
                requested = station.availableDocks;
            }

            int delivered = requested;

            if (delivered > remaining) {
                delivered = remaining;
            }

            remaining = remaining - delivered;
            result.delivered = result.delivered + delivered;
            result.stops = result.stops + 1;

            result.demandWeightedBikes =
                    result.demandWeightedBikes
                            + delivered * demand(station, hour);

            String line = String.format(
                    Locale.US,
                    "%s  %-32s  bikes delivered %d  score %.2f%n",
                    station.stationId,
                    station.stationName,
                    delivered,
                    priority(
                            station,
                            hour,
                            vehicleLat,
                            vehicleLon));

            result.details = result.details + line;
        }

        return result;
    }

    public void save(File file) throws IOException {
        Path absolute = file.toPath().toAbsolutePath();

        Path temporary = Files.createTempFile(
                absolute.getParent(), "bikeshare-", ".csv");

        try {
            try (BufferedWriter writer =
                         Files.newBufferedWriter(
                                 temporary,
                                 StandardCharsets.UTF_8)) {

                writer.write(
                        "ride_id,bike_id,rideable_type,started_at,"
                                + "ended_at,start_station_id,start_station_name,"
                                + "end_station_id,end_station_name,member_casual,"
                                + "duration_seconds,start_lat,start_lng,"
                                + "end_lat,end_lng\n");

                for (int i = 0; i < trips.size(); i++) {
                    BikeTrip trip = trips.get(i);

                    String[] values = {
                            trip.sourceId,
                            trip.bikeId,
                            trip.rideableType,
                            trip.startTime.toString(),
                            trip.endTime.toString(),
                            trip.startStationId,
                            trip.startStationName,
                            trip.endStationId,
                            trip.endStationName,
                            trip.memberType,
                            Integer.toString(trip.durationSeconds),
                            number(trip.startLatitude),
                            number(trip.startLongitude),
                            number(trip.endLatitude),
                            number(trip.endLongitude)
                    };

                    for (int j = 0; j < values.length; j++) {
                        if (j > 0) {
                            writer.write(',');
                        }

                        writer.write(
                                CsvReader.escape(values[j]));
                    }

                    writer.newLine();
                }
            }

            Files.move(
                    temporary,
                    absolute,
                    StandardCopyOption.REPLACE_EXISTING);

        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static String number(double value) {
        if (value >= -180 && value <= 180) {
            return Double.toString(value);
        } else {
            return "";
        }
    }
}