package bg.elsys.clinic.domain;

import java.time.LocalDate;
import java.util.List;

/**
 * Something the clinic sells: a single service or a package of services.
 *
 * <p>This is the Composite pattern. A package is priced, timed and billed as one item,
 * but it is made of single services, so the same code works for both.
 */
public interface ServiceItem {

    String name();

    /** The single services this item contains. A single service contains only itself. */
    List<MedicalService> singleServices();

    int durationMinutes();

    /** The price on the given day: a single service's price, or the sum of a package's parts. */
    Money priceOn(LocalDate date);
}
