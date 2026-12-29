package miku.united_as_one.genesis.client.spellhud.nativebridge;

public record NativeFrameResult(int generation, float hudVisibility,
                                float horizontalOffset, boolean hideOriginalBar,
                                byte[] commands) {
    public NativeFrameResult {
        if (generation <= 0) throw new IllegalArgumentException("generation must be positive");
        if (!Float.isFinite(hudVisibility) || hudVisibility < 0.0F || hudVisibility > 1.0F)
            throw new IllegalArgumentException("HUD visibility out of range");
        if (!Float.isFinite(horizontalOffset))
            throw new IllegalArgumentException("horizontal offset is not finite");
        commands = commands == null ? new byte[0] : commands.clone();
        new NativeCommandCursor(commands);
    }

    @Override
    public byte[] commands() {
        return commands.clone();
    }

    public NativeCommandCursor cursor() {
        return new NativeCommandCursor(commands);
    }
}
