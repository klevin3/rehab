package Organization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import medsim.ClinicalProfileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProtocolsTest {
    private Protocols protocols;

    @BeforeEach
    void setUp() {
        protocols = new Protocols();
    }

    @Test
    void newCollectionIsEmpty() {
        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void createdProtocolIsStoredAndReturnedWithTrimmedName() {
        TherapyProtocol created = protocols.createProtocol("  Knee recovery  ");

        assertEquals("Knee recovery", created.name());
        assertEquals(1, protocols.getProtocols().size());
        assertSame(created, protocols.getProtocols().get(0));
    }

    @Test
    void createdProtocolStoresTheSelectedTargetProfile() {
        TherapyProtocol created = protocols.createProtocol("Cardiac rehab", ClinicalProfileType.CARDIAC_REHAB);

        assertSame(ClinicalProfileType.CARDIAC_REHAB, created.getTargetProfile());
        assertSame(created, protocols.getProtocols().get(0));
    }

    @Test
    void nullTargetProfileIsRejectedWithoutChangingCollection() {
        assertThrows(NullPointerException.class,
                () -> protocols.createProtocol("Unassigned", null));

        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void protocolsKeepCreationOrder() {
        protocols.createProtocol("Warm-up");
        protocols.createProtocol("Strength");

        assertEquals("Warm-up", protocols.getProtocols().get(0).name());
        assertEquals("Strength", protocols.getProtocols().get(1).name());
    }

    @Test
    void nullOrBlankNameIsRejectedWithoutChangingCollection() {
        assertThrows(NullPointerException.class, () -> protocols.createProtocol(null));
        assertThrows(IllegalArgumentException.class, () -> protocols.createProtocol("   "));

        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void duplicateNameIsRejectedIgnoringCaseAndSurroundingWhitespace() {
        protocols.createProtocol("Knee recovery");

        assertThrows(IllegalArgumentException.class, () -> protocols.createProtocol("KNEE RECOVERY"));
        assertThrows(IllegalArgumentException.class, () -> protocols.createProtocol("  knee recovery  "));

        assertEquals(1, protocols.getProtocols().size());
    }

    @Test
    void returnedProtocolListCannotBeModified() {
        assertThrows(UnsupportedOperationException.class,
                () -> protocols.getProtocols().add(new TherapyProtocol("Warm-up")));

        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void removesOnlyTheRequestedProtocol() {
        TherapyProtocol first = protocols.createProtocol("Warm-up");
        TherapyProtocol second = protocols.createProtocol("Strength");

        assertTrue(protocols.removeProtocol(first));

        assertEquals(java.util.List.of(second), protocols.getProtocols());
        assertTrue(!protocols.removeProtocol(first));
    }
}
