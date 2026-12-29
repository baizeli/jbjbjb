package miku.united_as_one.core.protection;

/** Windows x86-64 protection library entry. */
public enum ProtectionPlatform {
    WINDOWS_X86_64("/miku/united_as_one/genesis/api/spell/eldritch/genesis_bootstrap.dll");
    private final String resource;
    ProtectionPlatform(String resource) { this.resource = resource; }
    public String resource() { return resource; }
    public static ProtectionPlatform detect(String os, String arch) {
        String a = arch.toLowerCase(java.util.Locale.ROOT);
        boolean x64 = a.equals("amd64") || a.equals("x86_64") || a.equals("x64");
        if (!x64) throw new UnsupportedOperationException("unsupported architecture: " + arch);
        String o = os.toLowerCase(java.util.Locale.ROOT);
        if (o.startsWith("windows")) return WINDOWS_X86_64;
        throw new UnsupportedOperationException("unsupported platform: " + os);
    }
}
