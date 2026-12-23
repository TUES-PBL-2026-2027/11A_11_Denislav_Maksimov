package bg.elsys.clinic.domain;

import jakarta.persistence.Entity;

import java.time.LocalDateTime;
import java.util.List;

/**
 * A referral to another doctor or to a test. It has no period of validity.
 */
@Entity
public class Referral extends MedicalDocument {

    @Override
    public DocumentType type() {
        return DocumentType.REFERRAL;
    }

    protected Referral() {
    }

    Referral(Visit visit, String number, String verificationCode, LocalDateTime issuedAt, String target) {
        super(visit, number, verificationCode, issuedAt, requireTarget(target), null, null);
    }

    private static String requireTarget(String target) {
        return Patient.requireText(target, "Посочете към кого е направлението");
    }

    @Override
    public String title() {
        return DocumentType.REFERRAL.label();
    }

    @Override
    protected List<String> bodyLines() {
        return List.of("Направление към: " + details());
    }
}
