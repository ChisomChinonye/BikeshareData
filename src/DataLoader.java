import java.io.File;
import java.io.FileReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class DataLoader {

    public static class Result {
        TripArray trips;
        Station[] stations;
        int skipped;
        int duplicates;
        String messages;
        HashTable sourceIds;

        public Result() {
            this.trips = new TripArray();
            this.stations = new Station[0];
            this.skipped = 0;
            this.duplicates = 0;
            this.messages = "";
            this.sourceIds = new HashTable();
        }
    }

    public static Result load(File[] files,
                              File stationFile) throws IOException {
        Result result = new Result();

        for (int i = 0; i < files.length; i++) {
            File file = files[i];

            if (file.getName().toLowerCase(Locale.ROOT)
                    .endsWith(".zip")) {

                try (ZipInputStream zip =
                             new ZipInputStream(
                                     new FileInputStream(file))) {

                    ZipEntry entry;
                    int csvCount = 0;

                    while ((entry = zip.getNextEntry()) != null) {
                        if (!entry.isDirectory()
                                && entry.getName().endsWith(".csv")
                                && !entry.getName()
                                .startsWith("__MACOSX/")) {

                            readTrips(
                                    new InputStreamReader(
                                            zip,
                                            StandardCharsets.UTF_8),
                                    result,
                                    entry.getName());

                            csvCount = csvCount + 1;
                        }

                        zip.closeEntry();
                    }

                    if (csvCount == 0) {
                        throw new IOException(
                                "The ZIP contains no CSV trip files");
                    }
                }
            } else {
                try (FileReader reader =
                             new FileReader(
                                     file,
                                     StandardCharsets.UTF_8)) {
                    readTrips(reader, result, file.getName());
                }
            }
        }

        if (result.trips.size() == 0) {
            throw new IOException(
                    "No valid trips found. Check the CSV headers and station IDs.");
        }

        if (stationFile != null) {
            result.stations = readStations(stationFile);
        }

        return result;
    }

    private static void readTrips(Reader reader,
                                  Result result,
                                  String filename) throws IOException {
        CsvReader csv = new CsvReader(reader);
        String[] header = csv.readRow();

        if (header == null) {
            throw new IOException("Empty CSV: " + filename);
        }

        int start = CsvReader.column(
                header, "startedat", "startdate", "starttime");

        int end = CsvReader.column(
                header, "endedat", "enddate", "endtime");

        int from = CsvReader.column(
                header, "startstationid", "startstationnumber");

        int to = CsvReader.column(
                header, "endstationid", "endstationnumber");

        if (start < 0 || end < 0 || from < 0 || to < 0) {
            throw new IOException(
                    "Required start/end timestamps or station ID headers are missing in "
                            + filename);
        }

        int fromName = CsvReader.column(
                header, "startstationname", "startstation");

        int toName = CsvReader.column(
                header, "endstationname", "endstation");

        int member = CsvReader.column(
                header, "membercasual", "membertype");

        int bike = CsvReader.column(
                header, "bikenumber", "bikeid");

        int rideId = CsvReader.column(
                header, "rideid", "sourceid");

        int type = CsvReader.column(header, "rideabletype");

        int duration = CsvReader.column(
                header, "duration", "durationseconds");

        int lat1 = CsvReader.column(
                header, "startlat", "startlatitude");

        int lon1 = CsvReader.column(
                header, "startlng", "startlongitude");

        int lat2 = CsvReader.column(
                header, "endlat", "endlatitude");

        int lon2 = CsvReader.column(
                header, "endlng", "endlongitude");

        String[] row;
        int line = 1;

        while ((row = csv.readRow()) != null) {
            line = line + 1;

            if (row.length == 1 && row[0].isBlank()) {
                continue;
            }

            try {
                if (row.length != header.length) {
                    throw new IllegalArgumentException(
                            "Incorrect number of columns");
                }

                BikeTrip trip = new BikeTrip();

                trip.startStationId = CsvReader.field(row, from);
                trip.endStationId = CsvReader.field(row, to);

                if (trip.startStationId.isEmpty()
                        || trip.endStationId.isEmpty()) {
                    throw new IllegalArgumentException(
                            "Missing station ID");
                }

                trip.startTime = parseTime(
                        CsvReader.field(row, start));

                trip.endTime = parseTime(
                        CsvReader.field(row, end));

                long seconds = Duration.between(
                        trip.startTime, trip.endTime).getSeconds();

                String durationText =
                        CsvReader.field(row, duration);

                if (!durationText.isEmpty()) {
                    double parsed =
                            Double.parseDouble(durationText);

                    if (parsed >= 0
                            && parsed <= Integer.MAX_VALUE) {
                        seconds = Math.round(parsed);
                    } else {
                        throw new IllegalArgumentException(
                                "Invalid duration");
                    }
                }

                if (trip.endTime.isBefore(trip.startTime)
                        || seconds < 0
                        || seconds > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException(
                            "Invalid trip timestamps or duration");
                }

                trip.durationSeconds = (int) seconds;

                trip.startStationName =
                        CsvReader.field(row, fromName);

                trip.endStationName =
                        CsvReader.field(row, toName);

                trip.bikeId = CsvReader.field(row, bike);
                trip.rideableType = CsvReader.field(row, type);

                trip.memberType = CsvReader.field(row, member)
                        .toLowerCase(Locale.ROOT);

                if (trip.memberType.equals("registered")) {
                    trip.memberType = "member";
                }

                if (trip.memberType.isEmpty()) {
                    trip.memberType = "unknown";
                }

                trip.startLatitude = coordinate(row, lat1, 90);
                trip.startLongitude = coordinate(row, lon1, 180);
                trip.endLatitude = coordinate(row, lat2, 90);
                trip.endLongitude = coordinate(row, lon2, 180);

                trip.sourceId = CsvReader.field(row, rideId);

                if (trip.sourceId.isEmpty()) {
                    trip.sourceId = trip.startTime
                            + "/" + trip.endTime
                            + "/" + trip.startStationId
                            + "/" + trip.endStationId
                            + "/" + trip.bikeId
                            + "/" + trip.memberType;
                }

                if (result.sourceIds.get(trip.sourceId) != null) {
                    result.duplicates = result.duplicates + 1;
                } else {
                    result.sourceIds.put(trip.sourceId, true);

                    trip.tripId = result.trips.size() + 1L;
                    result.trips.add(trip);
                }

            } catch (IllegalArgumentException ex) {
                recordSkipped(
                        result, filename, line, ex.getMessage());

            } catch (DateTimeParseException ex) {
                recordSkipped(
                        result, filename, line, ex.getMessage());
            }
        }
    }

    private static void recordSkipped(Result result,
                                      String filename,
                                      int line,
                                      String message) {
        result.skipped = result.skipped + 1;

        if (result.skipped <= 12) {
            result.messages = result.messages
                    + filename + " row " + line
                    + ": " + message + "\n";
        }
    }

    public static LocalDateTime parseTime(String text) {
        try {
            return LocalDateTime.parse(
                    text.replace(' ', 'T'));

        } catch (DateTimeParseException ignored) {
            return LocalDateTime.parse(
                    text,
                    DateTimeFormatter.ofPattern(
                            "M/d/yyyy H:mm[:ss]"));
        }
    }

    private static double coordinate(String[] row,
                                     int column,
                                     double limit) {
        String text = CsvReader.field(row, column);

        if (text.isEmpty()) {
            return -999;
        }

        double value = Double.parseDouble(text);

        if (value >= -limit && value <= limit) {
            return value;
        } else {
            throw new IllegalArgumentException(
                    "Invalid coordinates");
        }
    }

    public static Station[] readStations(File file)
            throws IOException {
        ArrayList<Station> records = new ArrayList<>();

        try (FileReader source =
                     new FileReader(file, StandardCharsets.UTF_8)) {

            CsvReader csv = new CsvReader(source);
            String[] header = csv.readRow();

            if (header == null) {
                throw new IOException("Empty station file");
            }

            int id = CsvReader.column(header, "stationid");
            int name = CsvReader.column(header, "stationname");
            int capacity = CsvReader.column(header, "totaldocks");
            int bikes = CsvReader.column(header, "availablebikes");
            int docks = CsvReader.column(header, "availabledocks");
            int active = CsvReader.column(header, "active");
            int time = CsvReader.column(header, "snapshottime");

            if (id < 0 || name < 0 || capacity < 0
                    || bikes < 0 || docks < 0) {
                throw new IOException(
                        "Station CSV requires station_id, station_name, "
                                + "total_docks, available_bikes, available_docks");
            }

            String[] row;

            while ((row = csv.readRow()) != null) {
                if (row.length == 1 && row[0].isBlank()) {
                    continue;
                }

                try {
                    if (row.length != header.length
                            || CsvReader.field(row, id).isEmpty()) {
                        throw new IllegalArgumentException(
                                "Invalid station row");
                    }

                    Station station = new Station(
                            CsvReader.field(row, id),
                            CsvReader.field(row, name));

                    station.latitude = coordinate(
                            row,
                            CsvReader.column(header, "latitude"),
                            90);

                    station.longitude = coordinate(
                            row,
                            CsvReader.column(header, "longitude"),
                            180);

                    station.totalDocks = Integer.parseInt(
                            CsvReader.field(row, capacity));

                    station.availableBikes = Integer.parseInt(
                            CsvReader.field(row, bikes));

                    station.availableDocks = Integer.parseInt(
                            CsvReader.field(row, docks));

                    if (station.totalDocks < 0
                            || station.availableBikes < -1
                            || station.availableDocks < -1) {
                        throw new IllegalArgumentException(
                                "Invalid station availability");
                    }

                    station.active = active < 0
                            || CsvReader.field(row, active).equals("1");

                    station.statusTime =
                            CsvReader.field(row, time);

                    records.add(station);

                } catch (IllegalArgumentException ex) {
                    throw new IOException(
                            "Invalid station row: " + ex.getMessage(),
                            ex);
                }
            }
        }

        Station[] result = new Station[records.size()];

        for (int i = 0; i < records.size(); i++) {
            result[i] = records.get(i);
        }

        return result;
    }
}