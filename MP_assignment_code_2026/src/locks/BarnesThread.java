package src.locks;

public class BarnesThread extends Thread {
    private final Body[] bodies;
    private final ReverseSenseBarrier start_barrier;
    private final ReverseSenseBarrier stop_barrier;
    private BHTree root;

    public BarnesThread(Body[] bodies, ReverseSenseBarrier start_barrier,
        ReverseSenseBarrier stop_barrier) {
        this.bodies = bodies;
        this.start_barrier = start_barrier;
        this.stop_barrier = stop_barrier;
    }

    public void set_tree(BHTree root) {
        this.root = root;
    }

    private void construct_tree() {
        for (Body body : this.bodies) {
            this.root.insert(body);
        }
    }

    @Override
    public void run() {
        try {
            while (!this.isInterrupted()) {
                start_barrier.await();
                construct_tree();
                stop_barrier.await();
            }
        } catch (InterruptedException e) {
            interrupt();
        }
    }
}
