public class HashTable {

    private static class Entry {
        String key;
        Object value;
        Entry next;

        Entry(String key, Object value) {
            this.key = key;
            this.value = value;
            this.next = null;
        }
    }

    private Entry[] buckets;
    private int size;

    HashTable() {
        this.buckets = new Entry[16];
        this.size = 0;
    }

    public int size() {
        return size;
    }

    private int index(String key) {
        int position = key.hashCode() % buckets.length;

        if (position < 0) {
            position = position + buckets.length;
        }

        return position;
    }

    public Object get(String key) {
        int position = index(key);
        Entry current = buckets[position];

        while (current != null) {
            if (current.key.equals(key)) {
                return current.value;
            }

            current = current.next;
        }

        return null;
    }

    public void put(String key, Object value) {
        if (key == null || value == null) {
            throw new IllegalArgumentException(
                    "Key and value required");
        }

        int position = index(key);
        Entry current = buckets[position];

        while (current != null) {
            if (current.key.equals(key)) {
                current.value = value;
                return;
            }

            current = current.next;
        }

        Entry entry = new Entry(key, value);
        entry.next = buckets[position];
        buckets[position] = entry;

        this.size = this.size + 1;

        if (size > buckets.length * 0.75) {
            resize();
        }
    }

    private void resize() {
        Entry[] old = buckets;
        buckets = new Entry[old.length * 2];

        for (int i = 0; i < old.length; i++) {
            Entry current = old[i];

            while (current != null) {
                Entry next = current.next;
                int position = index(current.key);

                current.next = buckets[position];
                buckets[position] = current;

                current = next;
            }
        }
    }

    public Object remove(String key) {
        int position = index(key);
        Entry previous = null;
        Entry current = buckets[position];

        while (current != null) {
            if (current.key.equals(key)) {

                if (previous == null) {
                    buckets[position] = current.next;
                } else {
                    previous.next = current.next;
                }

                this.size = this.size - 1;
                return current.value;
            }

            previous = current;
            current = current.next;
        }

        return null;
    }

    public Object[] values() {
        Object[] result = new Object[size];
        int count = 0;

        for (int i = 0; i < buckets.length; i++) {
            Entry current = buckets[i];

            while (current != null) {
                result[count] = current.value;
                count = count + 1;
                current = current.next;
            }
        }

        return result;
    }
}