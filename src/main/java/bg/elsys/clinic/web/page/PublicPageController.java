package bg.elsys.clinic.web.page;

import bg.elsys.clinic.service.DocumentVerificationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Pages anyone may open: the login, the home redirect and the document check. */
@Controller
public class PublicPageController {

    private final DocumentVerificationService verification;

    public PublicPageController(DocumentVerificationService verification) {
        this.verification = verification;
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String error, @RequestParam(required = false) String logout,
                        Model model) {
        if (error != null) {
            model.addAttribute("error", "Грешно потребителско име или парола, или акаунтът е заключен за 15 минути.");
        }
        if (logout != null) {
            model.addAttribute("message", "Излязохте от системата.");
        }
        return "login";
    }

    /** Sends each role to its own start page. */
    @GetMapping({"/", "/home"})
    public String home(Authentication auth) {
        if (auth == null) {
            return "redirect:/login";
        }
        return auth.getAuthorities().stream().map(a -> a.getAuthority())
                .filter(a -> a.startsWith("ROLE_"))
                .findFirst()
                .map(role -> switch (role) {
                    case "ROLE_PATIENT" -> "redirect:/patient";
                    case "ROLE_DOCTOR" -> "redirect:/doctor";
                    case "ROLE_NURSE" -> "redirect:/nurse";
                    case "ROLE_RECEPTIONIST" -> "redirect:/reception";
                    case "ROLE_CASHIER" -> "redirect:/cashier";
                    case "ROLE_ADMIN" -> "redirect:/admin";
                    default -> "redirect:/login";
                })
                .orElse("redirect:/login");
    }

    @GetMapping("/verify")
    public String verifyForm() {
        return "verify";
    }

    @PostMapping("/verify")
    public String verifySubmit(@RequestParam String code) {
        return "redirect:/verify/" + code.trim().toLowerCase(java.util.Locale.ROOT);
    }

    @GetMapping("/verify/{code}")
    public String verify(@PathVariable String code, Model model) {
        model.addAttribute("code", code);
        verification.verify(code).ifPresentOrElse(
                result -> model.addAttribute("result", result),
                () -> model.addAttribute("notFound", true));
        return "verify";
    }
}
