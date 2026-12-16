package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ClinicalTag;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import Organization.Protocols;
import java.util.List;
import java.util.Set;
import medsim.ClinicalProfileType;
import org.junit.jupiter.api.Test;

class DemoDataTest {
    @Test
    void demoStartsWithOneProtocolReadyForGrouping() {
        var catalog = new ExerciseCatalog();
        var protocols = new Protocols();
        DemoData.populate(catalog, protocols);

        assertEquals(1, protocols.getProtocols().size());
        var group = protocols.getProtocols().get(0);
        assertEquals("Group Demo", group.name());
        var exercises = List.copyOf(group.getExercises());
        assertEquals(6, exercises.size());
        assertEquals(exercises, group.getComponents());
        group.groupExercises("Upper limb", exercises.subList(0, 2));
        assertEquals(5, group.getComponents().size());
        assertEquals(exercises, group.getExercises());
    }

    @Test
    void smartDemoAppliesFiltersBeforeCappingTheExerciseCount() {
        var catalog = new ExerciseCatalog();
        var protocols = new Protocols();
        DemoData.populate(catalog, protocols);
        var controller = new ProtocolEditorController(protocols, catalog);

        var result = controller.tryGenerateSmartProtocol("Filtered demo", ClinicalProfileType.ATHLETIC,
                AnatomicalDistrict.CARDIO, 4, Set.of(ClinicalTag.SEATED_ONLY), Set.of(ClinicalTag.LOW_IMPACT), 6);

        assertTrue(result.isSuccess(), result.errorMessage());
        var matches = result.protocol().getExercises();
        assertEquals(List.of("Seated Cardio March"),
                matches.stream().map(RehabilitationExercise::name).toList());
        assertTrue(matches.stream().allMatch(exercise -> !exercise.getClinicalTags().isEmpty()));
    }
}
