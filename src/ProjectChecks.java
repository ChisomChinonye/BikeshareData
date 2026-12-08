import java.io.File;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

public class ProjectChecks {
    private static int checks;

    private static void require(
            boolean condition, String description) {

        checks++;

        if (!condition) {
            throw new IllegalStateException(
                    "Check failed: " + description);
        }
    }

    private static BikeTrip trip(long id) {
        BikeTrip trip = new BikeTrip();

        trip.tripId = id;
        trip.sourceId = "test-" + id;
        trip.bikeId = "";
        trip.rideableType = "classic_bike";

        trip.startStationId = "A";
        trip.startStationName = "Station A";

        trip.endStationId = "B";
        trip.endStationName = "Station B";

        trip.startTime = LocalDateTime.of(
                2024, 1, 1, 12, 0);

        trip.durationSeconds = (int) (1000 - id);

        trip.endTime =
                trip.startTime.plusSeconds(trip.durationSeconds);

        trip.memberType = "member";

        return trip;
    }

    public static void main(String[] args) throws Exception {
        Station emptyStation =
                new Station("test", "Test station");

        require(
                !emptyStation.hasCoordinates()
                        && !emptyStation.hasStatus(),
                "A new station starts without coordinates or valid status");

        require(
                emptyStation.averageDistanceKm() == -1,
                "An unknown average distance uses -1");

        require(
                trip(1).distanceKm() == -1,
                "A trip without coordinates has an unknown distance");

        require(
                Station.distanceKm(-999, -999, 38.9, -77.0) == -1,
                "Unknown coordinate markers are rejected");

        require(
                Station.distanceKm(
                        Double.NaN, -77.0, 38.9, -77.0) == -1,
                "Invalid numeric coordinates are rejected");

        require(
                Station.distanceKm(
                        38.9, -77.0, 38.9, -77.0) == 0,
                "Identical locations have zero distance");

        double localDistance =
                Station.distanceKm(38.9, -77.0, 39.0, -77.0);

        require(
                localDistance > 11.119 && localDistance < 11.121,
                "The local latitude scale is applied correctly");

        double forward =
                Station.distanceKm(38.9, -77.0, 38.95, -77.05);

        double reverse =
                Station.distanceKm(38.95, -77.05, 38.9, -77.0);

        require(
                forward == reverse
                        && forward > 7.0 && forward < 7.1,
                "The local estimate is symmetric and uses both coordinate differences");

        BikeTrip nearbyTrip = trip(1);

        nearbyTrip.startLatitude = 38.9;
        nearbyTrip.startLongitude = -77.0;
        nearbyTrip.endLatitude = 38.91;
        nearbyTrip.endLongitude = -77.01;

        require(
                Algorithms.compare(
                        nearbyTrip, trip(2), "Distance") < 0,
                "Unknown distances sort after known distances");

        TripArray array = new TripArray();
        TripLinkedList list = new TripLinkedList();
        HashTable hash = new HashTable();
        MaxHeap heap = new MaxHeap();
        TripStack stack = new TripStack();
        SimpleQueue queue = new SimpleQueue();

        Station[] queueStations = new Station[181];

        for (int i = 1; i <= 180; i++) {
            queueStations[i] =
                    new Station("" + i, "Station " + i);
        }

        for (int i = 1; i <= 100; i++) {
            BikeTrip trip = trip(i);

            array.add(trip);
            list.add(trip);
            hash.put(trip.key(), trip);

            heap.add(
                    trip.key(), trip, trip.durationSeconds);

            stack.push(trip);
            queue.enqueue(queueStations[i]);
        }

        require(
                array.size() == 100
                        && list.size() == 100
                        && hash.size() == 100
                        && heap.size() == 100,
                "Resizing preserves sizes");

        require(
                array.search(50) == list.search(50)
                        && hash.get("50") == array.search(50),
                "Record search agrees");

        require(
                ((BikeTrip) heap.peek()).tripId == 1
                        && stack.peek().tripId == 100
                        && queue.peek().stationId.equals("1"),
                "Heap, LIFO and FIFO order");

        require(
                array.remove(1).tripId == 1
                        && list.remove(1).tripId == 1
                        && ((BikeTrip) hash.remove("1")).tripId == 1,
                "Head deletion");

        require(
                list.remove(100).tripId == 100
                        && list.remove(50).tripId == 50
                        && list.size() == 97,
                "Tail and middle deletion");

        list.add(trip(101));

        require(
                list.toArray()[97].tripId == 101,
                "Append after tail deletion");

        require(
                ((BikeTrip) heap.remove("17")).tripId == 17
                        && heap.search("17") == null,
                "Heap arbitrary deletion");

        int previous = Integer.MAX_VALUE;

        while (!heap.isEmpty()) {
            int current =
                    ((BikeTrip) heap.pop()).durationSeconds;

            require(
                    current <= previous,
                    "Heap order after repair");

            previous = current;
        }

        require(heap.pop() == null, "Empty heap");

        MaxHeap tied = new MaxHeap();

        tied.add("first", "first", 10);
        tied.add("second", "second", 10);

        require(
                tied.pop().equals("first"),
                "Stable heap priority ties");

        for (int i = 1; i <= 70; i++) {
            require(
                    queue.dequeue().stationId.equals("" + i),
                    "Circular queue initial order");
        }

        for (int i = 101; i <= 180; i++) {
            queue.enqueue(queueStations[i]);
        }

        require(
                queue.remove(queueStations[80])
                        && queue.size() == 109,
                "Queue deletion preserves circular order");

        require(
                stack.pop().tripId == 100
                        && stack.remove(50).tripId == 50,
                "Stack pop and arbitrary deletion");

        HashTable collisions = new HashTable();

        require(
                "Aa".hashCode() == "BB".hashCode(),
                "Known hash collision input");

        collisions.put("Aa", "first");
        collisions.put("BB", "second");
        collisions.remove("Aa");

        require(
                collisions.get("BB").equals("second"),
                "Chained collision deletion");

        for (int i = 0; i < 2000; i++) {
            collisions.put(
                    Integer.toString(i),
                    Integer.toString(i));
        }

        require(
                collisions.get("1500").equals("1500"),
                "Hash resize rehashes buckets");

        TripTree tree = new TripTree();

        tree.add(trip(50));
        tree.add(trip(30));
        tree.add(trip(70));
        tree.add(trip(60));
        tree.add(trip(80));

        require(
                tree.remove(50).tripId == 50
                        && tree.search(60) != null,
                "BST deletion with two children");

        require(
                tree.traverse("Inorder")[0].tripId == 30
                        && tree.traverse("Preorder")[0].tripId == 60,
                "Recursive traversal order");

        BikeTrip[] sorted = array.toArray();
        BikeTrip[] bubble = new BikeTrip[sorted.length];

        for (int i = 0; i < sorted.length; i++) {
            bubble[i] = sorted[i];
        }

        Algorithms.mergeSort(sorted, "Duration");
        Algorithms.bubbleSort(bubble, "Duration");

        for (int i = 0; i < sorted.length; i++) {
            require(
                    sorted[i].tripId == bubble[i].tripId,
                    "Merge and bubble sort agree");
        }

        Algorithms.mergeSort(sorted, "Trip ID");

        require(
                Algorithms.binarySearch(sorted, 75).tripId == 75
                        && Algorithms.binarySearch(sorted, 999) == null,
                "Binary search hit and miss");

        Station[] stations = {
                new Station("A", "A"),
                new Station("B", "B"),
                new Station("C", "C"),
                new Station("D", "D")
        };

        StationGraph graph = new StationGraph(stations);

        graph.addEdge(0, 1, 10);
        graph.addEdge(0, 2, 1);
        graph.addEdge(2, 1, 2);
        graph.addEdge(1, 2, 1);

        require(
                graph.bfs(0).length == 3
                        && graph.dfs(0).length == 3,
                "Traversal terminates on cycles and visits each vertex once");

        require(
                graph.dijkstra(0, 1).seconds == 3
                        && graph.dijkstra(0, 1).path.length == 3,
                "Dijkstra performs edge relaxation");

        require(
                graph.dijkstra(0, 3).path.length == 0
                        && graph.dijkstra(0, 0).seconds == 0,
                "Unreachable and same-source routes");

        CsvReader csv = new CsvReader(
                new StringReader(
                        "\"a,b\",\"two\"\"quotes\",\"line\nbreak\"\r\n"));

        String[] fields = csv.readRow();

        require(
                fields.length == 3
                        && fields[0].equals("a,b")
                        && fields[1].equals("two\"quotes")
                        && fields[2].equals("line\nbreak"),
                "Quoted CSV commas, quotes and line breaks");

        CsvReader bom = new CsvReader(
                new StringReader("\uFEFF\"column\",value\n"));

        require(
                bom.readRow()[0].equals("column"),
                "UTF-8 BOM before quoted header");

        Path temporary =
                Files.createTempDirectory("bikeshare-check-");

        try {
            Path legacy = temporary.resolve("legacy.csv");

            Files.writeString(
                    legacy,
                    "Duration,Start date,End date,"
                            + "Start station number,Start station,"
                            + "End station number,End station,"
                            + "Bike number,Member type\n"
                            + "120,1/2/2024 12:00,1/2/2024 12:02,"
                            + "1,\"Station, One\",2,Station Two,"
                            + "W001,Registered\n"
                            + "bad,1/2/2024 12:00,1/2/2024 12:02,"
                            + "1,A,2,B,W002,Casual\n");

            DataLoader.Result legacyData = DataLoader.load(
                    new File[] {legacy.toFile()}, null);

            require(
                    legacyData.trips.size() == 1
                            && legacyData.skipped == 1
                            && legacyData.trips.get(0)
                            .bikeId.equals("W001")
                            && legacyData.trips.get(0)
                            .memberType.equals("member"),
                    "Legacy schema and invalid row handling");

            BikeSystem system = BikeSystem.load(
                    new File[] {
                            new File("data/trips_2024_01_sample.csv")
                    },
                    new File("data/station_snapshot.csv"));

            require(
                    system.trips.size() == 10000
                            && system.linkedList.size() == 10000
                            && system.tripIndex.size() == 10000
                            && system.tree.size() == 10000,
                    "Complete default dataset load");

            require(
                    system.trips.get(0).bikeId.isEmpty(),
                    "Missing individual bike IDs remain unavailable");

            String originalSource =
                    system.trips.get(0).sourceId;

            long id = system.trips.get(0).tripId;

            system.delete(id);

            require(
                    system.tripIndex.get(Long.toString(id)) == null
                            && system.tree.search(id) == null
                            && system.linkedList.search(id) == null,
                    "Delete keeps every index consistent");

            system.undoDelete();

            BikeTrip restored = (BikeTrip)
                    system.tripIndex.get(Long.toString(id));

            require(
                    system.trips.size() == 10000
                            && restored.sourceId.equals(originalSource),
                    "Undo restores record and indices");

            DataLoader.Result duplicate = DataLoader.load(
                    new File[] {
                            new File("data/trips_2024_01_sample.csv")
                    },
                    null);

            require(
                    system.append(duplicate) == 0
                            && system.trips.size() == 10000,
                    "Repeated imports are idempotent");

            Path saved = temporary.resolve("roundtrip.csv");

            system.save(saved.toFile());

            DataLoader.Result roundtrip = DataLoader.load(
                    new File[] {saved.toFile()}, null);

            require(
                    roundtrip.trips.size() == 10000
                            && roundtrip.skipped == 0,
                    "Save and reload preserves records");

            BikeSystem.Allocation first = system.allocate(
                    true, 17, 60, 10,
                    214, 38.9072, -77.0369);

            BikeSystem.Allocation second = system.allocate(
                    true, 17, 60, 10,
                    214, 38.9072, -77.0369);

            require(
                    first.delivered <= 60
                            && first.stops <= 10
                            && first.details.equals(second.details),
                    "Allocation budget and reproducibility");

            Analytics analytics = new Analytics(system);

            require(
                    analytics.members
                            + analytics.casual
                            + analytics.unknown == system.trips.size()
                            && analytics.weekday
                            + analytics.weekend == system.trips.size(),
                    "Analytics totals reconcile");

        } finally {
            try (
                    java.nio.file.DirectoryStream<Path> paths =
                            Files.newDirectoryStream(temporary)
            ) {
                for (Path path : paths) {
                    Files.deleteIfExists(path);
                }
            }

            Files.deleteIfExists(temporary);
        }

        Files.createDirectories(Path.of("results"));

        if (args.length > 0 && args[0].equals("--full")) {
            DataLoader.Result full = DataLoader.load(
                    new File[] {
                            new File(
                                    "data/202401-capitalbikeshare-tripdata.zip")
                    },
                    null);

            require(
                    full.trips.size() > 180000
                            && full.skipped > 50000,
                    "Full official ZIP archive handles missing station IDs");

            Files.writeString(
                    Path.of("results", "full_archive_check.txt"),
                    "Full official January 2024 ZIP\nLoaded "
                            + full.trips.size()
                            + " records\nSkipped "
                            + full.skipped
                            + " invalid/incomplete rows\nDuplicates "
                            + full.duplicates + "\n");
        }

        Files.writeString(
                Path.of("results", "verification.txt"),
                checks + " assertions passed.\n"
                        + "Covered custom structures, "
                        + "hash collisions/resizing, CSV schemas, "
                        + "graph cycles, shortest paths,\n"
                        + "duplicate imports, save/reload, "
                        + "deletion/undo consistency, "
                        + "allocation budgets and analytics totals.\n");

        System.out.println(checks + " assertions passed.");
    }
}