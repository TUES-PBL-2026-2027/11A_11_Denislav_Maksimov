# База данни

[← Към README](../README.md)

Схемата е нормализирана: всеки факт е записан на едно място, връзките са с външни ключове, а правилата
са записани като ограничения в самата база. Имената на таблиците и полетата са на английски, като в кода.
Схемата се създава от Flyway ([V1__schema.sql](../src/main/resources/db/migration/V1__schema.sql)), а
справочните данни (МКБ-10, услуги, цени, лекарства, изследвания) се зареждат от
[V2__reference_data.sql](../src/main/resources/db/migration/V2__reference_data.sql).
[V3__packages_and_reminders.sql](../src/main/resources/db/migration/V3__packages_and_reminders.sql) добавя
записване на пакет и отметка, че напомнянето е пратено; старите данни се запазват. При старт Hibernate
проверява дали entity класовете съвпадат със схемата (`ddl-auto=validate`).

Пълното описание (диаграми, всички колони, връзки, нормализация) е в [Клиника-Фаза1-ER-модел.pdf](Клиника-Фаза1-ER-модел.pdf).
То е от фаза Plan и не съдържа двете колони от V3 (`appointment.package_id` и `appointment.reminded_at`);
HTML версията му се генерира от схемата с
`python3 docs/er/build_er.py src/main/resources/db/migration/V1__schema.sql er.html` и се отпечатва като PDF от браузъра.

Базата има 29 таблици и една последователност. За да се четат лесно, диаграмите са разделени на три
части. Таблица, която участва в няколко части, има полета само в първата диаграма, в която се появява.

## Хора, достъп и одит

```mermaid
erDiagram
    user_account ||--o| staff : "профил на служител"
    user_account |o--o| patient : "профил на пациент"
    user_account ||--o{ notification : "получава"
    staff |o--o{ patient : "личен лекар"
    patient ||--o{ allergy : "има"
    patient ||--o{ chronic_condition : "има"
    staff ||--o{ working_hours : "работно време"
    staff ||--o{ unavailability : "отсъства"

    user_account {
        bigint id PK
        varchar username UK
        varchar password_hash "BCrypt"
        varchar role "PATIENT, DOCTOR, NURSE, ..."
        int failed_logins
        timestamp locked_until
    }
    staff {
        bigint id PK
        bigint user_account_id FK, UK
        varchar first_name
        varchar last_name
        varchar specialty
        varchar phone
        varchar email
        boolean active
    }
    patient {
        bigint id PK
        bigint user_account_id FK, UK "може да липсва"
        varchar egn_encrypted "AES-GCM"
        varchar egn_hmac UK "за търсене по ЕГН"
        varchar first_name
        varchar last_name
        varchar phone
        varchar email
        varchar address
        varchar blood_type
        varchar insurance_status
        varchar emergency_contact
        bigint personal_doctor_id FK
    }
    allergy {
        bigint id PK
        bigint patient_id FK
        varchar substance
        varchar severity
    }
    chronic_condition {
        bigint id PK
        bigint patient_id FK
        varchar name
        int since_year
    }
    working_hours {
        bigint id PK
        bigint staff_id FK
        varchar day_of_week
        time start_time
        time end_time
    }
    unavailability {
        bigint id PK
        bigint staff_id FK
        timestamp starts_at
        timestamp ends_at
        varchar reason
    }
    notification {
        bigint id PK
        bigint recipient_id FK
        varchar message
        timestamp created_at
        timestamp read_at
    }
    audit_log {
        bigint id PK
        varchar username "без FK"
        varchar action
        varchar entity
        bigint entity_id
        bigint patient_id "без FK"
        timestamp occurred_at
    }
```

`audit_log` нарочно няма външни ключове: дневникът трябва да остане и ако потребител или пациент
бъде променен, а записите в него само се добавят, никога не се редактират.

## Услуги, цени и записване на час

```mermaid
erDiagram
    service ||--o{ service_price : "цена във времето"
    service_package ||--o{ service_package_item : "съдържа"
    service ||--o{ service_package_item : "влиза в"
    patient ||--o{ appointment : "записва"
    staff ||--o{ appointment : "лекар"
    service |o--o{ appointment : "за услуга"
    service_package |o--o{ appointment : "или за пакет"
    patient ||--o{ waitlist_entry : "чака"
    staff ||--o{ waitlist_entry : "при лекар"

    service {
        bigint id PK
        varchar code UK
        varchar name
        int duration_min
        int nhif_coverage_pct "покритие от НЗОК, %"
    }
    service_price {
        bigint id PK
        bigint service_id FK
        bigint price_cents "в центове"
        date valid_from
    }
    service_package {
        bigint id PK
        varchar code UK
        varchar name
    }
    service_package_item {
        bigint package_id PK, FK
        bigint service_id PK, FK
    }
    appointment {
        bigint id PK
        bigint patient_id FK
        bigint doctor_id FK
        bigint service_id FK "услуга или пакет"
        bigint package_id FK "услуга или пакет"
        timestamp starts_at
        timestamp ends_at
        timestamp reminded_at "напомнянето е пратено"
        varchar status "BOOKED, CONFIRMED, COMPLETED, ..."
        timestamp active_start "изчислимо поле"
    }
    waitlist_entry {
        bigint id PK
        bigint patient_id FK
        bigint doctor_id FK
        date desired_date
        timestamp created_at
        timestamp notified_at
    }
```

`service_package_item` е свързващата таблица за връзката много към много между пакет и услуга
(шаблонът Composite в кода). Цената не е поле на `service`, а отделна таблица: така старите фактури
пазят цената, валидна в деня на прегледа, а новата цена важи от `valid_from` нататък.

## Преглед, документи, плащане и лаборатория

```mermaid
erDiagram
    appointment ||--o| visit : "води до"
    icd10_code |o--o{ visit : "диагноза"
    patient ||--o{ measurement : "има"
    visit |o--o{ measurement : "по време на"
    visit ||--o{ prescription : "издава"
    prescription ||--o{ prescription_item : "съдържа"
    medicine ||--o{ prescription_item : "предписано"
    medicine ||--o{ drug_interaction : "лекарство А"
    medicine ||--o{ drug_interaction : "лекарство Б"
    visit ||--o{ medical_document : "издава"
    visit ||--o{ attachment : "прикачен файл"
    visit ||--o{ invoice : "таксува"
    invoice |o--o{ invoice : "сторнира"
    invoice ||--o{ invoice_line : "редове"
    service ||--o{ invoice_line : "за услуга"
    visit ||--o{ lab_order : "поръчва"
    lab_test_type ||--o{ lab_order : "вид изследване"
    lab_order ||--o| lab_result : "дава"

    visit {
        bigint id PK
        bigint appointment_id FK, UK
        varchar complaint
        varchar diagnosis_code FK
        varchar treatment
        varchar recommendations
        timestamp locked_at "след приключване не се редактира"
    }
    icd10_code {
        varchar code PK
        varchar name
    }
    measurement {
        bigint id PK
        bigint patient_id FK
        bigint visit_id FK "може да липсва"
        timestamp measured_at
        decimal weight_kg
        int height_cm
        decimal temperature_c
        int pulse
        int systolic
        int diastolic
    }
    medicine {
        bigint id PK
        varchar name UK
        varchar active_substance
    }
    drug_interaction {
        bigint id PK
        bigint medicine_a_id FK
        bigint medicine_b_id FK
        varchar warning
    }
    prescription {
        bigint id PK
        bigint visit_id FK
        varchar number UK
        date issued_on
    }
    prescription_item {
        bigint id PK
        bigint prescription_id FK
        bigint medicine_id FK
        varchar dose
        int times_per_day
        int duration_days
    }
    medical_document {
        bigint id PK
        varchar dtype "SickLeave, Referral, ..."
        bigint visit_id FK
        varchar number UK
        varchar verification_code UK "за QR проверка"
        timestamp issued_at
        varchar details
        date valid_from
        date valid_to
    }
    attachment {
        bigint id PK
        bigint visit_id FK
        varchar file_name
        varchar stored_name UK
        varchar content_type
        bigint size_bytes
        timestamp uploaded_at
    }
    invoice {
        bigint id PK
        bigint visit_id FK
        varchar number UK
        bigint storno_of_id FK "сторнираната фактура"
        timestamp issued_at
        bigint total_cents
        bigint patient_part_cents
        bigint nhif_part_cents
    }
    invoice_line {
        bigint id PK
        bigint invoice_id FK
        bigint service_id FK
        bigint price_cents
        bigint patient_part_cents
        bigint nhif_part_cents
    }
    lab_test_type {
        bigint id PK
        varchar code UK
        varchar name
        varchar unit
        decimal ref_min
        decimal ref_max
    }
    lab_order {
        bigint id PK
        bigint visit_id FK
        bigint test_type_id FK
        varchar status
        timestamp ordered_at
    }
    lab_result {
        bigint id PK
        bigint lab_order_id FK, UK
        decimal result_value
        boolean out_of_range
        timestamp entered_at
    }
```

Направленията, болничните, медицинските удостоверения и бележките за училище са в една таблица,
`medical_document` (наследяване „една таблица за йерархията“). Колоната `dtype` пази името на класа
(`Referral`, `SickLeave`, `MedicalCertificate`, `SchoolNote`).
`valid_from` и `valid_to` се попълват само за документи с период, например болничен лист.

Номерата на рецепти, документи и фактури идват от последователността `document_number_seq`
(започва от 1000). Така два едновременни прегледа никога не получават един и същ номер.

## Ограничения, които пази базата

- **Двойно записване.** `appointment.active_start` е изчислимо поле: равно е на `starts_at`, докато
  часът е `BOOKED` или `CONFIRMED`, и е `NULL` при всеки друг статус
  (`COMPLETED`, `CANCELLED`, `NO_SHOW`). Ограничението
  `uq_appointment_doctor_slot UNIQUE (doctor_id, active_start)` не позволява два активни часа при един
  лекар в едно и също време, а отмененият час освобождава мястото. Това е втората защита срещу двойно
  записване; първата е заключването в сервиза (виж [Записване на час без застъпване](design.md#записване-на-час-без-застъпване)).
- **Уникални стойности:** `user_account.username`, `patient.egn_hmac`, `service.code`,
  `service_package.code`, `medicine.name`, `lab_test_type.code`, номерата на рецепти, документи и
  фактури, `medical_document.verification_code` и `attachment.stored_name`.
- **Услуга или пакет:** всеки час е точно за едно от двете (`CHECK` върху `service_id` и `package_id`).
- **Едно към едно:** профилът на служител и на пациент (`user_account_id UNIQUE`), прегледът и часът
  (`visit.appointment_id UNIQUE`), поръчката за изследване и резултатът (`lab_result.lab_order_id UNIQUE`).
- **Работно време:** един ред на лекар за ден от седмицата (`UNIQUE (staff_id, day_of_week)`).
- **Пакети:** една услуга се среща най-много веднъж в пакет (съставен първичен ключ
  `(package_id, service_id)`).
- **ЕГН** не се пази като открит текст: `egn_encrypted` е шифрован с AES-GCM, а `egn_hmac` е отпечатък,
  по който се търси, без да се дешифрира.
- **Суми** се пазят в евроцентове (`*_cents`, цели числа), за да няма грешки от закръгляне. Пример:
  40,00 € = 4000; при 60% покритие пациентът плаща 1600, а НЗОК плаща 2400.
- **История не се трие.** Отменен час остава със статус, грешна фактура се сторнира с нова фактура
  (`storno_of_id`), неактивен служител се маркира с `active = false`, а приключен преглед се заключва
  (`locked_at`).
- **Одит:** индексът `idx_audit_patient (patient_id, occurred_at)` прави бърза справката „кой е
  отварял картона на този пациент“.
