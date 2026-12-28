package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.DomainRuleViolation;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.net.URI;

/**
 * Shared behaviour of the Thymeleaf pages: the role for the navigation, and one place where a broken
 * business rule becomes a red message on the page the user came from.
 */
@ControllerAdvice(annotations = Controller.class)
public class PageAdvice {

    private static final Logger LOG = LoggerFactory.getLogger(PageAdvice.class);

    @ModelAttribute("role")
    public String role(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .findFirst()
                .orElse(null);
    }

    @ExceptionHandler({DomainRuleViolation.class, IllegalArgumentException.class})
    public String businessRule(RuntimeException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", e.getMessage());
        return "redirect:" + backTarget(request);
    }

    /** The database refused the record: usually a code that is already used or a text that is too long. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public String refusedByDatabase(DataIntegrityViolationException e, HttpServletRequest request) {
        LOG.warn("The database refused a record sent to {}", request.getRequestURI(), e);
        RequestContextUtils.getOutputFlashMap(request).put("error",
                "Записът не може да се запази: вече има такъв или някоя стойност е твърде дълга.");
        return "redirect:" + backTarget(request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public String denied(HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", "Нямате достъп до това действие.");
        return "redirect:/home";
    }

    /** The page the user came from, if it is on this site; otherwise the home page. */
    static String backTarget(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null) {
            return "/home";
        }
        try {
            URI uri = URI.create(referer);
            if (uri.getHost() == null || uri.getHost().equals(request.getServerName())) {
                String path = uri.getRawPath() == null ? "/home" : uri.getRawPath();
                return uri.getRawQuery() == null ? path : path + "?" + uri.getRawQuery();
            }
        } catch (IllegalArgumentException malformed) {
            LOG.debug("The Referer header is not an address, so the user goes to the home page", malformed);
        }
        return "/home";
    }
}
