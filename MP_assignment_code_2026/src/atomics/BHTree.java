// NOTE: Implement your parallelization of the current sequential
// Barnes-Hut-based N-Body simulation here using locks. We recommend starting in
// NBodyBH.java and then adjusting the other classes as needed.

package src.atomics;

import java.util.concurrent.atomic.AtomicReference;

public class BHTree {
    // threshold value
    private final double Theta = 0.5;

    final Quad quad;
    private final AtomicReference<Body> body;
    private final AtomicReference<Subtree> subtree;

    private final class Subtree {
        final BHTree NW;
        final BHTree NE;
        final BHTree SW;
        final BHTree SE;

        Subtree(BHTree nw, BHTree ne, BHTree sw, BHTree se) {
            this.NW = nw;
            this.NE = ne;
            this.SW = sw;
            this.SE = se;
        }
    }

    /**
     * Constructor: creates a new Barnes-Hut tree with no bodies.
     * Each BHTree represents a quadrant and an aggregate body
     * that represents all bodies inside the quadrant.
     *
     * @param q the quadrant this node is contained within
     */
    public BHTree(Quad q) {
        this.quad = q;
        this.body = new AtomicReference<>();
        this.subtree = new AtomicReference<>();
    }

    /**
     * Adds the Body b to the invoking Barnes-Hut tree.
     */
    public void insert(Body b) {
        while (true) {
            if (this.body.get() == null) {
                if (this.body.compareAndSet(null, b)) {
                    return;
                }
                // some other thread already set the root.
                continue;
            }

            if (!isExternal()) {
                // walk the tree, since we are at a internal node.
                add_body(b);
                insert_quadrant(this.subtree.get(), b);
                return;
            }

            Subtree tree =
                new Subtree(new BHTree(quad.NW()), new BHTree(quad.NE()),
                    new BHTree(quad.SW()), new BHTree(quad.SE()));

            // Make sure that we insert the body that matched the original node
            // that had a empty subtree, or else some other thread might have
            // been quicker and have added to the body.
            Body old_body = this.body.get();
            if (this.subtree.compareAndSet(null, tree)) {
                insert_quadrant(tree, old_body);
                insert_quadrant(tree, b);
                add_body(b);
                return;
            }
        }
    }

    private void insert_quadrant(Subtree tree, Body b) {
        if (b.in(quad.NW())) {
            tree.NW.insert(b);
        } else if (b.in(quad.NE())) {
            tree.NE.insert(b);
        } else if (b.in(quad.SE())) {
            tree.SE.insert(b);
        } else if (b.in(quad.SW())) {
            tree.SW.insert(b);
        }
    }

    private void add_body(Body b) {
        Body body_old;
        do {
            body_old = this.body.get();
            // make sure that body old hasn't been updated between add
            // instruction between memory load and memory store
        } while (!this.body.compareAndSet(body_old, body_old.plus(b)));
    }

    /**
     * Returns true iff this tree node is external.
     */
    private boolean isExternal() {
        // a node is external iff all four children are null
        return (this.subtree.get() == null);
    }

    public void updateForce(Body b) {
        Body current = this.body.get();
        if (current == null || b.equals(current)) {
            return;
        }

        // if the current node is external, update net force acting on b
        if (isExternal())
            b.addForce(current);

        // for internal nodes
        else {
            // width of region represented by internal node
            double s = quad.length();

            // distance between Body b and this node's center-of-mass
            double d = current.distanceTo(b);

            // compare ratio (s / d) to threshold value Theta
            if ((s / d) < Theta)
                b.addForce(current); // b is far away

            // recurse on each of current node's children
            else {
                Subtree sub = this.subtree.get();
                sub.NW.updateForce(b);
                sub.NE.updateForce(b);
                sub.SW.updateForce(b);
                sub.SE.updateForce(b);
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
        if (isExternal()) {
            return " " + body.get() + "\n";
        } else {
            Subtree sub = this.subtree.get();
            return "*" + body.get() + "\n" + sub.NW + sub.NE + sub.SW + sub.SE;
        }
    }
}
