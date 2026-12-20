package dev.spiralsmp.plugin.commands.teleport;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class RtpCommandTest {
    @Test
    void pickRingCoordinateCoversAllQuadrantsWithinRadiusBounds() {
        Random rng = new Random(42L);
        boolean sawNorth = false, sawSouth = false, sawEast = false, sawWest = false;

        for (int i = 0; i < 400; i++) {
            int[] coords = RtpCommand.pickRingCoordinate(500, 5000, 0.0, 0.0, 30_000_000.0, rng);
            int x = coords[0];
            int z = coords[1];
            double dist = Math.hypot(x, z);

            assertTrue(dist >= 498.0 && dist <= 5002.0, "Out of ring bounds: " + dist);

            if (Math.abs(x) < 250 && z < -400) sawNorth = true;
            if (Math.abs(x) < 250 && z > 400) sawSouth = true;
            if (Math.abs(z) < 250 && x > 400) sawEast = true;
            if (Math.abs(z) < 250 && x < -400) sawWest = true;
        }

        assertTrue(sawNorth && sawSouth && sawEast && sawWest, "Expected coordinates near all 4 cardinal axes");
    }

    @Test
    void pickRingCoordinateClampsInsideSmallWorldBorder() {
        Random rng = new Random(99L);
        double centerX = 100.0;
        double centerZ = -200.0;
        double borderHalfSize = 300.0; // safeHalf = 284

        for (int i = 0; i < 200; i++) {
            int[] coords = RtpCommand.pickRingCoordinate(500, 5000, centerX, centerZ, borderHalfSize, rng);
            assertTrue(Math.abs(coords[0] - centerX) <= 284.0, "x exceeded safe border: " + coords[0]);
            assertTrue(Math.abs(coords[1] - centerZ) <= 284.0, "z exceeded safe border: " + coords[1]);
        }
    }
}
