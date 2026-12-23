package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A diagnosis code from the international classification ICD-10 (МКБ-10).
 * The code itself is the primary key.
 */
@Entity
@Table(name = "icd10_code")
public class Icd10Code {

    @Id
    @Column(length = 10)
    private String code;

    @Column(nullable = false, length = 255)
    private String name;

    protected Icd10Code() {
    }

    public Icd10Code(String code, String name) {
        this.code = Patient.requireText(code, "Кодът по МКБ-10 е задължителен");
        this.name = Patient.requireText(name, "Името на диагнозата е задължително");
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }
}
