package miku.united_as_one.core.protection;

/** Runtime backend used by the ModLauncher transformer. */
@FunctionalInterface
public interface ClassDecryptor {
    byte[] decrypt(String internalName, byte[] encodedRecord) throws Exception;
}
