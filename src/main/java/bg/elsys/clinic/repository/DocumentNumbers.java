package bg.elsys.clinic.repository;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

/**
 * Hands out the next number of a document: prescriptions, documents and invoices all draw from
 * one database sequence, so no two documents get the same number.
 */
@Repository
public class DocumentNumbers {

    private final EntityManager entityManager;

    public DocumentNumbers(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /** For example {@code RX-2026-001000}. */
    public String next(String prefix, int year) {
        Number value = (Number) entityManager
                .createNativeQuery("select next value for document_number_seq")
                .getSingleResult();
        return String.format("%s-%d-%06d", prefix, year, value.longValue());
    }
}
