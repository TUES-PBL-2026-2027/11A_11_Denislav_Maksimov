package bg.elsys.clinic.web.page;

import bg.elsys.clinic.service.PatientService;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.regex.Pattern;

/**
 * The search box of the staff pages. Ten digits are an ЕГН, unless they look like a mobile number;
 * anything else is a name or a phone. The box is sent with POST, so an ЕГН never stays in the address
 * bar, the browser's history or the server's log.
 */
@Component
class PatientSearch {

    private static final Pattern TEN_DIGITS = Pattern.compile("\\d{10}");
    private static final Pattern MOBILE_PHONE = Pattern.compile("0[89][789]\\d{7}");
    private static final int MIN_LENGTH = 2;

    private final PatientService patients;

    PatientSearch(PatientService patients) {
        this.patients = patients;
    }

    /** Shows what was searched for and the patients that match it. Nothing is shown before a search. */
    void fill(Model model, String text) {
        String wanted = Inputs.text(text);
        if (!wanted.isEmpty()) {
            model.addAttribute("q", wanted);
            model.addAttribute("results", patients.search(wanted));
        }
    }

    /**
     * @param listPage the page that shows the results for a name or a phone
     * @param filePage the page of one patient, without the number at the end
     */
    String search(String text, String listPage, String filePage, RedirectAttributes redirect) {
        String wanted = Inputs.text(text);
        if (wanted.length() < MIN_LENGTH) {
            throw new IllegalArgumentException("Въведете поне " + MIN_LENGTH + " знака за търсене");
        }
        if (TEN_DIGITS.matcher(wanted).matches() && !MOBILE_PHONE.matcher(wanted).matches()) {
            return patients.findByEgn(wanted)
                    .map(patient -> "redirect:" + filePage + patient.getId())
                    .orElseGet(() -> {
                        redirect.addFlashAttribute("error", "Няма пациент с това ЕГН.");
                        return "redirect:" + listPage;
                    });
        }
        return "redirect:" + UriComponentsBuilder.fromPath(listPage).queryParam("q", "{q}")
                .encode().buildAndExpand(wanted).toUriString();
    }
}
