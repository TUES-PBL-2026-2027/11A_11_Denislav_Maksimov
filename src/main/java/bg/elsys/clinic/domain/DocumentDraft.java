package bg.elsys.clinic.domain;

import java.time.LocalDate;

/**
 * What the doctor typed for a document, before it is created.
 *
 * @param details   the target of a referral, the purpose of a certificate, or the reason for an absence
 * @param validFrom the first day the document applies, when it has a period
 * @param validTo   the last day the document applies, when it has a period
 */
public record DocumentDraft(String details, LocalDate validFrom, LocalDate validTo) {
}
