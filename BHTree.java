// NOTE: Implement your parallelization of the current sequential
// Barnes-Hut-based N-Body simulation here using locks. We recommend starting in
// NBodyBH.java and then adjusting the other classes as needed.

package src.atomics;

import java.util.concurrent.atomic.AtomicReference;

public class BHTree {
    // threshold value
    private final double Theta = 0.5;

    final Quad quad;
    private final AtomicReference<Node> root;

    private final class Node {
        final Body body; // body or aggregate body stored in this node
        final Quad quad; // square region that the tree represents
        final AtomicReference<Node> NW; // tree representing northwest quadrant
        final AtomicReference<Node> NE; // tree representing northeast quadrant
        final AtomicReference<Node> SW; // tree representing southwest quadrant
        final AtomicReference<Node> SE; // tree representing southeast quadrant

        Node(Body body, Quad quad, AtomicReference<Node> NW,
            AtomicReference<Node> NE, AtomicReference<Node> SW,
            AtomicReference<Node> SE) {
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
            return NW.get() == null && NE.get() == null && SW.get() == null
                && SE.get() == null;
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
        this.root =
            new AtomicReference<>(new Node(new Body(0, 0, 0, 0, 0, 0, null),
                this.quad, new AtomicReference<>(), new AtomicReference<>(),
                new AtomicReference<>(), new AtomicReference<>()));
    }

    /**
     * Adds the Body b to the invoking Barnes-Hut tree.
     */
    public void insert(Body b) {
        AtomicReference<Node> node;
        AtomicReference<Node> new_node;
        Node n;

        do {
            AtomicReference<Node> nq;
            do {
                node = find_external_node(root, b);
                n = node.get();
                nq = get_containing_quadrant(n, b);
            } while (nq.get() != null);
            new_node = create_containing_node(n, n.quad, b);
        } while (!node.compareAndSet(n, new_node.get()));
    }

    private AtomicReference<Node> find_external_node(
        AtomicReference<Node> n, Body b) {
        AtomicReference<Node> node = get_containing_quadrant(n.get(), b);
        System.out.println(node);
        return node.get() == null ? n : find_external_node(node, b);
    }

    private AtomicReference<Node> get_containing_quadrant(Node node, Body b) {
        if (b.in(node.quad.NW())) {
            return node.NW;
        } else if (b.in(node.quad.NE())) {
            return node.NE;
        } else if (b.in(node.quad.SE())) {
            return node.SE;
        } else if (b.in(node.quad.SW())) {
            return node.SW;
        }
        return null;
    }

    private AtomicReference<Node> create_node(Node node, Quad q, Body b) {
        if (node == null) {
            return new AtomicReference<>(
                new Node(b, q, new AtomicReference<>(), new AtomicReference<>(),
                    new AtomicReference<>(), new AtomicReference<>()));
        } else {
            return create_containing_node(node, q, b);
        }
    }

    /**
     * Inserts a body into the appropriate quadrant.
     */
    private AtomicReference<Node> create_containing_node(
        Node node, Quad q, Body b) {
        AtomicReference<Node> NW = new AtomicReference<>();
        AtomicReference<Node> NE = new AtomicReference<>();
        AtomicReference<Node> SE = new AtomicReference<>();
        AtomicReference<Node> SW = new AtomicReference<>();

        if (node.body.in(q.NW())) {
            NW = create_node(node.NW.get(), q.NW(), node.body);
        } else if (node.body.in(q.NE())) {
            NE = create_node(node.NE.get(), q.NE(), node.body);
        } else if (node.body.in(q.SE())) {
            SE = create_node(node.SE.get(), q.SE(), node.body);
        } else if (node.body.in(q.SW())) {
            SW = create_node(node.SW.get(), q.SW(), node.body);
        }

        node = new Node(node.body, node.quad, NW, NE, SW, SE);

        if (b.in(q.NW())) {
            NW = create_node(node.NW.get(), q.NW(), b);
        } else if (b.in(q.NE())) {
            NE = create_node(node.NE.get(), q.NE(), b);
        } else if (b.in(q.SE())) {
            SE = create_node(node.SE.get(), q.SE(), b);
        } else if (b.in(q.SW())) {
            SW = create_node(node.SW.get(), q.SW(), b);
        }

        return new AtomicReference<>(
            new Node(node.body.plus(b), q, NW, NE, SE, SW));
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
                updateForce(node.NW.get(), b);
                updateForce(node.NE.get(), b);
                updateForce(node.SW.get(), b);
                updateForce(node.SE.get(), b);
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
