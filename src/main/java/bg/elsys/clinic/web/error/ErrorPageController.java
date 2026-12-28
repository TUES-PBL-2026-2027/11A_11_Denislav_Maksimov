package bg.elsys.clinic.web.error;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

/** Shows one friendly error page for every failure that is not a business rule. */
@Controller
public class ErrorPageController implements ErrorController {

    @RequestMapping("/error")
    public String error(Model model, HttpServletRequest request) {
        Object status = request.getAttribute("jakarta.servlet.error.status_code");
        model.addAttribute("status", status == null ? 500 : status);
        return "error";
    }
}
