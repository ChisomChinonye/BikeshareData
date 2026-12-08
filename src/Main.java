import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.concurrent.Callable;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

public class Main extends JPanel implements ActionListener {
    private BikeSystem system;
    private boolean busy;

    private final JLabel status = new JLabel("Ready");

    private final DefaultTableModel tripModel =
            new DefaultTableModel(
                    new String[] {
                            "Trip ID", "Ride ID", "Start", "From",
                            "To", "Seconds", "Rider", "Bike ID"
                    }, 0) {

                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private final JTable tripTable = new JTable(tripModel);

    private final JTextArea overview = area();
    private final JTextArea routeOutput = area();
    private final JTextArea policyOutput = area();

    private final JTabbedPane tabs = new JTabbedPane();

    private final JComboBox<String> searchField =
            new JComboBox<>(
                    new String[] {
                            "Trip ID",
                            "Bike ID",
                            "Station name",
                            "Station ID",
                            "Trip date",
                            "Member type",
                            "Duration seconds"
                    });

    private final JTextField searchText = new JTextField(13);

    private final JComboBox<String> sortField =
            new JComboBox<>(
                    new String[] {
                            "Duration", "Trip ID", "Start time",
                            "Time of day", "Distance"
                    });

    private final JComboBox<String> stationSort =
            new JComboBox<>(
                    new String[] {
                            "Station popularity",
                            "Ride frequency",
                            "Average distance",
                            "Available bikes"
                    });

    private final JComboBox<String> chartChoice =
            new JComboBox<>(
                    new String[] {
                            "Starting hours",
                            "Trip durations",
                            "Monthly rides",
                            "Member categories",
                            "Weekday and weekend",
                            "Route frequency"
                    });

    private final JComboBox<String> treeOrder =
            new JComboBox<>(
                    new String[] {
                            "Inorder", "Preorder", "Postorder"
                    });

    private final ChartPanel chart = new ChartPanel();
    private final GraphPanel graphPanel = new GraphPanel();

    private final DefaultTableModel stationModel =
            new DefaultTableModel(
                    new String[] {
                            "Station ID",
                            "Name",
                            "Trips",
                            "Departures",
                            "Bikes",
                            "Docks",
                            "Capacity",
                            "Estimated mean km",
                            "Status"
                    }, 0) {

                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private final JTextField fromStation =
            new JTextField("31229", 8);

    private final JTextField toStation =
            new JTextField("31623", 8);

    private final JSpinner hour =
            new JSpinner(new SpinnerNumberModel(17, 0, 23, 1));

    private final JSpinner budget =
            new JSpinner(new SpinnerNumberModel(60, 0, 10000, 5));

    private final JSpinner stops =
            new JSpinner(new SpinnerNumberModel(10, 0, 1000, 1));

    private final JTextField vehicleLat =
            new JTextField("38.9072", 8);

    private final JTextField vehicleLon =
            new JTextField("-77.0369", 8);

    Main(BikeSystem loaded) {
        super(new BorderLayout(0, 10));

        system = loaded;

        setBackground(new Color(245, 247, 250));
        setBorder(
                BorderFactory.createEmptyBorder(16, 20, 12, 20));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel(
                "Capital Bikeshare  /  Data Analytics and Routes");

        title.setFont(new Font("SansSerif", Font.BOLD, 23));
        title.setForeground(new Color(23, 40, 62));

        header.add(title, BorderLayout.NORTH);

        JPanel toolbar = row();

        button(toolbar, "Load CSV / ZIP", "load");
        button(toolbar, "Append months", "append");
        button(toolbar, "Load station snapshot", "stations");
        button(toolbar, "Save processed CSV", "save");
        button(toolbar, "Run benchmarks", "benchmark");

        header.add(toolbar, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        tabs.addTab("Overview", new JScrollPane(overview));
        tabs.addTab("Trips and structures", tripTab());
        tabs.addTab("Stations", stationTab());
        tabs.addTab("Routes and graph", graphTab());
        tabs.addTab("Redistribution", policyTab());
        tabs.addTab("Charts", chartTab());

        add(tabs, BorderLayout.CENTER);

        status.setBorder(
                BorderFactory.createEmptyBorder(3, 3, 3, 3));

        add(status, BorderLayout.SOUTH);

        refresh();
    }

    private static JTextArea area() {
        JTextArea text = new JTextArea();

        text.setEditable(false);
        text.setFont(new Font("Monospaced", Font.PLAIN, 13));
        text.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        return text;
    }

    private static JPanel row() {
        return new JPanel(
                new FlowLayout(FlowLayout.LEFT, 8, 7));
    }

    private void button(
            JPanel panel, String label, String command) {

        JButton button = new JButton(label);

        button.setActionCommand(command);
        button.addActionListener(this);

        panel.add(button);
    }

    public void actionPerformed(ActionEvent event) {
        if (this.busy) {
            this.status.setText(
                    "Wait for the current operation to finish.");
            return;
        }

        String command = event.getActionCommand();

        try {
            switch (command) {
                case "load":
                    chooseTrips(false);
                    break;

                case "append":
                    chooseTrips(true);
                    break;

                case "stations":
                    chooseStations();
                    break;

                case "save":
                    save();
                    break;

                case "benchmark":
                    benchmark();
                    break;

                case "search":
                    displayTrips(
                            this.system.filter(
                                    (String) this.searchField
                                            .getSelectedItem(),
                                    this.searchText.getText()));
                    break;

                case "show":
                    displayTrips(this.system.trips.toArray());
                    break;

                case "add":
                    addTrip();
                    break;

                case "delete":
                    deleteSelected();
                    break;

                case "undo":
                    undoDeletion();
                    break;

                case "merge":
                    sort(false);
                    break;

                case "bubble":
                    sort(true);
                    break;

                case "binary":
                    binarySearch();
                    break;

                case "tree":
                    displayTrips(
                            this.system.tree.traverse(
                                    (String) this.treeOrder
                                            .getSelectedItem()));
                    break;

                case "list":
                    displayTrips(
                            this.system.linkedList.toArray());
                    break;

                case "sortStations":
                    displayStations();
                    break;

                case "route":
                    showRoute();
                    break;

                case "bfs":
                    traverseGraph(false);
                    break;

                case "dfs":
                    traverseGraph(true);
                    break;

                case "compare":
                    comparePolicies();
                    break;

                case "chart":
                    this.chart.repaint();
                    break;

                default:
                    this.status.setText("Unknown operation.");
            }
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void binarySearch() {
        long id = Long.parseLong(
                this.searchText.getText().trim());

        BikeTrip[] values = this.system.trips.toArray();

        Algorithms.mergeSort(values, "Trip ID");

        BikeTrip found = Algorithms.binarySearch(values, id);

        if (found == null) {
            displayTrips(new BikeTrip[0]);
        } else {
            displayTrips(new BikeTrip[] {found});
        }
    }

    private void undoDeletion() {
        task(
                "Restoring trip...",
                new Callable<BikeSystem>() {
                    public BikeSystem call() {
                        BikeSystem copy = system.copy();
                        copy.undoDelete();
                        return copy;
                    }
                });
    }

    private void showError(Exception error) {
        JOptionPane.showMessageDialog(
                this,
                error.getMessage(),
                "Operation could not finish",
                JOptionPane.ERROR_MESSAGE);
    }

    private void task(
            String description, Callable<BikeSystem> work) {

        busy = true;
        status.setText(description);

        new SwingWorker<BikeSystem, Void>() {
            protected BikeSystem doInBackground()
                    throws Exception {

                return work.call();
            }

            protected void done() {
                busy = false;

                try {
                    system = get();
                    refresh();
                } catch (Exception ex) {
                    status.setText(
                            "Operation failed. Previous dataset is available.");

                    Throwable cause = ex.getCause();

                    if (cause == null) {
                        showError(new Exception(ex.getMessage()));
                    } else {
                        showError(new Exception(cause.getMessage()));
                    }
                }
            }
        }.execute();
    }

    private JPanel tripTab() {
        JPanel content = new JPanel(new BorderLayout());
        JPanel controls = new JPanel(new GridLayout(2, 1));

        JPanel search = row();

        search.add(searchField);
        search.add(searchText);

        button(search, "Search", "search");
        button(search, "Show all", "show");
        button(search, "Add trip", "add");
        button(search, "Delete selected", "delete");
        button(search, "Undo deletion", "undo");

        controls.add(search);

        JPanel algorithms = row();

        algorithms.add(sortField);

        button(algorithms, "Merge sort", "merge");
        button(algorithms, "Bubble sort", "bubble");
        button(algorithms, "Binary search ID", "binary");

        algorithms.add(this.treeOrder);

        button(algorithms, "Tree traversal", "tree");
        button(algorithms, "Linked-list traversal", "list");

        controls.add(algorithms);

        content.add(controls, BorderLayout.NORTH);

        tripTable.setRowHeight(24);
        tripTable.setAutoCreateRowSorter(false);

        content.add(
                new JScrollPane(tripTable),
                BorderLayout.CENTER);

        return content;
    }

    private JPanel stationTab() {
        JPanel content = new JPanel(new BorderLayout());
        JPanel controls = row();

        controls.add(stationSort);
        button(controls, "Sort stations", "sortStations");

        content.add(controls, BorderLayout.NORTH);

        JTable table = new JTable(stationModel);
        table.setRowHeight(24);

        content.add(
                new JScrollPane(table),
                BorderLayout.CENTER);

        return content;
    }

    private JPanel graphTab() {
        JPanel content = new JPanel(new BorderLayout());
        JPanel controls = row();

        controls.add(new JLabel("From station ID"));
        controls.add(fromStation);

        controls.add(new JLabel("To station ID"));
        controls.add(toStation);

        button(controls, "Dijkstra route", "route");
        button(controls, "BFS", "bfs");
        button(controls, "DFS", "dfs");

        content.add(controls, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                graphPanel,
                new JScrollPane(routeOutput));

        split.setResizeWeight(0.7);

        content.add(split, BorderLayout.CENTER);

        return content;
    }

    private Station requireStation(String id) {
        Station station =
                (Station) system.stationIndex.get(id.trim());

        if (station == null) {
            throw new IllegalArgumentException(
                    "Station ID was not found: " + id);
        }

        return station;
    }

    private void showRoute() {
        Station from = requireStation(fromStation.getText());
        Station to = requireStation(toStation.getText());

        StationGraph.Route route = system.graph.dijkstra(
                from.graphIndex, to.graphIndex);

        graphPanel.path = route.path;

        routeOutput.setText(
                system.graph.describe(route)
                        + "\n"
                        + "Weights use observed mean ride duration. "
                        + "Straight lines show station connections.\n");

        graphPanel.repaint();
    }

    private void traverseGraph(boolean depthFirst) {
        Station start = requireStation(fromStation.getText());

        int[] order;
        String traversalName;

        if (depthFirst) {
            order = system.graph.dfs(start.graphIndex);
            traversalName = "DFS";
        } else {
            order = system.graph.bfs(start.graphIndex);
            traversalName = "BFS";
        }

        String output = traversalName + " visiting "
                + order.length + " reachable stations\n\n";

        for (int i = 0; i < order.length; i++) {
            int index = order[i];

            output = output + system.stations[index].stationId
                    + "  " + system.stations[index].stationName
                    + "\n";
        }

        routeOutput.setText(output);
        routeOutput.setCaretPosition(0);
    }

    private JPanel policyTab() {
        JPanel content = new JPanel(new BorderLayout());
        JPanel controls = row();

        controls.add(new JLabel("Hour"));
        controls.add(hour);

        controls.add(new JLabel("Bike budget"));
        controls.add(budget);

        controls.add(new JLabel("Stops"));
        controls.add(stops);

        controls.add(
                new JLabel("Vehicle latitude / longitude"));

        controls.add(vehicleLat);
        controls.add(vehicleLon);

        button(
                controls,
                "Compare FIFO and priority",
                "compare");

        content.add(controls, BorderLayout.NORTH);

        content.add(
                new JScrollPane(policyOutput),
                BorderLayout.CENTER);

        return content;
    }

    private void comparePolicies() {
        double latitude =
                Double.parseDouble(vehicleLat.getText());

        double longitude =
                Double.parseDouble(vehicleLon.getText());

        if (!Double.isFinite(latitude)
                || Math.abs(latitude) > 90
                || !Double.isFinite(longitude)
                || Math.abs(longitude) > 180) {

            throw new IllegalArgumentException(
                    "Valid vehicle coordinates are required");
        }

        String output = "BICYCLE REDISTRIBUTION COMPARISON\n"
                + "Local distance estimates use "
                + "DC-area coordinate scales.\n\n";

        output = output
                + "Hypothetical request arrival order uses seed 214. "
                + "Each policy starts with the same inventory.\n";

        output = output + "Demand uses loaded trip counts. "
                + "Availability uses the supplied snapshot.\n";

        output = output
                + "Priority = 45 * bike shortage "
                + "+ 20 * empty-dock fraction "
                + "+ 25 * demand + 10 * proximity.\n";

        output = output
                + "Target inventory is half station capacity. "
                + "Snapshot values stay fixed between policy runs.\n\n";

        for (int i = 0; i < 2; i++) {
            boolean priority = false;

            if (i == 1) {
                priority = true;
            }

            BikeSystem.Allocation allocation = system.allocate(
                    priority,
                    (Integer) hour.getValue(),
                    (Integer) budget.getValue(),
                    (Integer) stops.getValue(),
                    214,
                    latitude,
                    longitude);

            output = output + allocation.policy + "\n";

            output = output + String.format(
                    Locale.US,
                    "Eligible stations %d | stops %d | "
                            + "bikes delivered %d | "
                            + "demand-weighted bikes %.3f%n",
                    allocation.eligible,
                    allocation.stops,
                    allocation.delivered,
                    allocation.demandWeightedBikes);

            output = output + allocation.details + "\n";
        }

        policyOutput.setText(output);
        policyOutput.setCaretPosition(0);
    }

    private JPanel chartTab() {
        JPanel content = new JPanel(new BorderLayout());
        JPanel controls = row();

        controls.add(chartChoice);
        button(controls, "Show chart", "chart");

        content.add(controls, BorderLayout.NORTH);
        content.add(chart, BorderLayout.CENTER);

        return content;
    }

    private void refresh() {
        overview.setText(
                new Analytics(system).summary(system)
                        + "\n" + system.loadNotes);

        overview.setCaretPosition(0);

        displayTrips(system.trips.toArray());
        displayStations();

        try {
            comparePolicies();
        } catch (IllegalArgumentException ex) {
            policyOutput.setText(
                    "Check the redistribution settings: "
                            + ex.getMessage());
        }

        graphPanel.path = new int[0];

        graphPanel.repaint();
        chart.repaint();

        status.setText(
                system.trips.size() + " trips | "
                        + system.stations.length + " stations | "
                        + system.graph.edgeCount
                        + " observed routes | View limit 2000 trip rows. "
                        + "Searches and analytics use all records.");
    }

    private void displayTrips(BikeTrip[] trips) {
        tripModel.setRowCount(0);

        for (int i = 0; i < Math.min(2000, trips.length); i++) {
            BikeTrip trip = trips[i];

            tripModel.addRow(
                    new Object[] {
                            trip.tripId,
                            trip.sourceId,
                            trip.startTime,
                            trip.startStationName,
                            trip.endStationName,
                            trip.durationSeconds,
                            trip.memberType,
                            trip.bikeId
                    });
        }

        status.setText(
                "Matched " + trips.length
                        + " trips. Displaying "
                        + Math.min(2000, trips.length)
                        + " rows.");
    }

    private void displayStations() {
        Station[] ranked = new Station[system.stations.length];

        for (int i = 0; i < ranked.length; i++) {
            ranked[i] = system.stations[i];
        }

        Algorithms.sortStations(
                ranked, (String) stationSort.getSelectedItem());

        stationModel.setRowCount(0);

        for (Station station : ranked) {
            Object bikeDisplay = "unknown";

            if (station.availableBikes >= 0) {
                bikeDisplay = station.availableBikes;
            }

            Object dockDisplay = "unknown";

            if (station.availableDocks >= 0) {
                dockDisplay = station.availableDocks;
            }

            Object capacityDisplay = "unknown";

            if (station.totalDocks >= 0) {
                capacityDisplay = station.totalDocks;
            }

            String distanceDisplay = "unknown";

            if (station.averageDistanceKm() >= 0) {
                distanceDisplay = String.format(
                        Locale.US,
                        "%.2f",
                        station.averageDistanceKm());
            }

            String statusDisplay = "Unavailable or inconsistent";

            if (station.hasStatus()) {
                statusDisplay = station.statusTime;
            }

            stationModel.addRow(
                    new Object[] {
                            station.stationId,
                            station.stationName,
                            station.totalTrips,
                            station.departures,
                            bikeDisplay,
                            dockDisplay,
                            capacityDisplay,
                            distanceDisplay,
                            statusDisplay
                    });
        }
    }

    private void chooseTrips(boolean append) {
        JFileChooser chooser = new JFileChooser("data");
        chooser.setMultiSelectionEnabled(true);

        if (chooser.showOpenDialog(this)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File[] files = chooser.getSelectedFiles();

        task(
                "Reading data files...",
                new Callable<BikeSystem>() {
                    public BikeSystem call() throws Exception {
                        DataLoader.Result loaded =
                                DataLoader.load(files, null);

                        if (append) {
                            BikeSystem copy = system.copy();
                            copy.append(loaded);
                            return copy;
                        }

                        loaded.stations = system.snapshot;

                        return new BikeSystem(loaded);
                    }
                });
    }

    private void chooseStations() {
        JFileChooser chooser = new JFileChooser("data");

        if (chooser.showOpenDialog(this)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();

        task(
                "Loading station snapshot...",
                new Callable<BikeSystem>() {
                    public BikeSystem call() throws Exception {
                        Station[] stations =
                                DataLoader.readStations(file);

                        DataLoader.Result loaded =
                                new DataLoader.Result();

                        loaded.trips = system.trips;
                        loaded.stations = stations;

                        return new BikeSystem(loaded);
                    }
                });
    }

    private void save() {
        JFileChooser chooser = new JFileChooser();

        chooser.setSelectedFile(
                new File("processed_trips.csv"));

        if (chooser.showSaveDialog(this)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();

        task(
                "Saving processed CSV...",
                new Callable<BikeSystem>() {
                    public BikeSystem call() throws Exception {
                        system.save(file);
                        return system;
                    }
                });
    }

    private void sort(boolean bubble) {
        String field = (String) sortField.getSelectedItem();
        BikeTrip[] trips = system.trips.toArray();

        busy = true;
        status.setText("Sorting " + trips.length + " trips...");

        new SwingWorker<BikeTrip[], Void>() {
            protected BikeTrip[] doInBackground() {
                if (bubble) {
                    Algorithms.bubbleSort(trips, field);
                } else {
                    Algorithms.mergeSort(trips, field);
                }

                return trips;
            }

            protected void done() {
                busy = false;

                try {
                    displayTrips(get());
                } catch (Exception ex) {
                    showError(ex);
                }
            }
        }.execute();
    }

    private void deleteSelected() {
        int row = tripTable.getSelectedRow();

        if (row < 0) {
            throw new IllegalArgumentException(
                    "Select a trip row first");
        }

        long id = (Long) tripModel.getValueAt(row, 0);

        task(
                "Deleting trip and rebuilding indexes...",
                new Callable<BikeSystem>() {
                    public BikeSystem call() throws Exception {
                        BikeSystem copy = system.copy();
                        copy.delete(id);
                        return copy;
                    }
                });
    }

    private void addTrip() {
        JTextField from =
                new JTextField(fromStation.getText());

        JTextField to =
                new JTextField(toStation.getText());

        JTextField start =
                new JTextField("2024-01-15 17:00:00");

        JTextField duration = new JTextField("600");

        JComboBox<String> member =
                new JComboBox<>(
                        new String[] {"member", "casual"});

        Object[] fields = {
                "Start station ID",
                from,
                "End station ID",
                to,
                "Start date/time",
                start,
                "Duration in seconds",
                duration,
                "Rider category",
                member
        };

        if (JOptionPane.showConfirmDialog(
                this,
                fields,
                "Add a trip",
                JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {

            return;
        }

        Station source = requireStation(from.getText());
        Station destination = requireStation(to.getText());

        int seconds = Integer.parseInt(duration.getText());

        if (seconds < 0) {
            throw new IllegalArgumentException(
                    "Duration must be nonnegative");
        }

        LocalDateTime time =
                DataLoader.parseTime(start.getText());

        BikeTrip trip = new BikeTrip();

        trip.startStationId = source.stationId;
        trip.startStationName = source.stationName;

        trip.endStationId = destination.stationId;
        trip.endStationName = destination.stationName;

        trip.startTime = time;
        trip.endTime = time.plusSeconds(seconds);
        trip.durationSeconds = seconds;

        trip.memberType = (String) member.getSelectedItem();

        trip.bikeId = "";
        trip.rideableType = "";

        trip.startLatitude = source.latitude;
        trip.startLongitude = source.longitude;

        trip.endLatitude = destination.latitude;
        trip.endLongitude = destination.longitude;

        task(
                "Adding trip...",
                new Callable<BikeSystem>() {
                    public BikeSystem call() throws Exception {
                        BikeSystem copy = system.copy();
                        copy.insert(trip);
                        return copy;
                    }
                });
    }

    private void benchmark() {
        task(
                "Running five repetitions per dataset size...",
                new Callable<BikeSystem>() {
                    public BikeSystem call() throws Exception {
                        Benchmark.run(system, Path.of("results"));
                        return system;
                    }
                });
    }

    private class ChartPanel extends JPanel {
        ChartPanel() {
            setBackground(Color.WHITE);
        }

        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            Analytics analytics = new Analytics(system);

            String choice =
                    (String) chartChoice.getSelectedItem();

            long[] values;
            String[] labels;

            switch (choice) {
                case "Trip durations":
                    values = analytics.durationBins;

                    labels = new String[] {
                            "<5 min", "5-9", "10-19",
                            "20-29", "30-59", "60+"
                    };
                    break;

                case "Member categories":
                    values = new long[] {
                            analytics.members,
                            analytics.casual,
                            analytics.unknown
                    };

                    labels = new String[] {
                            "Member", "Casual", "Other"
                    };
                    break;

                case "Weekday and weekend":
                    values = new long[] {
                            analytics.weekday,
                            analytics.weekend
                    };

                    labels = new String[] {
                            "Weekday", "Weekend"
                    };
                    break;

                case "Monthly rides":
                    values = new long[analytics.monthCount];
                    labels = new String[values.length];

                    for (int i = 0; i < analytics.monthCount; i++) {
                        labels[i] =
                                analytics.monthlyLabels[i].toString();

                        values[i] = analytics.monthlyCounts[i];
                    }
                    break;

                case "Route frequency":
                    values = new long[10];
                    labels = new String[10];

                    for (int from = 0;
                         from < system.stations.length; from++) {

                        for (StationGraph.Edge edge =
                             system.graph.adjacency[from];
                             edge != null;
                             edge = edge.next) {

                            for (int place = 0;
                                 place < values.length; place++) {

                                if (edge.frequency > values[place]) {
                                    for (int j = values.length - 1;
                                         j > place; j--) {

                                        values[j] = values[j - 1];
                                        labels[j] = labels[j - 1];
                                    }

                                    values[place] = edge.frequency;

                                    labels[place] =
                                            system.stations[from].stationId
                                                    + "/"
                                                    + system.stations[edge.to]
                                                    .stationId;

                                    break;
                                }
                            }
                        }
                    }
                    break;

                default:
                    values = analytics.hours;
                    labels = new String[24];

                    for (int i = 0; i < 24; i++) {
                        labels[i] = Integer.toString(i);
                    }
            }

            g.setColor(new Color(23, 40, 62));
            g.setFont(new Font("SansSerif", Font.BOLD, 20));

            g.drawString(
                    choice + " in loaded records",
                    35, 40);

            long maximum = 1;

            for (long value : values) {
                maximum = Math.max(maximum, value);
            }

            int left = 65;
            int bottom = getHeight() - 65;

            int height = Math.max(1, bottom - 85);
            int width = Math.max(1, getWidth() - 100);

            g.setFont(
                    new Font("SansSerif", Font.PLAIN, 11));

            for (int tick = 0; tick <= 4; tick++) {
                int y = bottom - height * tick / 4;

                g.setColor(new Color(225, 230, 235));
                g.drawLine(left, y, left + width, y);

                g.setColor(Color.DARK_GRAY);

                g.drawString(
                        Long.toString(maximum * tick / 4),
                        10, y + 4);
            }

            for (int i = 0; i < values.length; i++) {
                int step =
                        width / Math.max(1, values.length);

                int barHeight =
                        (int) ((double) values[i] / maximum * height);

                g.setColor(new Color(192, 38, 56));

                g.fillRect(
                        left + i * step + 4,
                        bottom - barHeight,
                        Math.max(2, step - 9),
                        barHeight);

                g.setColor(Color.DARK_GRAY);

                String label = "";

                if (labels[i] != null) {
                    label = labels[i];
                }

                g.drawString(
                        label,
                        left + i * step + 3,
                        bottom + 23);

                if (values.length <= 12) {
                    g.drawString(
                            Long.toString(values[i]),
                            left + i * step + 4,
                            bottom - barHeight - 7);
                }
            }

            g.dispose();
        }
    }

    private class GraphPanel extends JPanel {
        int[] path = new int[0];

        double minLatitude;
        double maxLatitude;
        double minLongitude;
        double maxLongitude;

        GraphPanel() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(900, 340));
        }

        private int x(double longitude) {
            return 25 + (int) (
                    (longitude - minLongitude)
                            / Math.max(0.001, maxLongitude - minLongitude)
                            * (getWidth() - 50));
        }

        private int y(double latitude) {
            return getHeight() - 25 - (int) (
                    (latitude - minLatitude)
                            / Math.max(0.001, maxLatitude - minLatitude)
                            * (getHeight() - 60));
        }

        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            minLatitude = 90;
            maxLatitude = -90;
            minLongitude = 180;
            maxLongitude = -180;

            for (Station station : system.stations) {
                if (station.totalTrips > 0
                        && station.hasCoordinates()) {

                    minLatitude =
                            Math.min(minLatitude, station.latitude);

                    maxLatitude =
                            Math.max(maxLatitude, station.latitude);

                    minLongitude =
                            Math.min(minLongitude, station.longitude);

                    maxLongitude =
                            Math.max(maxLongitude, station.longitude);
                }
            }

            g.setColor(new Color(221, 227, 233));

            for (int from = 0;
                 from < system.stations.length; from++) {

                Station source = system.stations[from];

                if (!source.hasCoordinates()) {
                    continue;
                }

                for (StationGraph.Edge edge =
                     system.graph.adjacency[from];
                     edge != null;
                     edge = edge.next) {

                    Station destination = system.stations[edge.to];

                    if (edge.frequency >= 3
                            && destination.hasCoordinates()) {

                        g.drawLine(
                                x(source.longitude),
                                y(source.latitude),
                                x(destination.longitude),
                                y(destination.latitude));
                    }
                }
            }

            g.setColor(new Color(24, 91, 125));

            for (Station station : system.stations) {
                if (station.totalTrips > 0
                        && station.hasCoordinates()) {

                    g.fillOval(
                            x(station.longitude) - 2,
                            y(station.latitude) - 2,
                            5, 5);
                }
            }

            g.setColor(new Color(192, 38, 56));
            g.setStroke(new BasicStroke(3));

            for (int i = 0; i < path.length; i++) {
                Station station = system.stations[path[i]];

                if (i > 0) {
                    Station previous =
                            system.stations[path[i - 1]];

                    g.drawLine(
                            x(previous.longitude),
                            y(previous.latitude),
                            x(station.longitude),
                            y(station.latitude));
                }

                g.fillOval(
                        x(station.longitude) - 4,
                        y(station.latitude) - 4,
                        9, 9);

                g.drawString(
                        station.stationId,
                        x(station.longitude) + 5,
                        y(station.latitude) - 5);
            }

            g.setColor(Color.DARK_GRAY);

            g.drawString(
                    "Geographic station network. "
                            + "Gray edges have at least 3 observed trips. "
                            + "Red marks the selected route.",
                    20, 20);

            g.dispose();
        }
    }

    private static void layout(java.awt.Container container) {
        container.doLayout();

        for (java.awt.Component child :
                container.getComponents()) {

            if (child instanceof java.awt.Container) {
                layout((java.awt.Container) child);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);

        if (args.length > 0 && args[0].equals("--check")) {
            ProjectChecks.main(new String[0]);
            return;
        }

        if (args.length > 0 && args[0].equals("--benchmark")) {
            Benchmark.main(new String[0]);
            return;
        }

        File sample =
                new File("data/trips_2024_01_sample.csv");

        File snapshot =
                new File("data/station_snapshot.csv");

        BikeSystem loaded = BikeSystem.load(
                new File[] {sample}, snapshot);

        if (args.length > 0 && args[0].equals("--demo")) {
            System.out.println(
                    new Analytics(loaded).summary(loaded));

            BikeSystem.Allocation allocation =
                    loaded.allocate(
                            true, 17, 60, 10,
                            214, 38.9072, -77.0369);

            System.out.println(allocation.details);
            return;
        }

        UIManager.setLookAndFeel(
                UIManager.getCrossPlatformLookAndFeelClassName());

        SwingUtilities.invokeAndWait(
                new Runnable() {
                    public void run() {
                        Main app = new Main(loaded);

                        if (args.length > 0
                                && args[0].equals("--render")) {

                            try {
                                new File(
                                        "results/screenshots").mkdirs();

                                app.setSize(1400, 900);
                                app.addNotify();

                                for (int i = 0;
                                     i < app.tabs.getTabCount(); i++) {

                                    app.tabs.setSelectedIndex(i);

                                    if (i == 3) {
                                        app.showRoute();
                                    }

                                    layout(app);
                                    layout(app);

                                    BufferedImage image =
                                            new BufferedImage(
                                                    1400,
                                                    900,
                                                    BufferedImage.TYPE_INT_RGB);

                                    Graphics2D g =
                                            image.createGraphics();

                                    app.printAll(g);
                                    g.dispose();

                                    ImageIO.write(
                                            image,
                                            "png",
                                            new File(
                                                    "results/screenshots/tab-"
                                                            + i + ".png"));
                                }
                            } catch (Exception ex) {
                                throw new RuntimeException(ex);
                            }
                        } else {
                            JFrame frame = new JFrame(
                                    "Capital Bikeshare - COSC 214");

                            frame.setDefaultCloseOperation(
                                    JFrame.EXIT_ON_CLOSE);

                            frame.setContentPane(app);
                            frame.setSize(1400, 900);

                            frame.setMinimumSize(
                                    new Dimension(1150, 760));

                            frame.setLocationRelativeTo(null);
                            frame.setVisible(true);
                        }
                    }
                });
    }
}