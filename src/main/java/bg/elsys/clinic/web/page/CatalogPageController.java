package bg.elsys.clinic.web.page;

import bg.elsys.clinic.service.CatalogService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** The catalogs the clinic works with: services with their prices, packages, medicines, laboratory tests. */
@Controller
@RequestMapping("/admin")
public class CatalogPageController {

    private final CatalogService catalog;

    CatalogPageController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @PostMapping("/services")
    public String addService(@RequestParam String code, @RequestParam String name, @RequestParam String durationMin,
                             @RequestParam String nhifCoveragePct, @RequestParam String price,
                             @RequestParam String validFrom, RedirectAttributes redirect) {
        catalog.addService(code.trim(), name.trim(), Inputs.requiredInt(durationMin, "продължителност"),
                Inputs.requiredInt(nhifCoveragePct, "процент покритие от НЗОК"),
                Inputs.requiredPrice(price), Inputs.requiredDate(validFrom, "дата от кога важи"));
        redirect.addFlashAttribute("message", "Услугата е добавена.");
        return "redirect:/admin";
    }

    @PostMapping("/services/{id}/prices")
    public String addPrice(@PathVariable Long id, @RequestParam String price, @RequestParam String validFrom,
                           RedirectAttributes redirect) {
        catalog.addPrice(id, Inputs.requiredPrice(price), Inputs.requiredDate(validFrom, "дата от кога важи"));
        redirect.addFlashAttribute("message", "Новата цена е записана.");
        return "redirect:/admin";
    }

    @PostMapping("/packages")
    public String addPackage(@RequestParam String code, @RequestParam String name,
                             @RequestParam(required = false) List<Long> serviceIds, RedirectAttributes redirect) {
        catalog.createPackage(code.trim(), name.trim(), serviceIds == null ? List.of() : serviceIds);
        redirect.addFlashAttribute("message", "Пакетът е създаден.");
        return "redirect:/admin";
    }

    @PostMapping("/medicines")
    public String addMedicine(@RequestParam String name, @RequestParam String activeSubstance,
                              RedirectAttributes redirect) {
        catalog.addMedicine(name.trim(), activeSubstance.trim());
        redirect.addFlashAttribute("message", "Лекарството е добавено.");
        return "redirect:/admin";
    }

    @PostMapping("/interactions")
    public String addInteraction(@RequestParam Long medicineAId, @RequestParam Long medicineBId,
                                 @RequestParam String warning, RedirectAttributes redirect) {
        catalog.addInteraction(medicineAId, medicineBId, warning.trim());
        redirect.addFlashAttribute("message", "Взаимодействието е записано.");
        return "redirect:/admin";
    }

    @PostMapping("/lab-tests")
    public String addLabTest(@RequestParam String code, @RequestParam String name, @RequestParam String unit,
                             @RequestParam(required = false) String refMin,
                             @RequestParam(required = false) String refMax, RedirectAttributes redirect) {
        catalog.addLabTest(code.trim(), name.trim(), unit.trim(), Inputs.optionalDecimal(refMin),
                Inputs.optionalDecimal(refMax));
        redirect.addFlashAttribute("message", "Видът анализ е добавен.");
        return "redirect:/admin";
    }
}
