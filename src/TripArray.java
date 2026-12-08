public class TripArray {
    private BikeTrip[] values;
    private int size;

    TripArray() {
        this.values = new BikeTrip[16];
        this.size = 0;
    }

    public int size() {
        return size;
    }

    public BikeTrip get(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException();
        }

        return values[index];
    }

    public void add(BikeTrip trip) {
        if (size == values.length) {
            BikeTrip[] larger = new BikeTrip[values.length * 2];

            for (int i = 0; i < size; i++) {
                larger[i] = values[i];
            }

            values = larger;
        }

        this.values[this.size] = trip;
        this.size = this.size + 1;
    }

    public BikeTrip search(long id) {
        for (int i = 0; i < size; i++) {
            if (values[i].tripId == id) {
                return values[i];
            }
        }

        return null;
    }

    public BikeTrip remove(long id) {
        for (int i = 0; i < size; i++) {
            if (values[i].tripId == id) {
                BikeTrip removed = values[i];

                for (int j = i; j < size - 1; j++) {
                    values[j] = values[j + 1];
                }

                this.size = this.size - 1;
                this.values[this.size] = null;

                return removed;
            }
        }

        return null;
    }

    public BikeTrip[] toArray() {
        BikeTrip[] result = new BikeTrip[size];

        for (int i = 0; i < size; i++) {
            result[i] = values[i];
        }

        return result;
    }
}