package bg.elsys.clinic.web.page;

import bg.elsys.clinic.service.AttachmentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * A file over the size limit is refused before Spring has chosen a controller, so an advice limited to
 * controllers (like PageAdvice) does not see it. This one has no limits and sends the user back with a message.
 */
@ControllerAdvice
public class UploadSizeAdvice {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String tooLarge(HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error",
                "Файлът е по-голям от " + AttachmentService.MAX_MEGABYTES + " MB");
        return "redirect:" + PageAdvice.backTarget(request);
    }
}
