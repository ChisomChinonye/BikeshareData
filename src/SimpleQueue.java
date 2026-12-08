public class SimpleQueue {
    private Station[] values;
    private int front;
    private int size;

    SimpleQueue() {
        this.values = new Station[16];
        this.front = 0;
        this.size = 0;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        if (size == 0) {
            return true;
        } else {
            return false;
        }
    }

    public void enqueue(Station value) {
        if (value == null) {
            throw new IllegalArgumentException( "A queue value is required");
        }

        if (size == values.length) {
            Station[] larger = new Station[values.length * 2];

            for (int i = 0; i < size; i++) {
                larger[i] = values[(front + i) % values.length];
            }

            values = larger;
            front = 0;
        }

        int position = (front + size) % values.length;
        values[position] = value;
        this.size = this.size + 1;
    }

    public Station peek() {
        if (isEmpty()) {
            return null;
        } else {
            return values[front];
        }
    }

    public Station dequeue() {
        if (isEmpty()) {
            return null;
        } else {
            Station result = values[front];

            values[front] = null;
            this.front = (this.front + 1) % values.length;
            this.size = this.size - 1;

            return result;
        }
    }

    public boolean contains(Station value) {
        for (int i = 0; i < size; i++) {
            int position = (front + i) % values.length;

            if (values[position].equals(value)) {
                return true;
            }
        }

        return false;
    }

    public boolean remove(Station value) {
        boolean removed = false;
        int originalSize = size;

        for (int i = 0; i < originalSize; i++) {
            Station item = dequeue();

            if (!removed && item.equals(value)) {
                removed = true;
            } else {
                enqueue(item);
            }
        }

        return removed;
    }

    public Station[] toArray() {
        Station[] result = new Station[size];

        for (int i = 0; i < size; i++) {
            int position = (front + i) % values.length;
            result[i] = values[position];
        }

        return result;
    }
}