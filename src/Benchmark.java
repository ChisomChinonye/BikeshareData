import java.io.File;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public class Benchmark {
    private static volatile long checksum;

    private static class Store {
        String name;
        TripArray array;
        TripLinkedList list;
        HashTable table;
        MaxHeap heap;

        Store(String name) {
            this.name = name;

            if (name.equals("Array")) {
                this.array = new TripArray();
            } else if (name.equals("Linked list")) {
                this.list = new TripLinkedList();
            } else if (name.equals("Hash table")) {
                this.table = new HashTable();
            } else {
                this.heap = new MaxHeap();
            }
        }

        void add(BikeTrip trip) {
            if (name.equals("Array")) {
                array.add(trip);
            } else if (name.equals("Linked list")) {
                list.add(trip);
            } else if (name.equals("Hash table")) {
                table.put(trip.key(), trip);
            } else {
                heap.add(trip.key(), trip, trip.durationSeconds);
            }
        }

        BikeTrip get(long id, String key) {
            if (name.equals("Array")) {
                return array.search(id);
            } else if (name.equals("Linked list")) {
                return list.search(id);
            } else if (name.equals("Hash table")) {
                return (BikeTrip) table.get(key);
            } else {
                return (BikeTrip) heap.search(key);
            }
        }

        BikeTrip remove(long id, String key) {
            if (name.equals("Array")) {
                return array.remove(id);
            } else if (name.equals("Linked list")) {
                return list.remove(id);
            } else if (name.equals("Hash table")) {
                return (BikeTrip) table.remove(key);
            } else {
                return (BikeTrip) heap.remove(key);
            }
        }

        Object[] values() {
            if (name.equals("Array")) {
                return array.toArray();
            } else if (name.equals("Linked list")) {
                return list.toArray();
            } else if (name.equals("Hash table")) {
                return table.values();
            } else {
                return heap.values();
            }
        }
    }

    private static long usedMemory() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    private static double[] trial(
            BikeTrip[] records, String structure, int n) {

        Store data = new Store(structure);

        long[] searches = new long[1000];
        String[] searchKeys = new String[1000];

        int deletes = Math.min(100, n);
        long[] deleteIds = new long[deletes];
        String[] deleteKeys = new String[deletes];

        for (int i = 0; i < searches.length; i++) {
            searches[i] = records[(i * 37) % n].tripId;

            if (i % 2 == 1) {
                searches[i] += 1000000000L;
            }

            searchKeys[i] = Long.toString(searches[i]);
        }

        for (int i = 0; i < deletes; i++) {
            deleteIds[i] = records[i * n / deletes].tripId;
            deleteKeys[i] = Long.toString(deleteIds[i]);
        }

        ThreadMXBean cpu = ManagementFactory.getThreadMXBean();

        com.sun.management.ThreadMXBean allocation =
                (com.sun.management.ThreadMXBean) cpu;

        long threadId = Thread.currentThread().threadId();

        long allocatedStart = -1;

        if (allocation.isThreadAllocatedMemorySupported()) {
            allocatedStart = allocation.getThreadAllocatedBytes(threadId);
        }

        long cpuStart = -1;

        if (cpu.isCurrentThreadCpuTimeSupported()) {
            cpuStart = cpu.getCurrentThreadCpuTime();
        }

        long start = System.nanoTime();

        for (int i = 0; i < n; i++) {
            data.add(records[i]);
        }

        long afterInsert = System.nanoTime();
        long heapUsed = usedMemory();

        long allocatedEnd = -1;

        if (allocatedStart >= 0) {
            allocatedEnd = allocation.getThreadAllocatedBytes(threadId);
        }

        long found = 0;

        for (int i = 0; i < searches.length; i++) {
            BikeTrip trip = data.get(searches[i], searchKeys[i]);

            if (trip != null) {
                found++;
            }
        }

        long afterSearch = System.nanoTime();

        for (int i = 0; i < deletes; i++) {
            BikeTrip removed = data.remove(deleteIds[i], deleteKeys[i]);

            if (removed == null) {
                throw new IllegalStateException(
                        "Deletion failed in " + structure);
            }
        }

        long afterDelete = System.nanoTime();

        Object[] values = data.values();
        long sum = 0;

        for (Object value : values) {
            sum += ((BikeTrip) value).tripId;
        }

        long end = System.nanoTime();

        long cpuEnd = -1;

        if (cpuStart >= 0) {
            cpuEnd = cpu.getCurrentThreadCpuTime();
        }

        if (found != 500 || values.length != n - deletes) {
            throw new IllegalStateException(
                    "Benchmark correctness failed");
        }

        checksum = sum;

        double utilization = Double.NaN;

        if (cpuStart >= 0) {
            utilization = 100.0 * (cpuEnd - cpuStart) / (end - start);
        }

        double allocatedKiB = Double.NaN;

        if (allocatedStart >= 0) {
            allocatedKiB = (allocatedEnd - allocatedStart) / 1024.0;
        }

        return new double[] {
                (afterInsert - start) / 1e6,
                (afterSearch - afterInsert) / 1e6,
                (afterDelete - afterSearch) / 1e6,
                (end - afterDelete) / 1e6,
                allocatedKiB,
                heapUsed / 1024.0,
                utilization
        };
    }

    public static void run(BikeSystem system, Path output)
            throws Exception {

        Files.createDirectories(output);

        BikeTrip[] records = system.trips.toArray();

        int[] sizes = {100, 1000, 5000, 10000};

        String[] names = {
                "Array", "Linked list", "Hash table", "Max heap"
        };

        for (String name : names) {
            for (int i = 0; i < 3; i++) {
                trial(records, name, Math.min(1000, records.length));
            }
        }

        try (
                PrintWriter raw = new PrintWriter(
                        output.resolve("benchmark_trials.csv").toFile(),
                        "UTF-8");

                PrintWriter averages = new PrintWriter(
                        output.resolve("benchmark_averages.csv").toFile(),
                        "UTF-8")
        ) {
            raw.println(
                    "structure,records,trial,insert_all_ms,"
                            + "search_1000_ms,delete_100_ms,"
                            + "traverse_remaining_ms,allocated_insert_kib,"
                            + "heap_used_after_insert_kib,"
                            + "single_thread_cpu_percent");

            averages.println(
                    "structure,records,trials,insert_all_ms,"
                            + "search_1000_ms,delete_100_ms,"
                            + "traverse_remaining_ms,allocated_insert_kib,"
                            + "heap_used_after_insert_kib,"
                            + "single_thread_cpu_percent");

            for (int n : sizes) {
                if (n > records.length) {
                    continue;
                }

                for (String name : names) {
                    double[] total = new double[7];

                    for (int repetition = 1; repetition <= 5; repetition++) {
                        double[] values = trial(records, name, n);

                        raw.printf(
                                Locale.US, "%s,%d,%d",
                                name, n, repetition);

                        for (int i = 0; i < values.length; i++) {
                            total[i] += values[i];
                            raw.printf(Locale.US, ",%.6f", values[i]);
                        }

                        raw.println();
                    }

                    averages.printf(Locale.US, "%s,%d,5", name, n);

                    for (double value : total) {
                        averages.printf(Locale.US, ",%.6f", value / 5);
                    }

                    averages.println();
                }
            }
        }

        for (int warmup = 0; warmup < 3; warmup++) {
            BikeTrip[] copy =
                    new BikeTrip[Math.min(1000, records.length)];

            for (int i = 0; i < copy.length; i++) {
                copy[i] = records[i];
            }

            Algorithms.bubbleSort(copy, "Duration");

            for (int i = 0; i < copy.length; i++) {
                copy[i] = records[i];
            }

            Algorithms.mergeSort(copy, "Duration");
        }

        try (
                PrintWriter sorting = new PrintWriter(
                        output.resolve("sorting_trials.csv").toFile(),
                        "UTF-8")
        ) {
            sorting.println(
                    "algorithm,records,trial,milliseconds,correct");

            for (int n : sizes) {
                if (n > records.length) {
                    continue;
                }

                for (String name :
                        new String[] {"Bubble sort", "Merge sort"}) {

                    for (int repetition = 1; repetition <= 5; repetition++) {
                        BikeTrip[] copy = new BikeTrip[n];

                        for (int i = 0; i < n; i++) {
                            copy[i] = records[i];
                        }

                        long start = System.nanoTime();

                        if (name.equals("Bubble sort")) {
                            Algorithms.bubbleSort(copy, "Duration");
                        } else {
                            Algorithms.mergeSort(copy, "Duration");
                        }

                        double elapsed =
                                (System.nanoTime() - start) / 1e6;

                        for (int i = 1; i < n; i++) {
                            if (copy[i - 1].durationSeconds >
                                    copy[i].durationSeconds) {

                                throw new IllegalStateException(
                                        "Sort order");
                            }
                        }

                        checksum = copy[n - 1].tripId;

                        sorting.printf(
                                Locale.US,
                                "%s,%d,%d,%.6f,true%n",
                                name, n, repetition, elapsed);
                    }
                }
            }
        }

        try (
                PrintWriter heaps = new PrintWriter(
                        output.resolve("heap_removal_trials.csv").toFile(),
                        "UTF-8")
        ) {
            heaps.println(
                    "records,trial,remove_all_highest_ms,correct");

            for (int n : sizes) {
                if (n > records.length) {
                    continue;
                }

                for (int repetition = 1; repetition <= 5; repetition++) {
                    MaxHeap heap = new MaxHeap();

                    for (int i = 0; i < n; i++) {
                        heap.add(
                                records[i].key(),
                                records[i],
                                records[i].durationSeconds);
                    }

                    int previous = Integer.MAX_VALUE;
                    long start = System.nanoTime();

                    while (!heap.isEmpty()) {
                        int duration =
                                ((BikeTrip) heap.pop()).durationSeconds;

                        if (duration > previous) {
                            throw new IllegalStateException("Heap order");
                        }

                        previous = duration;
                    }

                    heaps.printf(
                            Locale.US,
                            "%d,%d,%.6f,true%n",
                            n,
                            repetition,
                            (System.nanoTime() - start) / 1e6);
                }
            }
        }

        try (
                PrintWriter policy = new PrintWriter(
                        output.resolve("redistribution_trials.csv").toFile(),
                        "UTF-8")
        ) {
            policy.println(
                    "seed,policy,hour,bike_budget,stop_limit,"
                            + "eligible,stops,delivered,demand_weighted_bikes");

            for (int seed = 214; seed < 224; seed++) {
                for (boolean priority : new boolean[] {false, true}) {
                    BikeSystem.Allocation allocation =
                            system.allocate(
                                    priority, 17, 60, 10,
                                    seed, 38.9072, -77.0369);

                    policy.printf(
                            Locale.US,
                            "%d,%s,17,60,10,%d,%d,%d,%.6f%n",
                            seed,
                            allocation.policy,
                            allocation.eligible,
                            allocation.stops,
                            allocation.delivered,
                            allocation.demandWeightedBikes);
                }
            }
        }

        Files.writeString(
                output.resolve("analytics.txt"),
                new Analytics(system).summary(system)
                        + "\n"
                        + new Analytics(system).routes(system));

        Files.writeString(
                output.resolve("environment.txt"),
                "Java " + System.getProperty("java.version")
                        + "\nOS " + System.getProperty("os.name")
                        + " " + System.getProperty("os.arch")
                        + "\nLogical processors "
                        + Runtime.getRuntime().availableProcessors()
                        + "\n"
                        + "Warmup 3 x 1000 per structure. "
                        + "Measured repetitions 5.\n"
                        + "Search batch 1000 queries, "
                        + "500 present and 500 absent. "
                        + "Delete batch 100 distinct IDs.\n"
                        + "Insertion includes n records. "
                        + "Traversal sums remaining trip IDs "
                        + "into a volatile checksum.\n"
                        + "Heap search/delete are arbitrary-key operations. "
                        + "Highest-priority removal is measured separately.\n"
                        + "Insertion allocation uses JVM per-thread "
                        + "allocated bytes. Heap-used readings "
                        + "include the whole running JVM.\n"
                        + "Both are memory proxies. They do not measure "
                        + "retained size of one structure. "
                        + "GC and JIT add noise.\n"
                        + "Thread CPU percentage uses current-thread CPU "
                        + "time divided by measured wall time.\n");
    }

    public static void main(String[] args) throws Exception {
        BikeSystem system = BikeSystem.load(
                new File[] {
                        new File("data/trips_2024_01_sample.csv")
                },
                new File("data/station_snapshot.csv"));

        run(system, Path.of("results"));

        System.out.println(
                "Benchmark complete. "
                        + "See results/benchmark_averages.csv "
                        + "and other result files.");
    }
}