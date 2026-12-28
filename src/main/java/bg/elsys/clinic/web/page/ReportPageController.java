package bg.elsys.clinic.web.page;

import bg.elsys.clinic.service.ReportService;
import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;
import bg.elsys.clinic.service.report.ReportPeriod;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.LocalDate;

/** The administrator's reports, shown on a page or exported to a file. */
@Controller
@RequestMapping("/admin/reports")
public class ReportPageController {

    private static final String DEFAULT_KIND = "visits";

    private final ReportService reports;
    private final Clock clock;

    ReportPageController(ReportService reports, Clock clock) {
        this.reports = reports;
        this.clock = clock;
    }

    @GetMapping
    public String show(@RequestParam(defaultValue = DEFAULT_KIND) String kind,
                       @RequestParam(required = false) String from, @RequestParam(required = false) String to,
                       Model model) {
        ReportPeriod period = period(from, to);
        model.addAttribute("report", reports.build(kind, period));
        model.addAttribute("kind", kind);
        model.addAttribute("kinds", reports.kinds());
        model.addAttribute("from", period.from());
        model.addAttribute("to", period.to());
        model.addAttribute("formats", ReportFormat.values());
        return "admin/report";
    }

    /** The same report as a file. */
    @GetMapping(params = "format")
    public ResponseEntity<byte[]> export(@RequestParam(defaultValue = DEFAULT_KIND) String kind,
                                         @RequestParam(required = false) String from,
                                         @RequestParam(required = false) String to,
                                         @RequestParam ReportFormat format) {
        ReportPeriod period = period(from, to);
        Report report = reports.build(kind, period);
        String fileName = kind + "-" + period.from() + "-" + period.to() + "." + format.extension();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(format.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .body(reports.export(report, format));
    }

    private ReportPeriod period(String from, String to) {
        return ReportPeriod.orThisMonth(Inputs.optionalDate(from), Inputs.optionalDate(to), LocalDate.now(clock));
    }
}
