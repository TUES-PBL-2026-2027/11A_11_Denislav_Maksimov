package bg.elsys.clinic.web.page;

import bg.elsys.clinic.service.PrescriptionService.ItemRequest;
import org.springframework.util.MultiValueMap;

import java.util.List;
import java.util.stream.IntStream;

/**
 * The medicine rows of the prescription form. Every column comes as a list, and the values with the same
 * position belong to one row.
 *
 * The raw parameters are read on purpose: Spring would split a single dose such as "1,5 таблетки" at the comma.
 */
final class PrescriptionForm {

    private PrescriptionForm() {
    }

    /** The filled rows. A row without a medicine is skipped. */
    static List<ItemRequest> items(MultiValueMap<String, String> parameters) {
        int rows = parameters.getOrDefault("medicineId", List.of()).size();
        return IntStream.range(0, rows)
                .filter(row -> !value(parameters, "medicineId", row).isEmpty())
                .mapToObj(row -> item(parameters, row))
                .toList();
    }

    private static ItemRequest item(MultiValueMap<String, String> parameters, int row) {
        return new ItemRequest(
                Inputs.requiredId(value(parameters, "medicineId", row), "лекарство"),
                value(parameters, "dose", row),
                Inputs.requiredInt(value(parameters, "timesPerDay", row), "брой приема на ден"),
                Inputs.requiredInt(value(parameters, "durationDays", row), "продължителност в дни"));
    }

    private static String value(MultiValueMap<String, String> parameters, String column, int row) {
        List<String> values = parameters.getOrDefault(column, List.of());
        return row < values.size() ? Inputs.text(values.get(row)) : "";
    }
}
