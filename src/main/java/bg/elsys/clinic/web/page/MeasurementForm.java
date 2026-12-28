package bg.elsys.clinic.web.page;

import bg.elsys.clinic.service.MedicalRecordService;

/** The measurement fields as they were typed. The nurse and the doctor use the same ones. */
record MeasurementForm(String weightKg, String heightCm, String temperatureC, String pulse, String systolic,
                       String diastolic) {

    MedicalRecordService.MeasurementValues values() {
        return new MedicalRecordService.MeasurementValues(Inputs.optionalDecimal(weightKg),
                Inputs.optionalInt(heightCm), Inputs.optionalDecimal(temperatureC), Inputs.optionalInt(pulse),
                Inputs.optionalInt(systolic), Inputs.optionalInt(diastolic));
    }
}
