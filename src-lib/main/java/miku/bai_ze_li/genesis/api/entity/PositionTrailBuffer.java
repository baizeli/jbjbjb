package miku.bai_ze_li.genesis.api.entity;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.phys.Vec3;

import java.util.AbstractList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** A bounded, chronological history. Only snapshots may outlive the current render pass. */
public final class PositionTrailBuffer {
    private final Vec3[] points;
    private int first;
    private int size;
    private List<Vec3> view;

    public PositionTrailBuffer(int maxPoints) {
        points = new Vec3[Math.max(1, maxPoints)];
    }

    public void record(Vec3 position) {
        record(position, 0.0D);
    }

    public void record(Vec3 position, double minDistanceSqr) {
        if (size != 0 && minDistanceSqr > 0.0D && position.distanceToSqr(last()) < minDistanceSqr) return;
        if (size == points.length) {
            points[first] = position;
            first = index(1);
        } else {
            points[index(size)] = position;
            size++;
        }
    }

    private int index(int offset) {
        int index = first + offset;
        return index < points.length ? index : index - points.length;
    }

    public void trimTo(int targetSize) {
        int keep = Math.max(0, targetSize);
        while (size > keep) {
            points[first] = null;
            first = index(1);
            size--;
        }
    }

    public void clear() {
        trimTo(0);
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    public Vec3 last() {
        return isEmpty() ? null : points[index(size - 1)];
    }

    public List<Vec3> snapshot() {
        Vec3[] copy = new Vec3[size];
        copyTo(copy, 0);
        return ObjectArrayList.wrap(copy);
    }

    // A wrapped history has at most two contiguous ranges in chronological order.
    private void copyTo(Vec3[] target, int offset) {
        int tail = Math.min(points.length - first, size);
        System.arraycopy(points, first, target, offset, tail);
        if (tail < size) System.arraycopy(points, 0, target, offset + tail, size - tail);
    }

    public List<Vec3> renderSnapshot(Vec3 renderPosition, Vec3 motion) {
        if (size == 0) {
            return ObjectArrayList.wrap(new Vec3[]{
                    renderPosition.subtract(motion.scale(2.0D)), renderPosition.subtract(motion), renderPosition});
        }
        Vec3 last = last();
        boolean includeHead = last.distanceToSqr(renderPosition) > 0.000001D;
        int offset = size == 1 ? 1 : 0;
        Vec3[] copy = new Vec3[offset + size + (includeHead ? 1 : 0)];
        if (offset == 1) copy[0] = last.subtract(motion);
        copyTo(copy, offset);
        if (includeHead) copy[copy.length - 1] = renderPosition;
        return ObjectArrayList.wrap(copy);
    }

    /** A read-only, live view. Later calls to record and trimTo are visible to the caller. */
    public List<Vec3> view() {
        if (view == null) {
            view = Collections.unmodifiableList(new AbstractList<>() {
                @Override
                public Vec3 get(int i) {
                    return points[index(Objects.checkIndex(i, size))];
                }

                @Override
                public int size() {
                    return PositionTrailBuffer.this.size;
                }
            });
        }
        return view;
    }
}
