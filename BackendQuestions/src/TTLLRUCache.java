import java.util.HashMap;
import java.util.Map;

public class TTLLRUCache {

    static class Node {
        String key, value;
        long expiresAtNanos;               // NEW: each entry carries its own deadline
        Node prev, next;
        Node(String k, String v, long exp) { key = k; value = v; expiresAtNanos = exp; }
    }

    private final int capacity;
    private final Map<String, Node> map = new HashMap<>();
    private final Node head = new Node(null, null, 0);
    private final Node tail = new Node(null, null, 0);

    public TTLLRUCache(int capacity) {
        this.capacity = capacity;
        head.next = tail;
        tail.prev = head;
    }

    public String get(String key) {
        Node n = map.get(key);
        if (n == null) return null;

        // LAZY EXPIRY — same trick as lazy refill in the rate limiter:
        // nothing cleans entries on time; they just act dead when touched.
        if (System.nanoTime() > n.expiresAtNanos) {
            unlink(n);
            map.remove(key);
            System.out.println("  [EXPIRED: " + key + "]");
            return null;                    // expired == missing
        }
        moveToFront(n);
        return n.value;
    }

    public void put(String key, String value, long ttlMillis) {
        long expiresAt = System.nanoTime() + ttlMillis * 1_000_000L;
        Node existing = map.get(key);
        if (existing != null) {
            existing.value = value;
            existing.expiresAtNanos = expiresAt;   // a put refreshes the deadline
            moveToFront(existing);
            return;
        }
        if (map.size() == capacity) {
            Node victim = tail.prev;               // note: evicts by RECENCY, not by nearest expiry
            unlink(victim);
            map.remove(victim.key);
            System.out.println("  [EVICTED: " + victim.key + "]");
        }
        Node fresh = new Node(key, value, expiresAt);
        map.put(key, fresh);
        linkAtFront(fresh);
    }

    private void unlink(Node n) { n.prev.next = n.next; n.next.prev = n.prev; }
    private void linkAtFront(Node n) { n.next = head.next; n.prev = head; head.next.prev = n; head.next = n; }
    private void moveToFront(Node n) { unlink(n); linkAtFront(n); }

    public static void main(String[] args) throws InterruptedException {
        TTLLRUCache cache = new TTLLRUCache(3);

        cache.put("session:A", "priyanshu", 1000);  // 1 second TTL
        cache.put("session:B", "someone", 5000);    // 5 second TTL

        System.out.println("immediately: get(A) = " + cache.get("session:A"));
        System.out.println("sleeping 1.5s...");
        Thread.sleep(1500);
        System.out.println("after 1.5s:  get(A) = " + cache.get("session:A") + "  <- dead, TTL was 1s");
        System.out.println("after 1.5s:  get(B) = " + cache.get("session:B") + "  <- alive, TTL was 5s");
    }
}