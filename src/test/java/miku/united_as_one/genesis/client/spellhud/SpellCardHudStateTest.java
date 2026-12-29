package miku.united_as_one.genesis.client.spellhud;

public final class SpellCardHudStateTest {
    private SpellCardHudStateTest() {
    }

    public static void main(String[] args) {
        toggleDisablesAndReenablesTheReplacementHud();
    }

    private static void toggleDisablesAndReenablesTheReplacementHud() {
        SpellCardHudState state = new SpellCardHudState(true);

        assertTrue(state.isEnabled(), "the replacement HUD starts enabled");
        assertFalse(state.toggle(), "the first X press disables the replacement HUD");
        assertTrue(state.toggle(), "the second X press enables the replacement HUD");
    }

    private static void assertTrue(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }

    private static void assertFalse(boolean value, String message) {
        assertTrue(!value, message);
    }

}
