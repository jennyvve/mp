// NOTE: Implement your parallelization of the current sequential
// Barnes-Hut-based N-Body simulation here using locks. We recommend starting in
// NBodyBH.java and then adjusting the other classes as needed.

package src.atomics;

import java.util.concurrent.atomic.AtomicReference;

public class BHTree {
    // threshold value
    private final double Theta = 0.5;

    final Quad quad;
    private final AtomicReference<Node> root = new AtomicReference<>();

    private final class Node {
        final Body body; // body or aggregate body stored in this node
        final Quad quad; // square region that the tree represents
        final Node NW; // tree representing northwest quadrant
        final Node NE; // tree representing northeast quadrant
        final Node SW; // tree representing southwest quadrant
        final Node SE; // tree representing southeast quadrant

        Node(Body body, Quad quad, Node NW, Node NE, Node SW, Node SE) {
            this.body = body;
            this.quad = quad;
            this.NW = NW;
            this.NE = NE;
            this.SW = SW;
            this.SE = SE;
        }

        /**
         * Returns true iff this tree node is external.
         */
        boolean isExternal() {
            return NW == null && NE == null && SW == null && SE == null;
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
    }

    /**
     * Adds the Body b to the invoking Barnes-Hut tree.
     */
    public void insert(Body b) {
        Node oldRoot;
        Node newRoot;

        do {
            oldRoot = root.get();
            newRoot = insert(oldRoot, quad, b);
        } while (!root.compareAndSet(oldRoot, newRoot));
    }

    private Node insert(Node node, Quad q, Body b) {
        if (node == null) {
            return new Node(b, q, null, null, null, null);
        }

        Node node_new = node;

        if (node.isExternal()) {
            node_new = create_containing_node(node, q, node.body, node.body);
        }

        return create_containing_node(node_new, q, node.body.plus(b), b);
    }

    /**
     * Inserts a body into the appropriate quadrant.
     */
    private Node create_containing_node(
        Node node, Quad q, Body new_body, Body b) {
        if (b.in(q.NW())) {
            return new Node(new_body, q, insert(node.NW, q.NW(), b), node.NE,
                node.SW, node.SE);
        }
        if (b.in(q.NE())) {
            return new Node(new_body, q, node.NW, insert(node.NE, q.NE(), b),
                node.SW, node.SE);
        }
        if (b.in(q.SE())) {
            return new Node(new_body, q, node.NW, node.NE, node.SW,
                insert(node.SE, q.SE(), b));
        }
        if (b.in(q.SW())) {
            return new Node(new_body, q, node.NW, node.NE,
                insert(node.SW, q.SW(), b), node.SE);
        }
        return null;
    }

    public void updateForce(Body b) {
        updateForce(root.get(), b);
    }

    private void updateForce(Node node, Body b) {
        if (node == null || node.body == null || b.equals(node.body)) {
            return;
        }

        // if the current node is external, update net force acting on b
        if (node.isExternal())
            b.addForce(node.body);

        // for internal nodes
        else {
            // width of region represented by internal node
            double s = node.quad.length();

            // distance between Body b and this node's center-of-mass
            double d = node.body.distanceTo(b);

            // compare ratio (s / d) to threshold value Theta
            if ((s / d) < Theta)
                b.addForce(node.body); // b is far away

            // recurse on each of current node's children
            else {
                updateForce(node.NW, b);
                updateForce(node.NE, b);
                updateForce(node.SW, b);
                updateForce(node.SE, b);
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
        Node r = root.get();
        if (r.isExternal())
            return " " + r.body + "\n";
        else
            return "*" + r.body + "\n" + r.NW + r.NE + r.SW + r.SE;
    }
}
