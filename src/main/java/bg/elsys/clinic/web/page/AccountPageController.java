package bg.elsys.clinic.web.page;

import bg.elsys.clinic.service.AccountService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** The signed-in user's own account. Every role may change its password here. */
@Controller
@RequestMapping("/account")
public class AccountPageController {

    private final AccountService accounts;

    public AccountPageController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    public String account(Authentication auth, Model model) {
        model.addAttribute("username", auth.getName());
        return "account";
    }

    @PostMapping("/password")
    public String changePassword(Authentication auth, @RequestParam String currentPassword,
                                 @RequestParam String newPassword, @RequestParam String repeatedPassword,
                                 RedirectAttributes redirect) {
        if (!newPassword.equals(repeatedPassword)) {
            throw new IllegalArgumentException("Двете нови пароли не съвпадат");
        }
        if (newPassword.equals(currentPassword)) {
            throw new IllegalArgumentException("Новата парола трябва да е различна от текущата");
        }
        accounts.changePassword(auth.getName(), currentPassword, newPassword);
        redirect.addFlashAttribute("message", "Паролата е сменена.");
        return "redirect:/account";
    }
}
