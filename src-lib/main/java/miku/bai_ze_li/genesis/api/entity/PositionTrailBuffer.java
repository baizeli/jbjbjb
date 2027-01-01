package miku.bai_ze_li.genesis.api.entity;

import net.minecraft.world.phys.Vec3;

import java.util.AbstractList;
import java.util.ArrayList;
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
        List<Vec3> result = new ArrayList<>(size);
        appendTo(result);
        return result;
    }

    private void appendTo(List<Vec3> target) {
        for (int i = 0; i < size; i++) target.add(points[index(i)]);
    }

    public List<Vec3> renderSnapshot(Vec3 renderPosition, Vec3 motion) {
        List<Vec3> result = new ArrayList<>(Math.max(3, size + 1));
        if (isEmpty()) {
            result.add(renderPosition.subtract(motion.scale(2.0D)));
            result.add(renderPosition.subtract(motion));
            result.add(renderPosition);
            return result;
        }
        if (size == 1) result.add(last().subtract(motion));
        appendTo(result);
        if (last().distanceToSqr(renderPosition) > 0.000001D) result.add(renderPosition);
        return result;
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
