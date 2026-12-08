public class TripTree {

    private static class Node {
        BikeTrip trip;
        Node left;
        Node right;

        Node(BikeTrip trip) {
            this.trip = trip;
            this.left = null;
            this.right = null;
        }
    }

    private Node root;
    private int size;

    TripTree() {
        this.root = null;
        this.size = 0;
    }

    public int size() {
        return size;
    }

    public BikeTrip search(long id) {
        Node current = root;

        while (current != null) {
            if (id == current.trip.tripId) {
                return current.trip;
            }

            if (id < current.trip.tripId) {
                current = current.left;
            } else {
                current = current.right;
            }
        }

        return null;
    }

    public void add(BikeTrip trip) {
        if (search(trip.tripId) == null) {
            this.size = this.size + 1;
        }

        root = insert(root, trip);
    }

    private Node insert(Node node, BikeTrip trip) {
        if (node == null) {
            return new Node(trip);
        }

        if (trip.tripId < node.trip.tripId) {
            node.left = insert(node.left, trip);
        } else if (trip.tripId > node.trip.tripId) {
            node.right = insert(node.right, trip);
        } else {
            node.trip = trip;
        }

        return node;
    }

    public BikeTrip remove(long id) {
        BikeTrip removed = search(id);

        if (removed != null) {
            root = delete(root, id);
            this.size = this.size - 1;
        }

        return removed;
    }

    private Node delete(Node node, long id) {
        if (node == null) {
            return null;
        }

        if (id < node.trip.tripId) {
            node.left = delete(node.left, id);
        } else if (id > node.trip.tripId) {
            node.right = delete(node.right, id);
        } else {
            if (node.left == null) {
                return node.right;
            }

            if (node.right == null) {
                return node.left;
            }

            Node successor = node.right;

            while (successor.left != null) {
                successor = successor.left;
            }

            node.trip = successor.trip;
            node.right = delete(
                    node.right, successor.trip.tripId);
        }

        return node;
    }

    public void build(BikeTrip[] trips) {
        BikeTrip[] sorted = new BikeTrip[trips.length];

        for (int i = 0; i < trips.length; i++) {
            sorted[i] = trips[i];
        }

        Algorithms.mergeSort(sorted, "Trip ID");

        root = balanced(sorted, 0, sorted.length - 1);
        size = sorted.length;
    }

    private Node balanced(BikeTrip[] trips, int low, int high) {
        if (low > high) {
            return null;
        }

        int mid = low + (high - low) / 2;
        Node node = new Node(trips[mid]);

        node.left = balanced(trips, low, mid - 1);
        node.right = balanced(trips, mid + 1, high);

        return node;
    }

    public BikeTrip[] traverse(String order) {
        TripArray output = new TripArray();

        traverse(root, order, output);

        return output.toArray();
    }

    private void traverse(Node node, String order, TripArray output) {
        if (node == null) {
            return;
        }

        if (order.equals("Preorder")) {
            output.add(node.trip);
        }

        traverse(node.left, order, output);

        if (order.equals("Inorder")) {
            output.add(node.trip);
        }

        traverse(node.right, order, output);

        if (order.equals("Postorder")) {
            output.add(node.trip);
        }
    }
}