import java.util.HashMap;
import java.util.Map;

public class LRUCache {
    static class Node{
        String key;
        String value;
        Node prev;
        Node next;
        public Node(String key, String value) {
            this.key = key;
            this.value = value;
        }
    }

    private final int capacity;
    private final Map<String, Node> map = new HashMap<>();
    private final Node head = new Node(null, null);
    private final Node tail = new Node(null, null);

    public LRUCache(int capacity) {
        this.capacity = capacity;
        head.next = tail;
        tail.prev = head;
    }
    public String get(String key) {
        Node n = map.get(key);
        if(n == null) return null;
        moveToFront(n);
        return n.value;
    }
    public void put(String key, String value) {
        Node existing = map.get(key);
        if(existing != null) {
            existing.value = value;
            moveToFront(existing);
            return;
        }
        if(map.size() == capacity) {
            Node victim = tail.prev;
            unlink(victim);
            map.remove(victim.key);
            System.out.println("[EVICTED " + victim.key + "]");
        }
        Node fresh = new Node(key, value);
        map.put(key, fresh);
        linkAtFront(fresh);
    }

    private void unlink(Node n) {
        n.prev.next = n.next;
        n.next.prev = n.prev;
    }

    private void linkAtFront(Node n) {
        n.next = head.next;
        n.prev = head;
        head.next.prev = n;
        head.next = n;
    }

    private void moveToFront(Node n) {
        unlink(n);
        linkAtFront(n);
    }

    public static void main(String[] args) {
        LRUCache cache = new LRUCache(3);

        System.out.println("put A, B, C (cache full)");
        cache.put("A", "1");
        cache.put("B", "2");
        cache.put("C", "3");

        System.out.println("get(A) = " + cache.get("A") + "   <- A is now most recent; B is now the oldest");

        System.out.println("put D  (must evict someone...)");
        cache.put("D", "4");

        System.out.println("get(B) = " + cache.get("B") + "   <- gone: B was least recently used");
        System.out.println("get(A) = " + cache.get("A") + "      <- survived, because the get() refreshed it");
    }
}
