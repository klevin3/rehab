package medsim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import medsim.strategy.PatientProfileStrategy;

/**
 * Characterization tests verifying nominal deterministic trajectories,
 * clinical profile differences, and session-level stochastic perturbation (> 0.85).
 */
class PatientTelemetrySimulatorTest {

    @Test
    void preservesAllFourBuiltInProfilesAndTheirOriginalParameters() {
        var registry = PatientProfileRegistry.withBuiltInProfiles();
        var expectedParameters = Map.of(
                ClinicalProfileType.ATHLETIC,
                new PatientProfileParameters(58.0, 98.5, 8.5, 0.08, 0.10,
                        0.05, 0.15, 0.15, 0.008, -0.06, 0.4),
                ClinicalProfileType.CARDIAC_REHAB,
                new PatientProfileParameters(72.0, 98.5, 11.5, 0.12, 0.035,
                        0.18, 0.08, 0.08, 0.018, -0.03, 0.7),
                ClinicalProfileType.FRAGILE_ELDERLY,
                new PatientProfileParameters(68.0, 98.5, 6.5, 0.05, 0.03,
                        0.22, 0.06, 0.06, 0.024, -0.025, 0.6),
                ClinicalProfileType.PULMONARY_COPD,
                new PatientProfileParameters(78.0, 95.0, 9.5, 0.09, 0.045,
                        0.75, 0.07, 0.04, 0.020, -0.03, 0.8)
        );
        var originalTypes = List.of(
                ClinicalProfileType.ATHLETIC,
                ClinicalProfileType.CARDIAC_REHAB,
                ClinicalProfileType.FRAGILE_ELDERLY,
                ClinicalProfileType.PULMONARY_COPD
        );
        var expectedRegisteredTypes = List.of(
                ClinicalProfileType.ATHLETIC,
                ClinicalProfileType.CARDIAC_REHAB,
                ClinicalProfileType.FRAGILE_ELDERLY,
                ClinicalProfileType.PULMONARY_COPD,
                ClinicalProfileType.HYPERTENSIVE
        );

        assertEquals(expectedRegisteredTypes, registry.registeredTypes());
        for (ClinicalProfileType type : originalTypes) {
            PatientProfileStrategy profile = registry.get(type);
            PatientProfileParameters expected = expectedParameters.get(type);
            assertSame(type, profile.type());
            assertEquals(expected, profile.parameters());

            var first = new PatientTelemetrySimulator(type, 73L);
            var replay = new PatientTelemetrySimulator(type, 73L);
            assertSame(type, first.getProfileType());
            assertEquals(expected.baselineHeartRateBpm(), first.getCurrentSample().getHeartRateBpm(), 1e-6);
            assertEquals(expected.baselineSpo2Percentage(), first.getCurrentSample().getSpo2Percentage(), 1e-6);

            TelemetrySample firstSample = first.step(1, 5, false);
            TelemetrySample replaySample = replay.step(1, 5, false);
            assertEquals(firstSample.getHeartRateBpm(), replaySample.getHeartRateBpm(), 1e-6);
            assertEquals(firstSample.getSpo2Percentage(), replaySample.getSpo2Percentage(), 1e-6);
            assertEquals(firstSample.getFatigueIndex(), replaySample.getFatigueIndex(), 1e-6);
            assertEquals(firstSample.getPainScore(), replaySample.getPainScore());
        }
    }

    @Test
    void everySuppliedProfileIsSelectableAndProducesValidTelemetry() {
        var originalTypes = List.of(
                ClinicalProfileType.ATHLETIC,
                ClinicalProfileType.CARDIAC_REHAB,
                ClinicalProfileType.FRAGILE_ELDERLY,
                ClinicalProfileType.PULMONARY_COPD
        );
        var selectableTypes = List.of(ClinicalProfileType.values());
        assertTrue(selectableTypes.containsAll(originalTypes),
                "All four supplied profiles must remain available to the profile selectors");

        for (ClinicalProfileType type : originalTypes) {
            var simulator = new PatientTelemetrySimulator(type, 73L);
            assertEquals(type, simulator.getProfileType(), "Simulator must use the selected profile");
            assertValidTelemetrySample(type, simulator.getCurrentSample());

            for (int step = 0; step < 20; step++) {
                assertValidTelemetrySample(type, simulator.step(1, 5, false));
            }
            for (int step = 0; step < 10; step++) {
                assertValidTelemetrySample(type, simulator.step(1, 0, true));
            }
        }
    }

    private static void assertValidTelemetrySample(ClinicalProfileType type, TelemetrySample sample) {
        assertNotNull(sample, type + " must produce a telemetry sample");
        assertTrue(sample.getElapsedSeconds() >= 0, type + " elapsed time must not be negative");
        assertTrue(Double.isFinite(sample.getHeartRateBpm()), type + " heart rate must be finite");
        assertTrue(sample.getHeartRateBpm() >= 40.0 && sample.getHeartRateBpm() <= 220.0,
                type + " heart rate must remain within simulator bounds");
        assertTrue(Double.isFinite(sample.getSpo2Percentage()), type + " SpO2 must be finite");
        assertTrue(sample.getSpo2Percentage() >= 70.0 && sample.getSpo2Percentage() <= 100.0,
                type + " SpO2 must remain within simulator bounds");
        assertTrue(Double.isFinite(sample.getFatigueIndex()), type + " fatigue must be finite");
        assertTrue(sample.getFatigueIndex() >= 0.0 && sample.getFatigueIndex() <= 10.0,
                type + " fatigue must remain within simulator bounds");
        assertTrue(sample.getPainScore() >= 0 && sample.getPainScore() <= 10,
                type + " pain score must remain within simulator bounds");
    }

    @Test
    void registersAndSimulatesTheIllustrativeHypertensiveProfile() {
        var registry = PatientProfileRegistry.withBuiltInProfiles();
        var expectedTypes = List.of(
                ClinicalProfileType.ATHLETIC,
                ClinicalProfileType.CARDIAC_REHAB,
                ClinicalProfileType.FRAGILE_ELDERLY,
                ClinicalProfileType.PULMONARY_COPD,
                ClinicalProfileType.HYPERTENSIVE
        );
        var expectedParameters = new PatientProfileParameters(76.0, 98.5, 10.0, 0.10, 0.045,
                0.10, 0.08, 0.07, 0.016, -0.025, 0.7);

        assertEquals(expectedTypes, registry.registeredTypes());
        assertEquals(expectedParameters,
                registry.get(ClinicalProfileType.HYPERTENSIVE).parameters());
        assertTrue(List.of(ClinicalProfileType.values()).contains(ClinicalProfileType.HYPERTENSIVE),
                "HYPERTENSIVE must be available to profile selectors");

        var first = new PatientTelemetrySimulator(ClinicalProfileType.HYPERTENSIVE, 42L);
        var replay = new PatientTelemetrySimulator(ClinicalProfileType.HYPERTENSIVE, 42L);
        assertEquals(ClinicalProfileType.HYPERTENSIVE, first.getProfileType());
        assertEquals(76.0, first.getCurrentSample().getHeartRateBpm(), 1e-6);
        assertEquals(98.5, first.getCurrentSample().getSpo2Percentage(), 1e-6);
        assertValidTelemetrySample(ClinicalProfileType.HYPERTENSIVE, first.getCurrentSample());

        TelemetrySample firstExerciseSample = first.step(5, 4, false);
        TelemetrySample replayExerciseSample = replay.step(5, 4, false);
        assertEquals(firstExerciseSample.getHeartRateBpm(), replayExerciseSample.getHeartRateBpm(), 1e-6);
        assertEquals(firstExerciseSample.getSpo2Percentage(), replayExerciseSample.getSpo2Percentage(), 1e-6);
        assertValidTelemetrySample(ClinicalProfileType.HYPERTENSIVE, firstExerciseSample);
        for (int step = 0; step < 3; step++) {
            firstExerciseSample = first.step(5, 4, false);
            assertValidTelemetrySample(ClinicalProfileType.HYPERTENSIVE, firstExerciseSample);
        }
        assertTrue(firstExerciseSample.getHeartRateBpm() > 76.0);
        assertTrue(firstExerciseSample.getFatigueIndex() > 0.0);

        TelemetrySample recoveredSample = firstExerciseSample;
        for (int step = 0; step < 3; step++) {
            recoveredSample = first.step(5, 0, true);
            assertValidTelemetrySample(ClinicalProfileType.HYPERTENSIVE, recoveredSample);
        }
        assertTrue(recoveredSample.getHeartRateBpm() < firstExerciseSample.getHeartRateBpm());
        assertTrue(recoveredSample.getFatigueIndex() < firstExerciseSample.getFatigueIndex());
    }

    @Test
    void rejectsInvalidHypertensiveParametersBeforeSimulationCanStart() {
        var invalidBaseline = assertThrows(IllegalArgumentException.class,
                () -> new PatientProfileParameters(39.0, 98.5, 10.0, 0.10, 0.045,
                        0.10, 0.08, 0.07, 0.016, -0.025, 0.7));
        assertTrue(invalidBaseline.getMessage().contains("baselineHeartRateBpm"));

        var missingBaseline = assertThrows(IllegalArgumentException.class,
                () -> new PatientProfileParameters(Double.NaN, 98.5, 10.0, 0.10, 0.045,
                        0.10, 0.08, 0.07, 0.016, -0.025, 0.7));
        assertTrue(missingBaseline.getMessage().contains("baselineHeartRateBpm"));

        var missingParameters = new PatientProfileStrategy() {
            @Override
            public ClinicalProfileType type() {
                return ClinicalProfileType.HYPERTENSIVE;
            }

            @Override
            public PatientProfileParameters parameters() {
                return null;
            }
        };
        assertThrows(NullPointerException.class,
                () -> new PatientProfileRegistry().register(missingParameters));

        var registry = PatientProfileRegistry.withBuiltInProfiles();
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(registry.get(ClinicalProfileType.HYPERTENSIVE)));
    }

    @Test
    void rejectsUnregisteredDuplicateAndInvalidPatientProfiles() {
        var emptyRegistry = new PatientProfileRegistry();
        assertThrows(IllegalArgumentException.class,
                () -> emptyRegistry.get(ClinicalProfileType.HYPERTENSIVE));
        assertThrows(NullPointerException.class, () -> emptyRegistry.register(null));

        var registry = PatientProfileRegistry.withBuiltInProfiles();
        assertThrows(IllegalArgumentException.class,
                () -> registry.register(registry.get(ClinicalProfileType.HYPERTENSIVE)));
        assertThrows(NullPointerException.class, () -> registry.register(new PatientProfileStrategy() {
            @Override
            public ClinicalProfileType type() {
                return null;
            }

            @Override
            public PatientProfileParameters parameters() {
                return registry.get(ClinicalProfileType.ATHLETIC).parameters();
            }
        }));
        assertThrows(IllegalArgumentException.class,
                () -> new PatientProfileParameters(230.0, 98.5, 10.0, 0.1, 0.04,
                        0.1, 0.08, 0.07, 0.016, -0.025, 0.7));
    }

    @Test
    void testDeterministicTrajectoryAndCardiacDrift() {
        // Seed 42L -> initial nextDouble() == 0.7276 (<= 0.85, nominal session)
        PatientTelemetrySimulator sim1 = new PatientTelemetrySimulator(ClinicalProfileType.CARDIAC_REHAB, 42L);
        PatientTelemetrySimulator sim2 = new PatientTelemetrySimulator(ClinicalProfileType.CARDIAC_REHAB, 42L);

        TelemetrySample last1 = null;
        TelemetrySample last2 = null;

        for (int t = 0; t < 20; t++) {
            last1 = sim1.step(1, 8, false);
            last2 = sim2.step(1, 8, false);
        }

        assertNotNull(last1);
        assertEquals(20, last1.getElapsedSeconds());
        assertEquals(last1.getHeartRateBpm(), last2.getHeartRateBpm(), 1e-6);
        assertEquals(last1.getSpo2Percentage(), last2.getSpo2Percentage(), 1e-6);
        assertEquals(last1.getFatigueIndex(), last2.getFatigueIndex(), 1e-6);
        assertTrue(last1.getHeartRateBpm() > 135.0, "Cardiac rehab patient should exhibit steep HR rise");
    }

    @Test
    void testPulmonaryCopdDesaturationUnderLoad() {
        PatientTelemetrySimulator copdSim = new PatientTelemetrySimulator(ClinicalProfileType.PULMONARY_COPD, 100L);
        PatientTelemetrySimulator athleticSim = new PatientTelemetrySimulator(ClinicalProfileType.ATHLETIC, 100L);

        TelemetrySample copdSample = null;
        TelemetrySample athleticSample = null;

        for (int t = 0; t < 30; t++) {
            copdSample = copdSim.step(1, 7, false);
            athleticSample = athleticSim.step(1, 7, false);
        }

        assertNotNull(copdSample);
        assertNotNull(athleticSample);
        assertTrue(copdSample.getSpo2Percentage() < 92.0, "COPD profile should desaturate under sustained exertion");
        assertTrue(copdSample.getSpo2Percentage() < athleticSample.getSpo2Percentage());
    }

    @Test
    void testPerturbedSessionWhenInitialRandomDrawExceedsThreshold() {
        // Seed 42L -> initial nextDouble() = 0.7276 (<= 0.85, nominal)
        // Seed 9999L -> initial nextDouble() = 0.8815 (> 0.85, perturbed)
        PatientTelemetrySimulator nominalSim = new PatientTelemetrySimulator(ClinicalProfileType.PULMONARY_COPD, 42L);
        PatientTelemetrySimulator perturbedSim = new PatientTelemetrySimulator(ClinicalProfileType.PULMONARY_COPD, 9999L);
        PatientTelemetrySimulator perturbedReplaySim = new PatientTelemetrySimulator(ClinicalProfileType.PULMONARY_COPD, 9999L);
        
        TelemetrySample nominal = null;
        TelemetrySample perturbed = null;
        TelemetrySample perturbedReplay = null;

        for (int t = 0; t < 20; t++) {
            nominal = nominalSim.step(1, 6, false);
            perturbed = perturbedSim.step(1, 6, false);
            perturbedReplay = perturbedReplaySim.step(1, 6, false);
        }

        assertNotNull(nominal);
        assertNotNull(perturbed);
        assertNotNull(perturbedReplay);
        assertEquals(perturbed.getHeartRateBpm(), perturbedReplay.getHeartRateBpm(), 1e-6);
        assertEquals(perturbed.getSpo2Percentage(), perturbedReplay.getSpo2Percentage(), 1e-6);
        assertEquals(perturbed.getFatigueIndex(), perturbedReplay.getFatigueIndex(), 1e-6);
        assertTrue(perturbed.getHeartRateBpm() > nominal.getHeartRateBpm() + 9.0,
                "Perturbed session should exhibit elevated HR compared to nominal session");
        assertTrue(perturbed.getSpo2Percentage() < nominal.getSpo2Percentage() - 3.0,
                "Perturbed session should exhibit lower SpO2 than nominal session");
        assertTrue(perturbed.getFatigueIndex() > nominal.getFatigueIndex() + 1.5,
                "Perturbed session should accumulate fatigue faster than nominal session");
    }

    @Test
    void testRecoveryAndResetBehavior() {
        PatientTelemetrySimulator sim = new PatientTelemetrySimulator(ClinicalProfileType.FRAGILE_ELDERLY, 7L);

        for (int t = 0; t < 15; t++) {
            sim.step(1, 6, false);
        }
        double peakHr = sim.getCurrentSample().getHeartRateBpm();

        for (int t = 0; t < 30; t++) {
            sim.step(1, 0, true);
        }
        double recoveredHr = sim.getCurrentSample().getHeartRateBpm();
        assertTrue(recoveredHr < peakHr, "Heart rate should decrease during rest phase");

        sim.reset();
        assertEquals(0, sim.getCurrentSample().getElapsedSeconds());
        assertEquals(68.0, sim.getCurrentSample().getHeartRateBpm(), 1e-6);
        assertEquals(0.0, sim.getCurrentSample().getFatigueIndex(), 1e-6);
    }

    @Test
    void testInvalidInputsThrowException() {
        assertThrows(NullPointerException.class, () -> new PatientTelemetrySimulator(null, 1L));
        assertThrows(IllegalArgumentException.class,
                () -> new PatientTelemetrySimulator(ClinicalProfileType.ATHLETIC, 250.0, 98.0, 1L));

        PatientTelemetrySimulator sim = new PatientTelemetrySimulator(ClinicalProfileType.ATHLETIC, 1L);
        assertThrows(IllegalArgumentException.class, () -> sim.step(0, 5, false));
        assertThrows(IllegalArgumentException.class, () -> sim.step(1, 11, false));
    }
}
