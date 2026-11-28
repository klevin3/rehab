package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Organization.Protocols;
import medsim.ClinicalProfileType;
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

    @Test
    void selectedProfileIsPassedThroughAndStored() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);

        ProtocolEditorController.CreationResult result =
                controller.tryCreateProtocol("Pulmonary rehab", ClinicalProfileType.PULMONARY_COPD);

        assertTrue(result.isSuccess());
        assertEquals(ClinicalProfileType.PULMONARY_COPD, result.protocol().getTargetProfile());
        assertEquals(ClinicalProfileType.PULMONARY_COPD, protocols.getProtocols().get(0).getTargetProfile());
    }

    @Test
    void missingTargetProfileReturnsAnErrorWithoutStoringProtocol() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);

        ProtocolEditorController.CreationResult result = controller.tryCreateProtocol("No profile", null);

        assertFalse(result.isSuccess());
        assertEquals("Select a target patient profile", result.errorMessage());
        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void confirmedDeletionRemovesOnlyTheSelectedProtocolAndClearsSelection() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);
        var first = controller.tryCreateProtocol("Warm-up").protocol();
        var second = controller.tryCreateProtocol("Strength").protocol();
        controller.selectProtocolForDeletion(first);

        assertTrue(controller.deleteSelectedProtocol());

        assertEquals(java.util.List.of(second), controller.getProtocols());
        assertEquals(null, controller.getSelectedProtocolForDeletion());
    }

    @Test
    void deletionWithoutASelectionDoesNothing() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);
        var remaining = controller.tryCreateProtocol("Warm-up").protocol();

        assertFalse(controller.deleteSelectedProtocol());
        assertEquals(java.util.List.of(remaining), controller.getProtocols());
    }
}
