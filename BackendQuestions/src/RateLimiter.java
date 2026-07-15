import java.util.HashMap;
import java.util.Map;

public class RateLimiter {
    static class Bucket {
        double tokens;
        long lastRefilNanos;
        Bucket(double tokens, long now) {
            this.tokens = tokens;
            this.lastRefilNanos = now;
        }

    }
    private final double capacity;
    private final double refillPerSecond;
    private final Map<String, Bucket> buckets = new HashMap<>();
    public RateLimiter(double capacity, double refillPerSecond) {
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
    }

    public boolean allow(String clientId) {
        long now = System.nanoTime();
        Bucket b = buckets.computeIfAbsent(clientId, id -> new Bucket(capacity, now));

        double elapsedSeconds = (now - b.lastRefilNanos) / 1_000_000_000;
        b.tokens = Math.min(capacity , b.tokens+ elapsedSeconds * refillPerSecond);

        b.lastRefilNanos = now;

        if(b.tokens >= 1.0) {
            b.tokens -= 1.0;
            return true;
        }
        return false;
    }

    public static void main(String[] args) throws InterruptedException {
        RateLimiter limiter = new RateLimiter(5, 2 );

        System.out.println("------Burst of 10 Instant Request--------");
        for(int i=1; i<=10; i++) {
            System.out.println("Request " + i + "; " + (limiter.allow("user-1") ? "ALLOWED" : "THROTTLED"));
        }
        System.out.println("-----Sleeping 2 seconds (should refill ~4 tokens)--------");
        Thread.sleep(2000);

        System.out.println("------5 more request--------");
        for(int i=11; i<=15; i++) {
            System.out.println("Request " + i + "; " + (limiter.allow("user-1") ? "ALLOWED" : "THROTTLED"));
        }
    }
}
