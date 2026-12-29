package miku.united_as_one.core.protection;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ProtectedTexturePathTest {
    @Test void mapsPngToEncryptedResource() {
        assertEquals("/assets/genius_genesis/textures/block/example.sb",
                ProtectedTexturePath.encrypted("/textures/block/example.png"));
    }
    @Test void keepsDevelopmentPng() {
        assertEquals("/assets/genius_genesis/textures/block/example.png",
                ProtectedTexturePath.development("textures/block/example"));
    }
}
