package miku.united_as_one.genesis.client.spellhud.nativebridge;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class NativeEffectProtocol {
    public static final int MAGIC = 0x47534546; // GSEF
    public static final int VERSION = 6;
    public static final int CARD = 1;
    public static final int RECT = 2;
    public static final int AFTERIMAGE = 3;
    public static final int ARROW = 4;
    public static final int INFO_ANCHOR = 5;
    public static final int END_MARKER = 0x454E4421;
    public static final int MAX_COMMANDS = 512;
    private static final int CONFIGURE_BOOK = 1;
    private static final int FRAME_INPUT = 2;
    private static final int FRAME_RESULT = 3;
    private static final int MAX_CARDS = 100;
    private static final int MAX_STRING_BYTES = 1024;

    private NativeEffectProtocol() {}

    public static byte[] encodeSpellBook(NativeSpellBookInput input) {
        return write(out -> {
            header(out, CONFIGURE_BOOK);
            out.writeInt(input.generation());
            out.writeInt(input.cards().size());
            for (var card : input.cards()) {
                writeString(out, card.spellId());
                out.writeInt(card.color());
                out.writeByte(card.frameKind());
            }
        });
    }

    public static NativeSpellBookInput decodeSpellBook(byte[] bytes) {
        try (DataInputStream in = input(bytes)) {
            header(in, CONFIGURE_BOOK);
            int generation = positiveInt(in.readInt(), "generation");
            int cardCount = count(in.readInt(), MAX_CARDS, "cards");
            List<NativeSpellBookInput.CardDefinition> cards = new ArrayList<>(cardCount);
            for (int index = 0; index < cardCount; index++) {
                cards.add(new NativeSpellBookInput.CardDefinition(readString(in), in.readInt(),
                        count(in.readUnsignedByte(), 2, "frameKind")));
            }
            requireEnd(in);
            return new NativeSpellBookInput(generation, cards);
        } catch (IOException | RuntimeException exception) {
            throw invalid(exception);
        }
    }

    public static byte[] encodeFrame(NativeFrameInput input) {
        return write(out -> {
            header(out, FRAME_INPUT);
            out.writeInt(input.generation());
            out.writeLong(input.nowMillis());
            out.writeBoolean(input.targetVisible());
            out.writeInt(input.selectedIndex());
            out.writeBoolean(input.casting());
            out.writeFloat(unit(input.castProgress(), "castProgress"));
            out.writeInt(input.viewportHeight());
            var signal = input.selectionSignal();
            out.writeByte(signal.source().ordinal());
            out.writeInt(signal.previousIndex());
            out.writeInt(signal.selectedIndex());
            out.writeByte(signal.direction());
            out.writeLong(signal.startedAtMillis());
            float[] cooldowns = input.cooldowns();
            out.writeInt(cooldowns.length);
            for (float cooldown : cooldowns)
                out.writeFloat(unit(cooldown, "cooldown"));
        });
    }

    public static NativeFrameInput decodeFrame(byte[] bytes) {
        try (DataInputStream in = input(bytes)) {
            header(in, FRAME_INPUT);
            int generation = positiveInt(in.readInt(), "generation");
            long now = in.readLong();
            if (now < 0L) throw new IllegalArgumentException("time out of range");
            boolean visible = in.readBoolean();
            int selected = in.readInt();
            boolean casting = in.readBoolean();
            float cast = unit(in.readFloat(), "castProgress");
            int viewportHeight = positiveCount(in.readInt(), 16384, "viewportHeight");
            int sourceCode = in.readUnsignedByte();
            var sources = miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState
                    .SelectionSource.values();
            if (sourceCode >= sources.length)
                throw new IllegalArgumentException("selection source out of range");
            var signal = new miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState
                    .SelectionSignal(sources[sourceCode], in.readInt(), in.readInt(),
                    direction(in.readByte()), in.readLong());
            int cooldownCount = count(in.readInt(), MAX_CARDS, "cooldowns");
            float[] cooldowns = new float[cooldownCount];
            for (int index = 0; index < cooldownCount; index++)
                cooldowns[index] = unit(in.readFloat(), "cooldown");
            requireEnd(in);
            return new NativeFrameInput(generation, now, visible, selected, casting, cast,
                    viewportHeight, signal, cooldowns);
        } catch (IOException | RuntimeException exception) {
            throw invalid(exception);
        }
    }

    public static byte[] encodeFrameResult(NativeFrameResult result) {
        return write(out -> {
            header(out, FRAME_RESULT);
            out.writeInt(result.generation());
            out.writeFloat(unit(result.hudVisibility(), "hudVisibility"));
            out.writeFloat(finite(result.horizontalOffset(), "horizontalOffset"));
            out.writeBoolean(result.hideOriginalBar());
            out.write(result.commands());
        });
    }

    public static NativeFrameResult decodeFrameResult(byte[] bytes) {
        try (DataInputStream in = input(bytes)) {
            header(in, FRAME_RESULT);
            int generation = positiveInt(in.readInt(), "generation");
            float visibility = unit(in.readFloat(), "hudVisibility");
            float offset = finite(in.readFloat(), "horizontalOffset");
            boolean hide = in.readBoolean();
            byte[] commands = in.readAllBytes();
            NativeFrameResult result = new NativeFrameResult(generation, visibility,
                    offset, hide, commands);
            validateCommands(result.commands());
            return result;
        } catch (IOException | RuntimeException exception) {
            throw invalid(exception);
        }
    }

    public static void validateCommands(byte[] commands) {
        NativeCommandCursor cursor = new NativeCommandCursor(commands);
        while (cursor.hasNext()) {
            cursor.nextType();
            int unread = cursor.payloadLength();
            for (int index = 0; index < unread; index++) cursor.readByte();
            cursor.finishCommand();
        }
        cursor.requireEnd();
    }

    public static boolean isKnownCommand(int type) {
        return type >= CARD && type <= INFO_ANCHOR;
    }

    private static DataInputStream input(byte[] bytes) {
        if (bytes == null) throw new IllegalArgumentException("native data is null");
        return new DataInputStream(new ByteArrayInputStream(bytes));
    }

    private static void header(DataOutputStream out, int messageType) throws IOException {
        out.writeInt(MAGIC); out.writeInt(VERSION); out.writeInt(messageType);
    }

    private static void header(DataInputStream in, int expectedType) throws IOException {
        if (in.readInt() != MAGIC || in.readInt() != VERSION || in.readInt() != expectedType)
            throw new IllegalArgumentException("native protocol header mismatch");
    }

    private static void writeString(DataOutputStream out, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_STRING_BYTES) throw new IllegalArgumentException("string too long");
        out.writeInt(bytes.length); out.write(bytes);
    }

    private static String readString(DataInputStream in) throws IOException {
        int length = count(in.readInt(), MAX_STRING_BYTES, "string bytes");
        return new String(in.readNBytes(length), StandardCharsets.UTF_8);
    }

    private static int count(int value, int maximum, String name) {
        if (value < 0 || value > maximum) throw new IllegalArgumentException(name + " out of range");
        return value;
    }

    private static int positiveCount(int value, int maximum, String name) {
        if (value < 1 || value > maximum)
            throw new IllegalArgumentException(name + " out of range");
        return value;
    }

    private static int positiveInt(int value, String name) {
        if (value <= 0) throw new IllegalArgumentException(name + " must be positive");
        return value;
    }

    private static float finite(float value, String name) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException(name + " is not finite");
        return value;
    }

    private static float unit(float value, String name) {
        finite(value, name);
        if (value < 0.0F || value > 1.0F) throw new IllegalArgumentException(name + " out of range");
        return value;
    }

    private static int direction(int value) {
        if (value < -1 || value > 1) {
            throw new IllegalArgumentException("direction indicator out of range");
        }
        return value;
    }

    private static void requireEnd(DataInputStream in) throws IOException {
        if (in.available() != 0) throw new IllegalArgumentException("trailing native data");
    }

    private static byte[] write(Writer writer) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(bytes)) { writer.write(out); }
            return bytes.toByteArray();
        } catch (IOException exception) { throw new IllegalStateException(exception); }
    }

    private static IllegalArgumentException invalid(Exception cause) {
        return cause instanceof IllegalArgumentException invalid ? invalid
                : new IllegalArgumentException("invalid native protocol data", cause);
    }

    @FunctionalInterface private interface Writer { void write(DataOutputStream out) throws IOException; }
}
