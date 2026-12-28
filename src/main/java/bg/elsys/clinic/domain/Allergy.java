package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.Objects;

/**
 * A known allergy of a patient. Prescriptions are checked against these.
 */
@Entity
@Table(name = "allergy")
public class Allergy extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Column(nullable = false, length = 120)
    private String substance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Severity severity;

    protected Allergy() {
    }

    public Allergy(Patient patient, String substance, Severity severity) {
        this.patient = patient;
        this.substance = Texts.required(substance, "Веществото е задължително");
        this.severity = Objects.requireNonNull(severity, "Тежестта е задължителна");
    }

    public Patient getPatient() {
        return patient;
    }

    public String getSubstance() {
        return substance;
    }

    public Severity getSeverity() {
        return severity;
    }
}
