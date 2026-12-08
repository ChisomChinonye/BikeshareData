public class TripLinkedList {

    private static class Node {
        BikeTrip trip;
        Node next;

        Node(BikeTrip value) {
            this.trip = value;
            this.next = null;
        }
    }

    private Node head;
    private Node tail;
    private int size;

    TripLinkedList() {
        this.head = null;
        this.tail = null;
        this.size = 0;
    }

    public int size() {
        return size;
    }

    public void add(BikeTrip trip) {
        Node node = new Node(trip);

        if (head == null) {
            head = node;
        } else {
            tail.next = node;
        }

        tail = node;
        this.size = this.size + 1;
    }

    public BikeTrip search(long id) {
        Node current = head;

        while (current != null) {
            if (current.trip.tripId == id) {
                return current.trip;
            }

            current = current.next;
        }

        return null;
    }

    public BikeTrip remove(long id) {
        Node previous = null;
        Node current = head;

        while (current != null) {
            if (current.trip.tripId == id) {
                if (previous == null) {
                    head = current.next;
                } else {
                    previous.next = current.next;
                }

                if (current == tail) {
                    tail = previous;
                }

                this.size = this.size - 1;
                return current.trip;
            }

            previous = current;
            current = current.next;
        }

        return null;
    }

    public BikeTrip[] toArray() {
        BikeTrip[] result = new BikeTrip[size];
        Node current = head;
        int index = 0;

        while (current != null) {
            result[index] = current.trip;
            index = index + 1;
            current = current.next;
        }

        return result;
    }
}