package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Measurement;
import bg.elsys.clinic.domain.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MeasurementRepository extends JpaRepository<Measurement, Long> {

    List<Measurement> findByPatientOrderByMeasuredAtDesc(Patient patient);
}
