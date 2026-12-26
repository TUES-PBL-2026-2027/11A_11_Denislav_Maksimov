package bg.elsys.clinic.web.page;

import bg.elsys.clinic.service.BillingService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;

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
    public String home(Model model) {
        LocalDate today = LocalDate.now(clock);
        model.addAttribute("today", today);
        model.addAttribute("visits", billing.visitsWithoutInvoice());
        model.addAttribute("invoices", billing.issuedOn(today));
        model.addAttribute("turnover", billing.turnover(today));
        return "cashier/home";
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
