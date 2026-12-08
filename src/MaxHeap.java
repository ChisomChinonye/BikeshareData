public class MaxHeap {

    private static class Entry {
        String key;
        Object value;
        double priority;
        long sequence;

        Entry(String key, Object value,
              double priority, long sequence) {
            this.key = key;
            this.value = value;
            this.priority = priority;
            this.sequence = sequence;
        }
    }

    private Entry[] heap;
    private int size;
    private long nextSequence;

    MaxHeap() {
        this.heap = new Entry[16];
        this.size = 0;
        this.nextSequence = 0;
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

    public void add(String key, Object value,
                    double priority) {
        if (value == null || key == null
                || !Double.isFinite(priority)) {
            throw new IllegalArgumentException(
                    "A key, value and finite priority are required");
        }

        if (size == heap.length) {
            Entry[] larger = new Entry[heap.length * 2];

            for (int i = 0; i < size; i++) {
                larger[i] = heap[i];
            }

            heap = larger;
        }

        heap[size] = new Entry(
                key, value, priority, nextSequence);

        this.nextSequence = this.nextSequence + 1;

        siftUp(size);

        this.size = this.size + 1;
    }

    private boolean higher(Entry first, Entry second) {
        if (first.priority > second.priority) {
            return true;
        } else if (first.priority < second.priority) {
            return false;
        } else if (first.sequence < second.sequence) {
            return true;
        } else {
            return false;
        }
    }

    private void swap(int first, int second) {
        Entry temporary = heap[first];
        heap[first] = heap[second];
        heap[second] = temporary;
    }

    private int siftUp(int index) {
        while (index > 0) {
            int parent = (index - 1) / 2;

            if (!higher(heap[index], heap[parent])) {
                break;
            }

            swap(index, parent);
            index = parent;
        }

        return index;
    }

    private void siftDown(int index) {
        while (2 * index + 1 < size) {
            int child = 2 * index + 1;

            if (child + 1 < size
                    && higher(heap[child + 1], heap[child])) {
                child = child + 1;
            }

            if (!higher(heap[child], heap[index])) {
                break;
            }

            swap(index, child);
            index = child;
        }
    }

    public Object peek() {
        if (isEmpty()) {
            return null;
        } else {
            return heap[0].value;
        }
    }

    public Object pop() {
        return removeAt(0);
    }

    private Object removeAt(int index) {
        if (index < 0 || index >= size) {
            return null;
        }

        Object removed = heap[index].value;

        this.size = this.size - 1;
        heap[index] = heap[size];
        heap[size] = null;

        if (index < size) {
            int position = siftUp(index);
            siftDown(position);
        }

        return removed;
    }

    public Object search(String key) {
        for (int i = 0; i < size; i++) {
            if (heap[i].key.equals(key)) {
                return heap[i].value;
            }
        }

        return null;
    }

    public Object remove(String key) {
        for (int i = 0; i < size; i++) {
            if (heap[i].key.equals(key)) {
                return removeAt(i);
            }
        }

        return null;
    }

    public Object[] values() {
        Object[] result = new Object[size];

        for (int i = 0; i < size; i++) {
            result[i] = heap[i].value;
        }

        return result;
    }
}
