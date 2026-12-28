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

    static final int FIRST_YEAR = 1900;

    @ManyToOne(optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "since_year")
    private Integer sinceYear;

    protected ChronicCondition() {
    }

    public ChronicCondition(Patient patient, String name, Integer sinceYear, int currentYear) {
        this.patient = patient;
        this.name = Texts.required(name, "Името на заболяването е задължително");
        if (sinceYear != null && (sinceYear < FIRST_YEAR || sinceYear > currentYear)) {
            throw new IllegalArgumentException("Годината трябва да е между " + FIRST_YEAR + " и " + currentYear);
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
