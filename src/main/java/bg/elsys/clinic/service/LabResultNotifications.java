package bg.elsys.clinic.service;

import bg.elsys.clinic.service.event.LabResultReady;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tells the patient that a laboratory result is ready. The message does not say what the result is,
 * only where to read it.
 */
@Component
public class LabResultNotifications {

    private final PatientService patients;
    private final Notifier notifier;

    public LabResultNotifications(PatientService patients, Notifier notifier) {
        this.patients = patients;
        this.notifier = notifier;
    }

    @EventListener
    @Transactional
    public void onResultReady(LabResultReady event) {
        notifier.notify(patients.getPatient(event.patientId()).getUserAccount(),
                "Готов е резултатът от изследването „" + event.testName() + "“. Вижте го в „Лабораторни резултати“.");
    }
}
