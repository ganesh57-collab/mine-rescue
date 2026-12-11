import java.io.BufferedInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

public class Main {

    // Fast token scanner to cleanly handle empty lines when R = 0
    static class FastScanner {
        private final BufferedInputStream in = new BufferedInputStream(System.in);
        private final byte[] buffer = new byte[1 << 12];
        private int ptr = 0, len = 0;

        private int readByte() throws IOException {
            if (ptr >= len) {
                len = in.read(buffer);
                ptr = 0;
                if (len <= 0) return -1;
            }
            return buffer[ptr++];
        }

        int nextInt() throws IOException {
            int c;
            while ((c = readByte()) != -1 && c <= ' ') ;
            if (c == -1) return Integer.MIN_VALUE;
            int sign = 1;
            if (c == '-') {
                sign = -1;
                c = readByte();
            }
            int res = 0;
            while (c > ' ') {
                res = res * 10 + (c - '0');
                c = readByte();
            }
            return res * sign;
        }
    }

    static class Edge {
        int to;
        int time;
        int oxygen;
        int collapseBit; // -1 if normal tunnel, 0..C-1 if collapsing tunnel

        Edge(int to, int time, int oxygen, int collapseBit) {
            this.to = to;
            this.time = time;
            this.oxygen = oxygen;
            this.collapseBit = collapseBit;
        }
    }

    static class State implements Comparable<State> {
        int chamber;
        int oxygen;
        int mask; // Combined bitmask: lower K bits = rescued workers, next C bits = collapsed tunnels
        int dist;

        State(int chamber, int oxygen, int mask, int dist) {
            this.chamber = chamber;
            this.oxygen = oxygen;
            this.mask = mask;
            this.dist = dist;
        }

        @Override
        public int compareTo(State other) {
            return Integer.compare(this.dist, other.dist);
        }
    }

    public static void main(String[] args) throws IOException {
        FastScanner fs = new FastScanner();

        int N = fs.nextInt();
        if (N == Integer.MIN_VALUE) return;
        int M = fs.nextInt();
        int B = fs.nextInt();
        int K = fs.nextInt();

        int[] uArr = new int[M];
        int[] vArr = new int[M];
        int[] tArr = new int[M];
        int[] oArr = new int[M];

        for (int i = 0; i < M; i++) {
            uArr[i] = fs.nextInt();
            vArr[i] = fs.nextInt();
            tArr[i] = fs.nextInt();
            oArr[i] = fs.nextInt();
        }

        // Bitmask for workers present in each chamber
        int[] workerMask = new int[N + 1];
        for (int i = 0; i < K; i++) {
            int wChamber = fs.nextInt();
            workerMask[wChamber] |= (1 << i);
        }

        // Oxygen refill stations
        int R = fs.nextInt();
        boolean[] isRefill = new boolean[N + 1];
        for (int i = 0; i < R; i++) {
            int rChamber = fs.nextInt();
            isRefill[rChamber] = true;
        }

        // Collapsing tunnels mapped by unordered chamber pair
        int C = fs.nextInt();
        int[][] collapseId = new int[N + 1][N + 1];
        for (int i = 0; i <= N; i++) {
            Arrays.fill(collapseId[i], -1);
        }
        for (int i = 0; i < C; i++) {
            int u = fs.nextInt();
            int v = fs.nextInt();
            collapseId[u][v] = i;
            collapseId[v][u] = i;
        }

        int S = fs.nextInt();
        int D = fs.nextInt();

        // Build adjacency list
        List<List<Edge>> adj = new ArrayList<>();
        for (int i = 0; i <= N; i++) {
            adj.add(new ArrayList<>());
        }
        for (int i = 0; i < M; i++) {
            int u = uArr[i], v = vArr[i];
            int cBit = collapseId[u][v];
            adj.get(u).add(new Edge(v, tArr[i], oArr[i], cBit));
            adj.get(v).add(new Edge(u, tArr[i], oArr[i], cBit));
        }

        int totalMasks = 1 << (K + C);
        int allWorkersMask = (1 << K) - 1;
        int INF = Integer.MAX_VALUE / 2;

        // dist[chamber][oxygen][mask] = minimum time to reach this state
        int[][][] dist = new int[N + 1][B + 1][totalMasks];
        for (int i = 0; i <= N; i++) {
            for (int j = 0; j <= B; j++) {
                Arrays.fill(dist[i][j], INF);
            }
        }

        // Starting chamber S always begins with full oxygen B and rescues any worker at S immediately
        int startMask = workerMask[S];
        dist[S][B][startMask] = 0;

        PriorityQueue<State> pq = new PriorityQueue<>();
        pq.add(new State(S, B, startMask, 0));

        while (!pq.isEmpty()) {
            State cur = pq.poll();
            if (cur.dist > dist[cur.chamber][cur.oxygen][cur.mask]) {
                continue;
            }

            // Goal reached: all K workers rescued and rescuer is at exit chamber D
            if (cur.chamber == D && (cur.mask & allWorkersMask) == allWorkersMask) {
                System.out.println(cur.dist);
                return;
            }

            for (Edge e : adj.get(cur.chamber)) {
                // Check if collapsing tunnel has already been used
                int nextMask = cur.mask;
                if (e.collapseBit != -1) {
                    int bitPos = K + e.collapseBit;
                    if ((cur.mask & (1 << bitPos)) != 0) {
                        continue; // Tunnel already collapsed
                    }
                    nextMask |= (1 << bitPos);
                }

                // Check if remaining oxygen is sufficient to cross
                if (cur.oxygen < e.oxygen) {
                    continue;
                }

                // Deduct oxygen first; if destination is a refill station, restore to B afterwards
                int nextOxy = cur.oxygen - e.oxygen;
                if (isRefill[e.to]) {
                    nextOxy = B;
                }

                // Immediately rescue any worker in destination chamber
                nextMask |= workerMask[e.to];

                int nextDist = cur.dist + e.time;
                if (nextDist < dist[e.to][nextOxy][nextMask]) {
                    dist[e.to][nextOxy][nextMask] = nextDist;
                    pq.add(new State(e.to, nextOxy, nextMask, nextDist));
                }
            }
        }

        // Impossible to rescue all workers and reach D
        System.out.println(-1);
    }
}
