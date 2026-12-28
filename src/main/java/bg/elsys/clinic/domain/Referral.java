package bg.elsys.clinic.domain;

import jakarta.persistence.Entity;

import java.util.List;

/**
 * A referral to another doctor or to a test. It has no period of validity.
 */
@Entity
public class Referral extends MedicalDocument {

    protected Referral() {
    }

    Referral(DocumentHeader header, DocumentDraft draft) {
        super(header, Texts.required(draft.details(), "Посочете към кого е направлението"), null, null);
    }

    @Override
    public DocumentType type() {
        return DocumentType.REFERRAL;
    }

    @Override
    protected List<String> bodyLines() {
        return List.of("Направление към: " + details());
    }
}
