package Protocol;

import Exercise.RehabilitationExercise;
import java.util.List;

/** Common component in a protocol hierarchy: an exercise leaf or a therapy module. */
public interface ProtocolComponent {
    /** Name presented for this item in the protocol. */
    String getName();

    /** Leaf exercises represented by this component, in execution order. */
    List<RehabilitationExercise> getExercises();
}
