package miku.united_as_one.genesis.combat.meleeproj;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Scratch geometry owned by one projectile. Both ends of the arc are sampled. */
final class MeleeSweep {
    final Sample[] samples;
    final Vector3f normal = new Vector3f();
    private final Vector3f planeX = new Vector3f();
    private final Vector3f planeY = new Vector3f();
    float halfL;
    float halfW;
    float halfH;

    MeleeSweep(int intervals) {
        samples = new Sample[intervals + 1];
        for (int i = 0; i < samples.length; i++) {
            samples[i] = new Sample();
        }
    }

    void sample(Vec3 origin, Quaternionf rotation, float from, float to, float radius) {
        rotation.transform(planeX.set(1, 0, 0)).normalize();
        rotation.transform(planeY.set(0, 1, 0)).normalize();
        rotation.transform(normal.set(0, 0, 1)).normalize();
        int intervals = samples.length - 1;
        for (int i = 0; i <= intervals; i++) {
            float angle = from + (to - from) * ((float) i / intervals);
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            Sample sample = samples[i];
            direction(sample.blade, cos, sin);
            direction(sample.tangent, -sin, cos);
            sample.x = origin.x + sample.blade.x * radius;
            sample.y = origin.y + sample.blade.y * radius;
            sample.z = origin.z + sample.blade.z * radius;
        }
    }

    private void direction(Vector3f result, float x, float y) {
        result.set(planeX.x * x + planeY.x * y,
                planeX.y * x + planeY.y * y,
                planeX.z * x + planeY.z * y).normalize();
    }

    AABB bounds(double padding) {
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (Sample sample : samples) {
            minX = Math.min(minX, sample.x);
            minY = Math.min(minY, sample.y);
            minZ = Math.min(minZ, sample.z);
            maxX = Math.max(maxX, sample.x);
            maxY = Math.max(maxY, sample.y);
            maxZ = Math.max(maxZ, sample.z);
        }
        return new AABB(minX - padding, minY - padding, minZ - padding,
                maxX + padding, maxY + padding, maxZ + padding);
    }

    boolean intersects(AABB target) {
        Vec3 center = target.getCenter();
        double ex = target.getXsize() * 0.5;
        double ey = target.getYsize() * 0.5;
        double ez = target.getZsize() * 0.5;
        for (Sample sample : samples) {
            double dx = center.x - sample.x;
            double dy = center.y - sample.y;
            double dz = center.z - sample.z;
            // Gameplay uses the three blade axes only, including touching faces.
            if (overlaps(dx, dy, dz, sample.blade, halfL, ex, ey, ez)
                    && overlaps(dx, dy, dz, sample.tangent, halfW, ex, ey, ez)
                    && overlaps(dx, dy, dz, normal, halfH, ex, ey, ez)) {
                return true;
            }
        }
        return false;
    }

    private static boolean overlaps(double dx, double dy, double dz, Vector3f axis, float half,
                                    double ex, double ey, double ez) {
        double distance = Math.abs(dx * axis.x + dy * axis.y + dz * axis.z);
        double extent = ex * Math.abs(axis.x) + ey * Math.abs(axis.y) + ez * Math.abs(axis.z);
        return distance <= half + extent;
    }

    static final class Sample {
        final Vector3f blade = new Vector3f();
        final Vector3f tangent = new Vector3f();
        double x;
        double y;
        double z;
    }
}
