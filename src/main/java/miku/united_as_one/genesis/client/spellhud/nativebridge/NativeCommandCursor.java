package miku.united_as_one.genesis.client.spellhud.nativebridge;

public final class NativeCommandCursor {
    private final byte[] data;
    private final int commandCount;
    private int commandIndex;
    private int position = Integer.BYTES;
    private int payloadEnd = -1;
    private int layer;
    private int payloadLength;

    public NativeCommandCursor(byte[] encodedCommands) {
        data = encodedCommands == null ? new byte[0] : encodedCommands;
        if (data.length < Integer.BYTES * 2)
            throw new IllegalArgumentException("truncated command buffer");
        commandCount = intAt(0);
        if (commandCount < 0 || commandCount > NativeEffectProtocol.MAX_COMMANDS)
            throw new IllegalArgumentException("command count out of range");
        validateStructure();
    }

    public boolean hasNext() {
        if (payloadEnd >= 0) throw new IllegalStateException("current command not finished");
        return commandIndex < commandCount;
    }

    public int nextType() {
        if (!hasNext()) throw new IllegalStateException("no command available");
        int type = unsignedByteAt(position++);
        layer = shortAt(position); position += Short.BYTES;
        payloadLength = unsignedShortAt(position); position += Short.BYTES;
        payloadEnd = position + payloadLength;
        commandIndex++;
        return type;
    }

    public int layer() {
        requireActive();
        return layer;
    }

    public int payloadLength() {
        requireActive();
        return payloadLength;
    }

    public int readByte() {
        requireBytes(1);
        return data[position++];
    }

    public int readUnsignedByte() {
        requireBytes(1);
        return unsignedByteAt(position++);
    }

    public boolean readBoolean() {
        int value = readUnsignedByte();
        if (value > 1) throw new IllegalArgumentException("invalid command boolean");
        return value != 0;
    }

    public int readInt() {
        requireBytes(Integer.BYTES);
        int value = intAt(position);
        position += Integer.BYTES;
        return value;
    }

    public float readFloat() {
        float value = Float.intBitsToFloat(readInt());
        if (!Float.isFinite(value))
            throw new IllegalArgumentException("non-finite command float");
        return value;
    }

    public void finishCommand() {
        requireActive();
        if (position != payloadEnd)
            throw new IllegalArgumentException("command payload was not fully consumed");
        payloadEnd = -1;
    }

    public void skipRemaining() {
        requireActive();
        position = payloadEnd;
    }

    public void requireEnd() {
        if (payloadEnd >= 0 || commandIndex != commandCount)
            throw new IllegalStateException("command buffer not fully consumed");
        if (intAt(position) != NativeEffectProtocol.END_MARKER
                || position + Integer.BYTES != data.length)
            throw new IllegalArgumentException("invalid command end marker");
    }

    private void validateStructure() {
        int scan = Integer.BYTES;
        for (int index = 0; index < commandCount; index++) {
            if (scan + 5 > data.length) throw new IllegalArgumentException("truncated command header");
            int type = unsignedByteAt(scan++);
            if (!NativeEffectProtocol.isKnownCommand(type))
                throw new IllegalArgumentException("unknown command type: " + type);
            scan += Short.BYTES;
            int length = unsignedShortAt(scan); scan += Short.BYTES;
            if (scan + length > data.length)
                throw new IllegalArgumentException("truncated command payload");
            scan += length;
        }
        if (scan + Integer.BYTES != data.length
                || intAt(scan) != NativeEffectProtocol.END_MARKER)
            throw new IllegalArgumentException("invalid command end marker");
    }

    private void requireActive() {
        if (payloadEnd < 0) throw new IllegalStateException("no active command");
    }

    private void requireBytes(int count) {
        requireActive();
        if (count < 0 || position + count > payloadEnd)
            throw new IllegalArgumentException("command payload over-read");
    }

    private int intAt(int offset) {
        if (offset < 0 || offset + 4 > data.length)
            throw new IllegalArgumentException("truncated integer");
        return unsignedByteAt(offset) << 24 | unsignedByteAt(offset + 1) << 16
                | unsignedByteAt(offset + 2) << 8 | unsignedByteAt(offset + 3);
    }

    private int shortAt(int offset) {
        return (short) unsignedShortAt(offset);
    }

    private int unsignedShortAt(int offset) {
        if (offset < 0 || offset + 2 > data.length)
            throw new IllegalArgumentException("truncated short");
        return unsignedByteAt(offset) << 8 | unsignedByteAt(offset + 1);
    }

    private int unsignedByteAt(int offset) {
        if (offset < 0 || offset >= data.length)
            throw new IllegalArgumentException("truncated byte");
        return data[offset] & 0xFF;
    }
}
