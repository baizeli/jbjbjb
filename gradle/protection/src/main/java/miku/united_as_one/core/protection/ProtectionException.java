package miku.united_as_one.core.protection;
public final class ProtectionException extends RuntimeException {
    public ProtectionException(String message, Throwable cause) { super(message, cause); }
    public ProtectionException(String message) { super(message); }
}
