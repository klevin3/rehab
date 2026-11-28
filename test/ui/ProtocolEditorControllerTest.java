package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Organization.Protocols;
import org.junit.jupiter.api.Test;

class ProtocolEditorControllerTest {

    @Test
    void successfulCreationReturnsProtocolAndStoresIt() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);

        ProtocolEditorController.CreationResult result = controller.tryCreateProtocol("Warm-up");

        assertTrue(result.isSuccess());
        assertEquals("Warm-up", result.protocol().name());
        assertEquals(1, protocols.getProtocols().size());
        assertEquals(null, result.errorMessage());
    }

    @Test
    void invalidCreationReturnsAnErrorWithoutStoringProtocol() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);

        ProtocolEditorController.CreationResult result = controller.tryCreateProtocol("   ");

        assertFalse(result.isSuccess());
        assertTrue(result.errorMessage() != null && !result.errorMessage().isBlank());
        assertTrue(protocols.getProtocols().isEmpty());
    }
}
