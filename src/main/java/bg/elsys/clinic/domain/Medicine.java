package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * A medicine that can be prescribed.
 */
@Entity
@Table(name = "medicine")
public class Medicine extends BaseEntity {

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Column(name = "active_substance", nullable = false, length = 120)
    private String activeSubstance;

    protected Medicine() {
    }

    public Medicine(String name, String activeSubstance) {
        this.name = Texts.required(name, "Името на лекарството е задължително");
        this.activeSubstance = Texts.required(activeSubstance, "Активното вещество е задължително");
    }

    public String getName() {
        return name;
    }

    public String getActiveSubstance() {
        return activeSubstance;
    }
}
