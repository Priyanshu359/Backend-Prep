import java.util.concurrent.*;

public class ExhaustionDemo {
    public static void main(String[] args) {
        ExecutorService pool = Executors.newFixedThreadPool(5);

        for(int i=1; i<=6; i++) {
            final int req = i;
            pool.submit(() -> {
                System.out.println("Request " +req+ " started on " + Thread.currentThread().getName());
                try {
                    Thread.sleep(10_000);
                } catch(InterruptedException e) {}
                System.out.println("Request " +req+ " finished");
            });
            System.out.println("Request " +req+ " submitted");
        }
        pool.shutdown();
    }
}
