//Assign a district to each establishment and 
package Exercise; 

import java.util.Objects;

public class RehabilitationExercise {
    private AnatomicalDistrict anatomicalDistrict;

    public RehabilitationExercise(AnatomicalDistrict anatomicalDistrict) {
        setAnatomicalDistrict(anatomicalDistrict);
    }

    public AnatomicalDistrict getAnatomicalDistrict() { //allows you to read the anatomical district associated with the exercise.
        return anatomicalDistrict;
    }

    public void setAnatomicalDistrict(AnatomicalDistrict anatomicalDistrict) { //allows for the assignment or modification of the anatomical region.
        this.anatomicalDistrict = Objects.requireNonNull(  /*This serves to check that the received value is not null.
                                                                - If the district is valid, it is assigned.
                                                                - If the district is null, Java throws a NullPointerException with the message "An anatomical district is required".
                                                                This prevents the creation of an exercise without an anatomical district.*/
                anatomicalDistrict,
                "An anatomical district is required"
        );
    }
}
