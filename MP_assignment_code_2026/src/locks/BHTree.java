// NOTE: Implement your parallelization of the current sequential
// Barnes-Hut-based N-Body simulation here using locks. We recommend starting in
// NBodyBH.java and then adjusting the other classes as needed.

package src.locks;

import java.util.concurrent.locks.*;

public class BHTree {
    // threshold value
    private final double Theta = 0.5;

    private final Lock lock = new ReentrantLock();

    private Body body; // body or aggregate body stored in this node
    final Quad quad; // square region that the tree represents
    private BHTree NW; // tree representing northwest quadrant
    private BHTree NE; // tree representing northeast quadrant
    private BHTree SW; // tree representing southwest quadrant
    private BHTree SE; // tree representing southeast quadrant

    /**
     * Constructor: creates a new Barnes-Hut tree with no bodies.
     * Each BHTree represents a quadrant and an aggregate body
     * that represents all bodies inside the quadrant.
     *
     * @param q the quadrant this node is contained within
     */
    public BHTree(Quad q) {
        this.quad = q;
        this.body = null;
        this.NW = null;
        this.NE = null;
        this.SW = null;
        this.SE = null;
    }

    /**
     * Adds the Body b to the invoking Barnes-Hut tree.
     */
    public void insert(Body b) {
        this.lock();
        this.insertLocked(b);
    }

    private void quick_insert(Body b) {
        body = b;
    }

    private void insertLocked(Body b) {
        BHTree tree;
        try {
            if (body == null) {
                body = b;
                return;
            }

            if (isExternal()) {
                NW = new BHTree(quad.NW());
                NE = new BHTree(quad.NE());
                SE = new BHTree(quad.SE());
                SW = new BHTree(quad.SW());
                tree = getContainingTree(this.body);
                tree.quick_insert(this.body);
            }
            body = body.plus(b);
            tree = getContainingTree(b);
            tree.lock();
        } finally {
            this.unlock();
        }
        tree.insertLocked(b);
    }

    public void lock() {
        lock.lock();
    }

    public void unlock() {
        lock.unlock();
    }

    /**
     * Inserts a body into the appropriate quadrant.
     */
    private BHTree getContainingTree(Body b) {
        if (b.in(quad.NW())) {
            return NW;
        }
        if (b.in(quad.NE())) {
            return NE;
        }
        if (b.in(quad.SE())) {
            return SE;
        }
        if (b.in(quad.SW())) {
            return SW;
        }
        return null;
    }

    /**
     * Returns true iff this tree node is external.
     */
    private boolean isExternal() {
        return (NW == null && NE == null && SW == null && SE == null);
    }

    public void updateForce(Body b) {
        if (body == null || b.equals(body)) {
            return;
        }

        // if the current node is external, update net force acting on b
        if (isExternal())
            b.addForce(body);

        // for internal nodes
        else {
            // width of region represented by internal node
            double s = quad.length();

            // distance between Body b and this node's center-of-mass
            double d = body.distanceTo(b);

            // compare ratio (s / d) to threshold value Theta
            if ((s / d) < Theta)
                b.addForce(body); // b is far away

            // recurse on each of current node's children
            else {
                NW.updateForce(b);
                NE.updateForce(b);
                SW.updateForce(b);
                SE.updateForce(b);
            }
        }
    }

    /**
     * Returns a string representation of the Barnes-Hut tree
     * in which spaces represent external nodes, and asterisks
     * represent internal nodes.
     *
     * @return a string representation of this quadtree
     */
    public String toString() {
        if (isExternal())
            return " " + body + "\n";
        else
            return "*" + body + "\n" + NW + NE + SW + SE;
    }
}
