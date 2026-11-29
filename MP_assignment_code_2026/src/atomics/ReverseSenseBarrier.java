package src.atomics;

import java.util.concurrent.atomic.AtomicInteger;

public class ReverseSenseBarrier {
    AtomicInteger count;
    int size;
    volatile boolean barrier_sense = false;
    private final ThreadLocal<Boolean> thread_sense =
        ThreadLocal.withInitial(() -> true);

    public ReverseSenseBarrier(int n) {
        this.count = new AtomicInteger(n);
        this.size = n;
    }

    public void await() throws InterruptedException {
        boolean s = thread_sense.get();
        int position = count.getAndDecrement();
        if (position == 1) {
            count.set(size);
            this.barrier_sense = s;
        } else {
            while (this.barrier_sense != s) {
                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
                Thread.onSpinWait();
            }
        }
        thread_sense.set(!s);
    }
}
