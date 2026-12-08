public class Algorithms {

    public static int compare(BikeTrip first,
                              BikeTrip second,
                              String field) {
        switch (field) {
            case "Duration":
                if (first.durationSeconds < second.durationSeconds) {
                    return -1;
                } else if (first.durationSeconds > second.durationSeconds) {
                    return 1;
                } else {
                    return 0;
                }

            case "Start time":
                return first.startTime.compareTo(second.startTime);

            case "Time of day":
                return first.startTime.toLocalTime().compareTo(
                        second.startTime.toLocalTime());

            case "Distance":
                double firstDistance = first.distanceKm();
                double secondDistance = second.distanceKm();

                if (firstDistance < 0 && secondDistance < 0) {
                    return 0;
                } else if (firstDistance < 0) {
                    return 1;
                } else if (secondDistance < 0) {
                    return -1;
                } else if (firstDistance < secondDistance) {
                    return -1;
                } else if (firstDistance > secondDistance) {
                    return 1;
                } else {
                    return 0;
                }

            default:
                if (first.tripId < second.tripId) {
                    return -1;
                } else if (first.tripId > second.tripId) {
                    return 1;
                } else {
                    return 0;
                }
        }
    }

    public static void bubbleSort(BikeTrip[] trips, String field) {
        for (int last = trips.length - 1; last > 0; last--) {
            boolean swapped = false;

            for (int i = 0; i < last; i++) {
                if (compare(trips[i], trips[i + 1], field) > 0) {
                    BikeTrip temporary = trips[i];
                    trips[i] = trips[i + 1];
                    trips[i + 1] = temporary;

                    swapped = true;
                }
            }

            if (!swapped) {
                break;
            }
        }
    }

    public static void mergeSort(BikeTrip[] trips, String field) {
        BikeTrip[] temporary = new BikeTrip[trips.length];

        mergeSort(trips, temporary,
                0, trips.length - 1, field);
    }

    private static void mergeSort(BikeTrip[] trips,
                                  BikeTrip[] temporary,
                                  int low, int high,
                                  String field) {
        if (low >= high) {
            return;
        }

        int mid = low + (high - low) / 2;

        mergeSort(trips, temporary, low, mid, field);
        mergeSort(trips, temporary, mid + 1, high, field);

        merge(trips, temporary, low, mid, high, field);
    }

    private static void merge(BikeTrip[] trips, BikeTrip[] temporary,
                              int low, int mid, int high, String field) {
        int left = low;
        int right = mid + 1;
        int index = low;

        while (left <= mid && right <= high) {
            if (compare(trips[left], trips[right], field) <= 0) {
                temporary[index] = trips[left];
                left = left + 1;
            } else {
                temporary[index] = trips[right];
                right = right + 1;
            }

            index = index + 1;
        }

        while (left <= mid) {
            temporary[index] = trips[left];
            index = index + 1;
            left = left + 1;
        }

        while (right <= high) {
            temporary[index] = trips[right];
            index = index + 1;
            right = right + 1;
        }

        for (int i = low; i <= high; i++) {
            trips[i] = temporary[i];
        }
    }

    public static BikeTrip binarySearch(BikeTrip[] sortedById,
                                        long id) {
        return binarySearch(
                sortedById, id, 0, sortedById.length - 1);
    }

    private static BikeTrip binarySearch(BikeTrip[] sortedById,
                                         long id, int low, int high) {
        if (high < low) {
            return null;
        }

        int mid = low + (high - low) / 2;

        if (id == sortedById[mid].tripId) {
            return sortedById[mid];
        } else if (id < sortedById[mid].tripId) {
            return binarySearch(
                    sortedById, id, low, mid - 1);
        } else {
            return binarySearch(
                    sortedById, id, mid + 1, high);
        }
    }

    public static void sortStations(Station[] stations,
                                    String field) {
        Station[] temporary = new Station[stations.length];

        sortStations(stations, temporary,
                0, stations.length - 1, field);
    }

    private static double stationValue(Station station,
                                       String field) {
        switch (field) {
            case "Available bikes":
                return station.availableBikes;

            case "Ride frequency":
                return station.departures;

            case "Average distance":
                if (station.averageDistanceKm() < 0) {
                    return -1;
                }

                return station.averageDistanceKm();

            default:
                return station.totalTrips;
        }
    }

    private static void sortStations(Station[] stations,
                                     Station[] temporary,
                                     int low, int high,
                                     String field) {
        if (low >= high) {
            return;
        }

        int mid = low + (high - low) / 2;

        sortStations(stations, temporary, low, mid, field);
        sortStations(stations, temporary, mid + 1, high, field);

        int left = low;
        int right = mid + 1;
        int index = low;

        while (left <= mid && right <= high) {
            if (stationValue(stations[left], field)
                    >= stationValue(stations[right], field)) {
                temporary[index] = stations[left];
                index = index + 1;
                left = left + 1;
            } else {
                temporary[index] = stations[right];
                index = index + 1;
                right = right + 1;
            }
        }

        while (left <= mid) {
            temporary[index] = stations[left];
            index = index + 1;
            left = left + 1;
        }

        while (right <= high) {
            temporary[index] = stations[right];
            index = index + 1;
            right = right + 1;
        }

        for (int i = low; i <= high; i++) {
            stations[i] = temporary[i];
        }
    }
}