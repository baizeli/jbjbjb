package miku.united_as_one.genesis.content.entity.protected_zombie;

public final class ReverseHealthMathTest {
    private ReverseHealthMathTest() {
    }

    public static void main(String[] args) {
        assertClose(-400.0F, ReverseHealthMath.damage(ReverseHealthMath.full(800), 400));
        assertTrue(ReverseHealthMath.isAlive(-0.01F), "negative true health must be alive");
        assertTrue(!ReverseHealthMath.isAlive(0), "zero true health must be dead");
        assertClose(10.0F, ReverseHealthMath.mirror(-400, 800, 20));
        assertClose(9.975F, ReverseHealthMath.mirror(-399, 800, 20));
        assertClose(0, ReverseHealthMath.damage(-0.1F, 10));
        assertClose(-800, ReverseHealthMath.heal(-799, 5, 800));
        assertClose(-799, ReverseHealthMath.heal(-799, -5, 800));
        assertClose(0, ReverseHealthMath.mirror(0, 800, 20));
        assertClose(0, ReverseHealthMath.limitIncomingDamage(Float.NaN, 10));
        assertClose(10, ReverseHealthMath.limitIncomingDamage(Float.POSITIVE_INFINITY, 10));
        assertClose(4.0F, ReverseHealthMath.limitIncomingDamage(4.0F, 10.0F));
        assertClose(10.0F, ReverseHealthMath.limitIncomingDamage(Float.MAX_VALUE, 10.0F));
        assertClose(0.0F, ReverseHealthMath.limitIncomingDamage(-1.0F, 10.0F));
    }

    private static void assertClose(float expected, float actual) {
        if (!Float.isFinite(actual) || Math.abs(expected - actual) > 0.0001F) {
            throw new AssertionError("expected " + expected + " but got " + actual);
        }
    }

    private static void assertTrue(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
