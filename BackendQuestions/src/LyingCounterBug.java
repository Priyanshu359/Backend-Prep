public class LyingCounterBug {
    static int count = 0;

    static void slowCount() {
        int temp = count;
        temp = temp+1;
        Thread.yield();
        count = temp;
    }

    public static void main(String[] args) throws InterruptedException {
        int threads = 10, incrementsEach = 10_000;
        int expected = threads * incrementsEach;
        Thread[] pool = new Thread[threads];
        for (int i=0; i<threads; i++) {
            pool[i] = new Thread(() -> {
                for(int j=0; j<incrementsEach; j++) slowCount();
            });
        }
        for(Thread t: pool) t.start();
        for(Thread t: pool) t.join();
        System.out.println("Expected " + expected);
        System.out.println("Actual " + count);
        System.out.println("Lost " +(expected-count));
    }
}
