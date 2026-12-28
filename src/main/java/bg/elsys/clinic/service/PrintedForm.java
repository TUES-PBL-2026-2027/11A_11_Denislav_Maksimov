package bg.elsys.clinic.service;

import java.util.List;

/**
 * A form that is only printed, such as a prescription or an invoice: a heading and lines of text.
 * An empty line leaves a gap. The renderer adds the clinic's logo and name.
 */
public record PrintedForm(String title, List<String> lines) {

    public PrintedForm {
        lines = List.copyOf(lines);
    }
}
