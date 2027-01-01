package miku.bai_ze_li.genesis.api.entity;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class PositionTrailBufferTest {
    @Test
    void boundedHistoryMatchesChronologicalListThroughWrapTrimAndReset() {
        Random random = new Random(157);
        for (int limit : new int[]{-1, 1, 2, 17, 32}) {
            PositionTrailBuffer buffer = new PositionTrailBuffer(limit);
            List<Vec3> view = buffer.view();
            List<Vec3> expected = new ArrayList<>();
            for (int i = 0; i < 2000; i++) {
                Vec3 point = new Vec3(random.nextInt(6), random.nextInt(3), random.nextInt(2));
                buffer.record(point, 2.0D);
                if (expected.isEmpty() || point.distanceToSqr(expected.get(expected.size() - 1)) >= 2.0D) {
                    expected.add(point);
                    if (expected.size() > Math.max(1, limit)) expected.remove(0);
                }
                if (i % 47 == 0) {
                    int keep = random.nextInt(40) - 3;
                    buffer.trimTo(keep);
                    expected.subList(0, Math.max(0, expected.size() - Math.max(0, keep))).clear();
                }
                assertEquals(expected, view);
                assertEquals(expected, buffer.snapshot());
                assertEquals(expected.isEmpty() ? null : expected.get(expected.size() - 1), buffer.last());
            }
            assertThrows(UnsupportedOperationException.class, view::clear);
            var snapshot = buffer.snapshot();
            buffer.clear();
            assertEquals(expected, snapshot);
            assertTrue(view.isEmpty());
            assertThrows(IndexOutOfBoundsException.class, () -> view.get(0));
            assertNull(buffer.last());
        }
    }

    @Test
    void snapshotsStayIndependentAndMutableAcrossWrappedRenderFrames() {
        for (int capacity : new int[]{1, 2, 25, 37}) {
            PositionTrailBuffer buffer = new PositionTrailBuffer(capacity);
            List<Vec3> expected = new ArrayList<>();
            Vec3 motion = new Vec3(1, -1, 0);
            for (int frame = 1; frame <= capacity * 3; frame++) {
                Vec3 current = motion.scale(frame);
                buffer.record(current);
                expected.add(current);
                if (expected.size() > capacity) expected.remove(0);
                var history = buffer.snapshot();
                var render = buffer.renderSnapshot(current.add(motion), motion);
                var vertices = new ArrayList<>(expected);
                if (vertices.size() == 1) vertices.add(0, current.subtract(motion));
                vertices.add(current.add(motion));
                assertEquals(vertices, render);
                assertEquals(expected, history);
                history.add(Vec3.ZERO);
                render.remove(0);
                assertEquals(expected, buffer.view());
                if (frame == capacity + 1) {
                    buffer.trimTo(1);
                    expected.subList(0, expected.size() - 1).clear();
                }
            }
        }
    }

    @Test
    void renderFillsMissingPointsWithoutChangingRecordedHistory() {
        var buffer = new PositionTrailBuffer(2);
        Vec3 a = Vec3.ZERO, b = new Vec3(1, 0, 1), c = b.scale(2);
        assertEquals(List.of(a, b, c), buffer.renderSnapshot(c, b));
        buffer.record(b);
        assertEquals(List.of(a, b), buffer.renderSnapshot(b.add(0.0001D, 0, 0), b));
        assertEquals(List.of(a, b, c), buffer.renderSnapshot(c, b));
        buffer.record(c);
        buffer.renderSnapshot(a, b).clear();
        assertEquals(List.of(b, c), buffer.view());
    }
}
