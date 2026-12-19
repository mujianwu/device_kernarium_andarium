// SPDX-License-Identifier: Apache-2.0
package android.kernarium.edges;

/** Host-side regression test. Kept outside src so it never ships in KernariumEdges. */
public final class IslandBarTest {
    private static final EdgesShape.Display PHONE = new EdgesShape.Display(804, 1748, 320);

    private static EdgesRequest.Body body(int y, int width, int height) {
        EdgesRequest.Top top = height == 0 ? null : new EdgesRequest.Top('c', 0, y, width, height);
        return new EdgesRequest.Body(top, null, 0, 0, 0);
    }

    private static EdgesShape.Shape check(EdgesRequest.Body body, EdgesShape.Display mode, int height) {
        if (!EdgesShape.legal(body, mode)) {
            throw new AssertionError("unexpected rejection");
        }
        EdgesShape.Shape shape = EdgesShape.build(body, mode);
        if (shape == null || shape.islandBarHeight != height) {
            throw new AssertionError("expected island height override of " + height);
        }
        return shape;
    }

    public static void main(String[] args) {
        EdgesRequest.Body island = body(28, 250, 73);
        EdgesShape.Shape shape = check(island, PHONE, 129);
        if (shape.top[1] != 28 || shape.top[3] != 101) {
            throw new AssertionError("physical cutout changed");
        }
        for (int rotation = 0; rotation < 4; rotation++) {
            EdgesVerifier.Observed seen = EdgesVerifier.expected(shape, rotation);
            seen.islandBarHeight = 48; // Pre-upgrade overlay has the correct geometry only.
            if (EdgesVerifier.mismatch(shape, seen) == null) {
                throw new AssertionError("stale overlay accepted at rotation " + rotation);
            }
            seen.islandBarHeight = 129;
            if (EdgesVerifier.mismatch(shape, seen) != null) {
                throw new AssertionError("new overlay rejected at rotation " + rotation);
            }
        }
        check(island, new EdgesShape.Display(804, 1748, 320, 1608, 3496), 129);
        check(body(18, 200, 64), PHONE, 100);
        check(body(4, 20, 15), PHONE, 48);
        check(body(0, 250, 92), PHONE, 0);
        check(body(0, 0, 0), PHONE, 0);
        EdgesShape.Display tablet = new EdgesShape.Display(1200, 1920, 320);
        check(body(0, 0, 0), tablet, 0);
        if (EdgesShape.legal(island, tablet) || EdgesShape.legal(island, new EdgesShape.Display(1748, 804, 320))) {
            throw new AssertionError("unexpected top piece on tablet or landscape display");
        }
        System.out.println("IslandBarTest PASS");
    }
}
