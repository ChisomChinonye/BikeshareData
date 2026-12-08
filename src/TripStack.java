public class TripStack {
    private BikeTrip[] values;
    private int top;

    TripStack() {
        this.values = new BikeTrip[16];
        this.top = -1;
    }

    public int size() {
        return top + 1;
    }

    public boolean isEmpty() {
        if (top == -1) {
            return true;
        } else {
            return false;
        }
    }

    public void push(BikeTrip trip) {
        if (top + 1 == values.length) {
            BikeTrip[] larger = new BikeTrip[values.length * 2];

            for (int i = 0; i < values.length; i++) {
                larger[i] = values[i];
            }

            values = larger;
        }

        this.top = this.top + 1;
        this.values[this.top] = trip;
    }

    public BikeTrip peek() {
        if (isEmpty()) {
            return null;
        } else {
            return values[top];
        }
    }

    public BikeTrip pop() {
        if (isEmpty()) {
            return null;
        } else {
            BikeTrip trip = values[top];

            this.values[this.top] = null;
            this.top = this.top - 1;

            return trip;
        }
    }

    public BikeTrip search(long id) {
        for (int i = top; i >= 0; i--) {
            if (values[i].tripId == id) {
                return values[i];
            }
        }

        return null;
    }

    public BikeTrip remove(long id) {
        for (int i = top; i >= 0; i--) {
            if (values[i].tripId == id) {
                BikeTrip removed = values[i];

                for (int j = i; j < top; j++) {
                    values[j] = values[j + 1];
                }

                this.values[this.top] = null;
                this.top = this.top - 1;

                return removed;
            }
        }

        return null;
    }

    public BikeTrip[] toArray() {
        BikeTrip[] result = new BikeTrip[size()];

        for (int i = 0; i <= top; i++) {
            result[i] = values[top - i];
        }

        return result;
    }
}