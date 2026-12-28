package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A long-term illness the patient has, such as asthma or diabetes.
 */
@Entity
@Table(name = "chronic_condition")
public class ChronicCondition extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "since_year")
    private Integer sinceYear;

    protected ChronicCondition() {
    }

    public ChronicCondition(Patient patient, String name, Integer sinceYear) {
        this.patient = patient;
        this.name = Patient.requireText(name, "Името на заболяването е задължително");
        if (sinceYear != null && (sinceYear < 1900 || sinceYear > java.time.Year.now().getValue())) {
            throw new IllegalArgumentException("Годината трябва да е между 1900 и тази година");
        }
        this.sinceYear = sinceYear;
    }

    public Patient getPatient() {
        return patient;
    }

    public String getName() {
        return name;
    }

    public Integer getSinceYear() {
        return sinceYear;
    }
}
