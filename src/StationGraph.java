public class StationGraph {

    public static class Edge {
        int to;
        int frequency;
        long totalSeconds;
        Edge next;

        public Edge() {
            this.to = 0;
            this.frequency = 0;
            this.totalSeconds = 0;
            this.next = null;
        }

        double weight() {
            return (double) totalSeconds / frequency;
        }
    }

    public static class Route {
        int[] path;
        double seconds;

        Route(int[] path, double seconds) {
            this.path = path;
            this.seconds = seconds;
        }
    }

    Station[] stations;
    Edge[] adjacency;
    int edgeCount;

    StationGraph(Station[] stations) {
        this.stations = stations;
        this.adjacency = new Edge[stations.length];
        this.edgeCount = 0;
    }

    public void addEdge(int from, int to, int seconds) {
        if (from < 0 || to < 0
                || from >= stations.length
                || to >= stations.length
                || seconds < 0) {
            throw new IllegalArgumentException("Invalid graph edge");
        }

        Edge current = adjacency[from];

        while (current != null && current.to != to) {
            current = current.next;
        }

        if (current == null) {
            current = new Edge();
            current.to = to;
            current.next = adjacency[from];
            adjacency[from] = current;

            this.edgeCount = this.edgeCount + 1;
        }

        current.frequency = current.frequency + 1;
        current.totalSeconds = current.totalSeconds + seconds;
    }

    public int degree(int vertex) {
        int count = 0;
        Edge current = adjacency[vertex];

        while (current != null) {
            count = count + 1;
            current = current.next;
        }

        return count;
    }

    public int[] bfs(int start) {
        boolean[] visited = new boolean[stations.length];
        int[] queue = new int[stations.length];
        int front = 0;
        int size = 0;

        visited[start] = true;
        queue[size] = start;
        size = size + 1;

        while (front < size) {
            int vertex = queue[front];
            front = front + 1;

            Edge current = adjacency[vertex];

            while (current != null) {
                if (!visited[current.to]) {
                    visited[current.to] = true;
                    queue[size] = current.to;
                    size = size + 1;
                }

                current = current.next;
            }
        }

        int[] result = new int[size];

        for (int i = 0; i < size; i++) {
            result[i] = queue[i];
        }

        return result;
    }

    public int[] dfs(int start) {
        boolean[] visited = new boolean[stations.length];
        int[] output = new int[stations.length];

        int size = dfs(start, visited, output, 0);
        int[] result = new int[size];

        for (int i = 0; i < size; i++) {
            result[i] = output[i];
        }

        return result;
    }

    private int dfs(int vertex, boolean[] visited,
                    int[] output, int size) {
        visited[vertex] = true;
        output[size] = vertex;
        size = size + 1;

        Edge current = adjacency[vertex];

        while (current != null) {
            if (!visited[current.to]) {
                size = dfs(current.to, visited, output, size);
            }

            current = current.next;
        }

        return size;
    }

    public Route dijkstra(int start, int destination) {
        int count = stations.length;

        double[] distance = new double[count];
        boolean[] settled = new boolean[count];
        int[] previous = new int[count];

        for (int i = 0; i < count; i++) {
            distance[i] = Double.POSITIVE_INFINITY;
            previous[i] = -1;
        }

        distance[start] = 0;

        for (int i = 0; i < count; i++) {
            int current = -1;

            for (int j = 0; j < count; j++) {
                if (!settled[j]
                        && (current == -1
                        || distance[j] < distance[current])) {
                    current = j;
                }
            }

            if (current == -1
                    || distance[current] == Double.POSITIVE_INFINITY) {
                break;
            }

            settled[current] = true;

            if (current == destination) {
                break;
            }

            Edge edge = adjacency[current];

            while (edge != null) {
                double candidate =
                        distance[current] + edge.weight();

                if (candidate < distance[edge.to]) {
                    distance[edge.to] = candidate;
                    previous[edge.to] = current;
                }

                edge = edge.next;
            }
        }

        if (distance[destination] == Double.POSITIVE_INFINITY) {
            return new Route(
                    new int[0], Double.POSITIVE_INFINITY);
        }

        int length = 1;

        for (int node = destination;
             node != start;
             node = previous[node]) {
            length = length + 1;
        }

        int[] path = new int[length];
        int node = destination;

        for (int i = length - 1; i >= 0; i--) {
            path[i] = node;
            node = previous[node];
        }

        return new Route(path, distance[destination]);
    }

    public String describe(Route route) {
        if (route.path.length == 0) {
            return "No observed route connects these stations.";
        }

        String result = "";

        for (int i = 0; i < route.path.length; i++) {
            int index = route.path[i];

            result = result + stations[index].stationId
                    + "  " + stations[index].stationName + "\n";
        }

        double minutes = route.seconds / 60;
        minutes = Math.round(minutes * 100) / 100.0;

        result = result + "Estimated route weight "
                + minutes + " minutes\n";

        return result;
    }
}