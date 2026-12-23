package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A known bad combination of two medicines, with the warning to show the doctor.
 */
@Entity
@Table(name = "drug_interaction")
public class DrugInteraction extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "medicine_a_id", nullable = false)
    private Medicine medicineA;

    @ManyToOne(optional = false)
    @JoinColumn(name = "medicine_b_id", nullable = false)
    private Medicine medicineB;

    @Column(nullable = false, length = 300)
    private String warning;

    protected DrugInteraction() {
    }

    public DrugInteraction(Medicine medicineA, Medicine medicineB, String warning) {
        if (medicineA.equals(medicineB)) {
            throw new IllegalArgumentException("Едно лекарство не може да взаимодейства само със себе си");
        }
        this.medicineA = medicineA;
        this.medicineB = medicineB;
        this.warning = Patient.requireText(warning, "Предупреждението е задължително");
    }

    public Medicine getMedicineA() {
        return medicineA;
    }

    public Medicine getMedicineB() {
        return medicineB;
    }

    public String getWarning() {
        return warning;
    }

    /** True when the pair is this interaction, in either order. */
    public boolean concerns(Medicine first, Medicine second) {
        return (medicineA.equals(first) && medicineB.equals(second))
                || (medicineA.equals(second) && medicineB.equals(first));
    }
}
