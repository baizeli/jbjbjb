package miku.bai_ze_li.genesis.api.render.effect;

public record MeleeTrailStage(
        float startAngleDeg,
        float endAngleDeg,
        int rotationDuration,
        float planeRotXDeg,
        float planeRotYDeg,
        float planeRotZDeg,
        float damageMultiplier,
        int removeTimer,
        int useType,
        int hitType
) {
    public MeleeTrailStage withDamageMultiplier(float damageMultiplier) {
        return new MeleeTrailStage(startAngleDeg, endAngleDeg, rotationDuration,
                planeRotXDeg, planeRotYDeg, planeRotZDeg, damageMultiplier, removeTimer, useType, hitType);
    }

    public MeleeTrailStage withUseType(int useType) {
        return new MeleeTrailStage(startAngleDeg, endAngleDeg, rotationDuration,
                planeRotXDeg, planeRotYDeg, planeRotZDeg, damageMultiplier, removeTimer, useType, hitType);
    }

    public MeleeTrailStage withHitType(int hitType) {
        return new MeleeTrailStage(startAngleDeg, endAngleDeg, rotationDuration,
                planeRotXDeg, planeRotYDeg, planeRotZDeg, damageMultiplier, removeTimer, useType, hitType);
    }

    public MeleeTrailStage withRemoveTimer(int removeTimer) {
        return new MeleeTrailStage(startAngleDeg, endAngleDeg, rotationDuration,
                planeRotXDeg, planeRotYDeg, planeRotZDeg, damageMultiplier, removeTimer, useType, hitType);
    }
}
