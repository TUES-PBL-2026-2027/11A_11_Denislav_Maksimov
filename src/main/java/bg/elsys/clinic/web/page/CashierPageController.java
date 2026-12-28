package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Invoice;
import bg.elsys.clinic.domain.InvoiceTotals;
import bg.elsys.clinic.service.BillingService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** The cashier: invoices for closed visits, storno, and the day's turnover. */
@Controller
@RequestMapping("/cashier")
public class CashierPageController {

    private final BillingService billing;
    private final Clock clock;

    public CashierPageController(BillingService billing, Clock clock) {
        this.billing = billing;
        this.clock = clock;
    }

    @GetMapping({"", "/"})
    public String home(@RequestParam(required = false) String date, Model model) {
        LocalDate chosen = Inputs.optionalDate(date);
        LocalDate day = chosen != null ? chosen : LocalDate.now(clock);
        List<Invoice> issued = billing.issuedOn(day);
        model.addAttribute("day", day);
        model.addAttribute("isToday", day.equals(LocalDate.now(clock)));
        model.addAttribute("visits", billing.visitsWithoutInvoice());
        model.addAttribute("invoices", issued);
        model.addAttribute("stornoable", billing.stornoable(issued));
        model.addAttribute("turnover", InvoiceTotals.of(issued));
        return "cashier/home";
    }

    @GetMapping("/invoices/{id}/pdf")
    public ResponseEntity<byte[]> invoicePdf(@PathVariable Long id) {
        return Downloads.pdf(billing.pdf(id));
    }

    @PostMapping("/visits/{id}/invoice")
    public String invoice(@PathVariable Long id, RedirectAttributes redirect) {
        var invoice = billing.invoice(id);
        redirect.addFlashAttribute("message", "Издадена е фактура " + invoice.getNumber() + ".");
        return "redirect:/cashier";
    }

    @PostMapping("/invoices/{id}/storno")
    public String storno(@PathVariable Long id, RedirectAttributes redirect) {
        var storno = billing.storno(id);
        redirect.addFlashAttribute("message", "Фактурата е сторнирана с " + storno.getNumber() + ".");
        return "redirect:/cashier";
    }
}
