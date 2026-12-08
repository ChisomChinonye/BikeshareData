import java.time.DayOfWeek;
import java.time.YearMonth;
import java.util.Locale;

public class Analytics {
    long[] hours;
    long[] months;
    long[] durationBins;

    long weekday;
    long weekend;
    long members;
    long casual;
    long unknown;
    long totalSeconds;

    YearMonth[] monthlyLabels;
    long[] monthlyCounts;
    int monthCount;

    Analytics(BikeSystem system) {
        this.hours = new long[24];
        this.months = new long[12];
        this.durationBins = new long[6];

        this.weekday = 0;
        this.weekend = 0;
        this.members = 0;
        this.casual = 0;
        this.unknown = 0;
        this.totalSeconds = 0;

        this.monthlyLabels = new YearMonth[12];
        this.monthlyCounts = new long[12];
        this.monthCount = 0;

        for (int i = 0; i < system.trips.size(); i++) {
            BikeTrip trip = system.trips.get(i);

            int hour = trip.startTime.getHour();
            int monthIndex = trip.startTime.getMonthValue() - 1;

            hours[hour] = hours[hour] + 1;
            months[monthIndex] = months[monthIndex] + 1;

            countMonth(YearMonth.from(trip.startTime));

            DayOfWeek day = trip.startTime.getDayOfWeek();

            if (day == DayOfWeek.SATURDAY ||
                    day == DayOfWeek.SUNDAY) {
                weekend = weekend + 1;
            } else {
                weekday = weekday + 1;
            }

            if (trip.memberType.equals("member")) {
                members = members + 1;
            } else if (trip.memberType.equals("casual")) {
                casual = casual + 1;
            } else {
                unknown = unknown + 1;
            }

            totalSeconds = totalSeconds + trip.durationSeconds;

            int minutes = trip.durationSeconds / 60;
            int bin;

            if (minutes < 5) {
                bin = 0;
            } else if (minutes < 10) {
                bin = 1;
            } else if (minutes < 20) {
                bin = 2;
            } else if (minutes < 30) {
                bin = 3;
            } else if (minutes < 60) {
                bin = 4;
            } else {
                bin = 5;
            }

            durationBins[bin] = durationBins[bin] + 1;
        }
    }

    private void countMonth(YearMonth month) {
        int position = 0;

        while (position < monthCount &&
                monthlyLabels[position].compareTo(month) < 0) {
            position = position + 1;
        }

        if (position < monthCount &&
                monthlyLabels[position].equals(month)) {
            monthlyCounts[position] = monthlyCounts[position] + 1;
        } else {
            if (monthCount == monthlyLabels.length) {
                YearMonth[] newLabels =
                        new YearMonth[monthlyLabels.length * 2];

                long[] newCounts =
                        new long[monthlyCounts.length * 2];

                for (int i = 0; i < monthCount; i++) {
                    newLabels[i] = monthlyLabels[i];
                    newCounts[i] = monthlyCounts[i];
                }

                monthlyLabels = newLabels;
                monthlyCounts = newCounts;
            }

            for (int i = monthCount; i > position; i--) {
                monthlyLabels[i] = monthlyLabels[i - 1];
                monthlyCounts[i] = monthlyCounts[i - 1];
            }

            monthlyLabels[position] = month;
            monthlyCounts[position] = 1;

            this.monthCount = this.monthCount + 1;
        }
    }

    public String summary(BikeSystem system) {
        String text = "DATASET SUMMARY\n\n";

        text = text + "Trips loaded  " + system.trips.size() + "\n";
        text = text + "Stations  " + system.stations.length + "\n";

        text = text + "Directed observed routes  "
                + system.graph.edgeCount + "\n";

        if (system.trips.size() == 0) {
            text = text + "Mean duration  unavailable (empty dataset)\n";
        } else {
            text = text + String.format(
                    Locale.US,
                    "Mean duration  %.2f minutes%n",
                    (double) totalSeconds / system.trips.size() / 60);
        }

        text = text + "Member rides  " + members
                + "\nCasual rides  " + casual
                + "\nOther/unknown rider category  " + unknown + "\n";

        text = text + "Weekday rides  " + weekday
                + "\nWeekend rides  " + weekend + "\n";

        int peak = 0;

        for (int i = 1; i < hours.length; i++) {
            if (hours[i] > hours[peak]) {
                peak = i;
            }
        }

        text = text + "Peak starting hour  " + peak
                + ":00  (" + hours[peak] + " rides)\n";

        text = text + "\nMONTHLY COUNTS\n";

        for (int i = 0; i < monthCount; i++) {
            text = text + monthlyLabels[i]
                    + "  " + monthlyCounts[i] + "\n";
        }

        int representedMonths = 0;

        for (int i = 0; i < months.length; i++) {
            if (months[i] > 0) {
                representedMonths = representedMonths + 1;
            }
        }

        if (representedMonths < 12) {
            text = text
                    + "A full seasonal comparison needs additional months.\n";
        }

        Station[] ranked = new Station[system.stations.length];

        for (int i = 0; i < ranked.length; i++) {
            ranked[i] = system.stations[i];
        }

        Algorithms.sortStations(ranked, "Station popularity");

        text = text + "\nTOP 20 BUSIEST STATIONS\n"
                + "Trip count includes departures and arrivals, "
                + "with a same-station trip counted once.\n";

        int limit = 20;

        if (ranked.length < limit) {
            limit = ranked.length;
        }

        for (int i = 0; i < limit; i++) {
            text = text + String.format(
                    Locale.US,
                    "%2d. %s  %s  (%d trips)%n",
                    i + 1,
                    ranked[i].stationId,
                    ranked[i].stationName,
                    ranked[i].totalTrips);
        }

        text = text + "\nLEAST USED STATIONS WITH OBSERVED TRIPS\n";

        int displayed = 0;

        for (int i = ranked.length - 1;
             i >= 0 && displayed < 10; i--) {

            if (ranked[i].totalTrips > 0) {
                text = text + ranked[i].stationId
                        + "  " + ranked[i].stationName
                        + "  (" + ranked[i].totalTrips + " trips)\n";

                displayed = displayed + 1;
            }
        }

        int zero = 0;

        for (int i = 0; i < ranked.length; i++) {
            if (ranked[i].totalTrips == 0) {
                zero = zero + 1;
            }
        }

        text = text + "Snapshot stations with no rides in this dataset  "
                + zero + "\n";

        text = text + "\nMOST CONNECTED STATIONS\n"
                + "Distinct outbound destinations in the observed graph.\n";

        boolean[] used = new boolean[system.stations.length];

        int connectedLimit = 10;

        if (used.length < connectedLimit) {
            connectedLimit = used.length;
        }

        for (int i = 0; i < connectedLimit; i++) {
            int best = -1;

            for (int j = 0; j < used.length; j++) {
                if (!used[j] &&
                        (best == -1 ||
                                system.graph.degree(j) > system.graph.degree(best))) {
                    best = j;
                }
            }

            used[best] = true;

            text = text + system.stations[best].stationId
                    + "  " + system.stations[best].stationName
                    + "  " + system.graph.degree(best) + "\n";
        }

        return text;
    }

    public String routes(BikeSystem system) {
        String text = "MOST FREQUENT OBSERVED ROUTES\n\n";

        StationGraph.Edge[] edges = new StationGraph.Edge[20];
        int[] sources = new int[20];

        for (int from = 0; from < system.stations.length; from++) {
            StationGraph.Edge edge = system.graph.adjacency[from];

            while (edge != null) {
                for (int place = 0; place < edges.length; place++) {
                    if (edges[place] == null ||
                            edge.frequency > edges[place].frequency) {

                        for (int k = edges.length - 1; k > place; k--) {
                            edges[k] = edges[k - 1];
                            sources[k] = sources[k - 1];
                        }

                        edges[place] = edge;
                        sources[place] = from;
                        break;
                    }
                }

                edge = edge.next;
            }
        }

        for (int i = 0; i < edges.length && edges[i] != null; i++) {
            text = text + String.format(
                    Locale.US,
                    "%s to %s  %d rides  mean %.2f minutes%n",
                    system.stations[sources[i]].stationName,
                    system.stations[edges[i].to].stationName,
                    edges[i].frequency,
                    edges[i].weight() / 60);
        }

        return text;
    }
}