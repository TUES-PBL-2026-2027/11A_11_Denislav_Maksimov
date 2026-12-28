package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.ServiceItem;
import bg.elsys.clinic.domain.ServicePackage;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.CatalogService;

import java.time.LocalDateTime;

/**
 * What was chosen in the "Услуга" list of a booking form. Services and packages are in the same list,
 * so a package's value starts with the letter P: "3" is a service and "P3" is a package.
 */
record BookingChoice(Long id, boolean isPackage) {

    private static final String PACKAGE_PREFIX = "P";

    /** {@code null} when nothing was chosen. */
    static BookingChoice parse(String value) {
        String text = Inputs.text(value);
        boolean isPackage = text.startsWith(PACKAGE_PREFIX);
        Long id = Inputs.optionalId(isPackage ? text.substring(PACKAGE_PREFIX.length()) : text);
        return id == null ? null : new BookingChoice(id, isPackage);
    }

    static BookingChoice required(String value) {
        BookingChoice choice = parse(value);
        if (choice == null) {
            throw new IllegalArgumentException("Изберете услуга");
        }
        return choice;
    }

    ServiceItem find(CatalogService catalog) {
        return isPackage ? catalog.servicePackage(id) : catalog.service(id);
    }

    void book(AppointmentService appointments, Long patientId, Long doctorId, LocalDateTime start) {
        if (isPackage) {
            appointments.bookPackage(patientId, doctorId, id, start);
        } else {
            appointments.book(patientId, doctorId, id, start);
        }
    }

    static String valueOf(ServiceItem item) {
        return item instanceof ServicePackage several ? PACKAGE_PREFIX + several.getId()
                : String.valueOf(item.singleServices().get(0).getId());
    }
}
