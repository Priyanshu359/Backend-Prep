import java.util.concurrent.atomic.*;

public class LyingCounterFixes {
    static final int threads = 10, EACH = 100_000;
    static final int Expected = threads * EACH;

    // FIX - 1 using Synchronization
    static int syncCount = 0;
    static synchronized void syncCount() { syncCount++; }

    // FIX - 2 using Atomic Integer
    static AtomicInteger atomic = new AtomicInteger(0);

    // FIX - 3 using LongAdder
    static LongAdder add = new LongAdder();

    static long bench ( String name, Runnable incOp, Runnable Printer) throws InterruptedException {
        Thread[] pool = new Thread[threads];
        long start = System.currentTimeMillis();

        for(int i=0; i<threads; i++ ) {
            pool[i] = new Thread(() -> {for(int j=0; j<EACH; j++) incOp.run(); });
        };
        for(Thread t: pool) t.start();
        for(Thread t: pool) t.join();

        long ms = System.currentTimeMillis() - start;
        System.out.print(name + " -> ");
        Printer.run();
        System.out.println(" (" + ms +  " ms)");
        return ms;
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Expected " + Expected + "\n");
        bench("synchronized ", LyingCounterFixes::syncCount,        () -> System.out.print("count = " + syncCount));
        bench("AtomicInteger", () -> atomic.incrementAndGet(),() -> System.out.print("count = " + atomic.get()));
        bench("LongAdder    ", () -> add.increment(),       () -> System.out.print("count = " + add.sum()));
    }
}
