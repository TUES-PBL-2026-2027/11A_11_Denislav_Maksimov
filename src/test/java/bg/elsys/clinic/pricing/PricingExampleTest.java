package bg.elsys.clinic.pricing;

import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.MedicalService;
import bg.elsys.clinic.domain.Money;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The example from the project PDF: a 40,00 € service with 60% coverage. An insured patient pays 16,00 €,
 * the health fund pays 24,00 €; an uninsured patient pays 40,00 €
 */
class PricingExampleTest {

    private final PricingService pricing = new PricingService(List.of(
            new InsuredPricing(), new UninsuredPricing(), new ExemptPricing()));

    private final LocalDate day = LocalDate.of(2026, 12, 3);

    private MedicalService service() {
        MedicalService service = new MedicalService("EX-1", "Пример", 20, 60);
        service.addPrice(Money.ofEuros("40,00"), LocalDate.of(2026, 1, 1));
        return service;
    }

    @Test
    void insuredPatientPaysTheRemainingFortyPercent() {
        Quote quote = pricing.quote(InsuranceStatus.INSURED, service(), day).get(0).quote();
        assertThat(quote.price()).isEqualTo(Money.ofEuros("40,00"));
        assertThat(quote.nhifPart()).isEqualTo(Money.ofEuros("24,00"));
        assertThat(quote.patientPart()).isEqualTo(Money.ofEuros("16,00"));
    }

    @Test
    void uninsuredPatientPaysEverything() {
        Quote quote = pricing.quote(InsuranceStatus.UNINSURED, service(), day).get(0).quote();
        assertThat(quote.patientPart()).isEqualTo(Money.ofEuros("40,00"));
        assertThat(quote.nhifPart()).isEqualTo(Money.ZERO);
    }

    @Test
    void exemptPatientPaysNothing() {
        Quote quote = pricing.quote(InsuranceStatus.EXEMPT, service(), day).get(0).quote();
        assertThat(quote.patientPart()).isEqualTo(Money.ZERO);
        assertThat(quote.nhifPart()).isEqualTo(Money.ofEuros("40,00"));
    }

    @Test
    void thePricePicksTheNewestPriceValidOnTheDay() {
        MedicalService service = service();
        service.addPrice(Money.ofEuros("50,00"), LocalDate.of(2026, 6, 1));
        assertThat(service.priceOn(LocalDate.of(2026, 5, 31))).isEqualTo(Money.ofEuros("40,00"));
        assertThat(service.priceOn(LocalDate.of(2026, 6, 1))).isEqualTo(Money.ofEuros("50,00"));
    }
}
