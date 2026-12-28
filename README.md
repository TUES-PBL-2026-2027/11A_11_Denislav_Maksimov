# Клиника

Уеб система за записване на часове, медицински картони и документи в малка клиника.

Учебен проект за 11 клас, ТУЕС. Автор: Денислав Максимов.

**Проектът е във фаза Code: бизнес логиката и базата са готови.** Какво остава за следващите фази е в
[План по фази](#11-план-по-фази). Идеята е в
[Клиника-идея на проекта.pdf](<docs/Клиника-идея на проекта.pdf>), а моделът на базата е в
[Клиника-Фаза1-ER-модел.pdf](docs/Клиника-Фаза1-ER-модел.pdf).

| Записване на час | Седмица на лекаря |
|---|---|
| ![Пациент избира лекар, услуга и свободен час](docs/screens/booking.png) | ![Седмичен график с един записан час](docs/screens/week.png) |
| **Преглед** | **Отчети** |
| ![Лекарят вижда алергиите, попълва прегледа и издава рецепта](docs/screens/visit.png) | ![Натовареност на лекарите с износ в Excel и PDF](docs/screens/reports.png) |

## 1. Идея

В малка клиника часовете често се записват по телефона, а картоните са на хартия. Двама
души могат да получат един и същ час, лекарят не вижда бързо предишните прегледи, а
документите се пишат на ръка.

Системата решава това на едно място. Пациентът сам записва час, без да може да се застъпи
с друг. Лекарят намира пациента по ЕГН и вижда историята му, провежда прегледа и издава
рецепти и документи. Касата изчислява сумата според осигуряването. Всеки потребител
влиза със своя акаунт и вижда само това, което ролята му позволява.

> Проектът е учебна симулация. Всички данни са измислени (ЕГН-тата са валидни по
> алгоритъма, но не са на реални хора). Няма връзка с НЗИС или НЗОК, а покритието от НЗОК е
> опростено до процент по услуга. Системата не изпраща имейли и SMS: известията са вътре в нея.

## 2. Потребители и роли

| Роля | Какво прави в системата |
|------|-------------------------|
| Пациент | Записва и отменя часове, вижда историята си, рецептите и документите, вижда кой е чел картона му. |
| Лекар | Вижда графика си, търси пациенти, провежда преглед, издава рецепти, документи и направления, поръчва изследвания. |
| Медицинска сестра | Въвежда измервания и алергии, въвежда резултати от изследвания. |
| Регистратура | Регистрира пациенти, записва и пренасрочва часове. |
| Касиер | Издава фактури и сторно, вижда дневния оборот. |
| Администратор | Управлява персонала, работното време, услугите и цените, задава нова парола при забравена, вижда отчетите. |

## 3. Функционалности

Функционалностите са разделени на три етапа по важност. **Етап 1** е ядрото: след него системата
е завършен проект, който може да се демонстрира. Етап 2 и Етап 3 са направени след това, без да се
променя архитектурата. И трите етапа са готови; известните ограничения са в
[Какво няма](#какво-няма).

| Модул | Функционалности | Етап |
|-------|-----------------|------|
| 1. Пациенти | ЕГН с проверка на контролната цифра, имена, телефон, имейл, адрес, кръвна група, алергии (вещество и тежест), хронични заболявания, контакт за спешни случаи, тегло и ръст с история, личен лекар, търсене по ЕГН, име или телефон. | Етап 1 |
| 2. Персонал и роли | Лекари, сестри, регистратура, касиер, администратор; специалност и работно време; отпуски като „блокиран период“; права по роли; смяна на парола; заключване след 3 грешни опита за вход. | Етап 1 |
| 3. Часове | Записване от пациента или от регистратурата без застъпване; дневен и седмичен график на лекаря; статуси (записан, потвърден, приключен, отменен, неявил се); отмяна и пренасрочване; чакащ списък; напомняния в системата. | Етап 1 |
| 4. Визити | Оплаквания и симптоми, измервания (температура, пулс, налягане, тегло), диагноза по МКБ-10 с търсене, лечение и препоръки, прикачени файлове, заключване след приключване, история на промените. | Етап 1 |
| 11. Сигурност (основа) | Вход и роли, одит на всяко четене и промяна на медицински данни, криптирано и маскирано ЕГН, изтичане на сесията. | Етап 1 |
| 5. Рецепти | Лекарство, доза, часове на прием и продължителност; предупреждение при алергия; предупреждение при взаимодействие (собствена малка таблица с примери); уникален номер; PDF. | Етап 2 |
| 6. Документи | Болничен, бележка за училище или работа, медицинско удостоверение, направление; уникален номер и код за проверка с QR; страница „Провери документ“; архив и повторен печат. | Етап 2 |
| 7. Осигуряване и плащане | Статус осигурен, неосигурен или освободен; процент покритие по услуга; автоматично изчисляване на дела на пациента и на НЗОК; фактура и сторно. | Етап 2 |
| 8. Услуги и цени | Каталог на услугите; пакети от услуги; цени с дата на влизане в сила. | Етап 2 |
| 9. Лаборатория | Поръчка на изследване, статуси, резултат с референтни стойности, маркиране при отклонение, известие до пациента. | Етап 3 |
| 10. Отчети | Визити по период, най-чести диагнози, натовареност на лекарите, приходи; експорт в Excel и PDF. | Етап 3 |
| 11. Сигурност (остатък) | Пациентът вижда кой е чел картона му. | Етап 3 |
| 12. Интерфейс | Отделни секции за пациент и персонал; търсене с автоматично допълване; печатни форми с лого на клиниката. | Етап 3 |

**Извън обхвата:** имейл и SMS (известията са в системата), реална връзка с НЗИС и НЗОК,
мобилно приложение и сливане на дублирани картони.

## 4. Случаи на употреба

```mermaid
flowchart LR
    Patient(["Пациент"])
    Reception(["Регистратура"])
    Cashier(["Касиер"])
    Doctor(["Лекар"])
    Nurse(["Мед. сестра"])
    Admin(["Администратор"])

    subgraph System ["Система Клиника"]
        UC1["Вход и профил"]
        UC2["История на посещенията, рецепти и документи"]
        UC3["Проверка на документ по код"]
        UC4["Записване, отмяна и пренасрочване на час"]
        UC5["Търсене на пациент по ЕГН, име, телефон"]
        UC6["Плащане, фактура и сторно"]
        UC7["Преглед: симптоми, измервания, диагноза"]
        UC8["Издаване на рецепта"]
        UC9["Издаване на документ (болничен, бележка)"]
        UC10["Изследване: поръчка и резултат"]
        UC11["Персонал, услуги и цени"]
        UC12["Отчети и експорт"]
    end

    Patient --- UC1
    Patient --- UC2
    Patient --- UC3
    Patient --- UC4
    Reception --- UC4
    Reception --- UC5
    Cashier --- UC6
    Doctor --- UC5
    Doctor --- UC7
    Doctor --- UC8
    Doctor --- UC9
    Doctor --- UC10
    Nurse --- UC7
    Nurse --- UC10
    Admin --- UC11
    Admin --- UC12
```

**Основни потребителски истории**

- **Пациент:** Като пациент искам да запиша час при личния си лекар през системата, за да не звъня по телефона.
  - Дадено е, че д-р Иванова има час в 10:00, когато избера 10:00, тогава системата отказва и показва най-близките свободни часове.
  - Дадено е свободен час в работното време, когато го избера, тогава часът се появява в „Моите часове“ със статус „записан“.
- **Лекар:** Като лекар искам да намеря пациент по ЕГН, за да видя предишните му прегледи, преди да го прегледам.
  - Дадено е валидно ЕГН на пациент, когато го търся, тогава виждам визитите му от най-новата към най-старата, а четенето се записва в одита.
  - Дадено е ЕГН с грешна контролна цифра, когато го търся, тогава виждам съобщение за грешка и търсене не се прави.
- **Лекар:** Като лекар искам да издам болничен от прегледа, за да не го пиша на ръка.
  - Дадено е приключен преглед, когато издам болничен за 5 дни, тогава се създава PDF с уникален номер и код за проверка.
  - Дадено е кодът от документа, когато някой го въведе в „Провери документ“, тогава вижда вида, датите и дали е валиден, но не и диагнозата.
- **Касиер:** Като касиер искам сумата за плащане да се смята сама, за да не греша при осигурените пациенти.
  - Дадено е услуга за 40,00 € с 60% покритие, когато пациентът е осигурен, тогава той плаща 16,00 €, а 24,00 € са за НЗОК.
  - Дадено е същата услуга, когато пациентът е неосигурен, тогава той плаща 40,00 €

## 5. Технологии

Технологиите следват примерния проект от курса (`java-library-app`). Всичко работи локално на
`localhost`. Освен Java не се инсталира нищо: Maven се сваля от `mvnw`, а базата е файл в
приложението.

| За какво | Технология | Защо |
|----------|------------|------|
| Език | Java 21 | Обектно-ориентиран език от курса по ООП. |
| Рамка | Spring Boot | Подава зависимостите през конструктора (Dependency Injection), дава уеб сървър, транзакции и сигурност. |
| Уеб страници | Spring MVC + Thymeleaf | HTML се генерира на сървъра; не е нужен отделен frontend проект. |
| REST API | Spring MVC + springdoc (Swagger) | Малко API: търсене в МКБ-10, свободни часове и търсене на пациенти; документира се само на `/swagger-ui.html`. |
| База данни | H2 във файл | Локална, без инсталация; данните остават между стартиранията. За PostgreSQL (фаза Build) трябват друга конфигурация и малка промяна в SQL файловете. |
| Достъп до данни | Spring Data JPA (Hibernate) | Хранилищата са интерфейси; бизнес логиката не съдържа SQL. |
| Схема на базата | Flyway | Схемата е в номерирани SQL файлове в Git и се създава сама при старт. |
| Вход и роли | Spring Security | Пароли с BCrypt, права по роли, проверени на сървъра. |
| Валидация | Bean Validation | Входните данни се проверяват още на входа (fail fast). |
| PDF, QR, Excel | OpenPDF, ZXing, Apache POI | Локални библиотеки, без външни услуги. |
| Тестове | JUnit 5, AssertJ, Mockito, MockMvc, ArchUnit, JaCoCo | Модулни, уеб и архитектурни тестове; отчет за покритието. |
| Сборка | Maven (`mvnw`) | Една команда за стартиране и една за тестове. |
| Версии | Git + GitHub | Хранилище в организацията на курса, малки commit-и с ясни съобщения. |
| Build и Release (ВОТ) | Docker, GitHub Actions | Започнати: образ на приложението и автоматично пускане на тестовете при всяко качване. |

## 6. Архитектура

Приложението е монолит със слоеве, както примера от курса. Заявката минава отгоре надолу,
а зависимостите сочат само надолу, към `domain`.

```mermaid
flowchart TD
    Browser["Браузър: HTML страници"]
    Client["Swagger / друг клиент: JSON"]
    Security["security: Spring Security (вход, роли, изтичане на сесията)"]
    Page["web.page: контролери към Thymeleaf шаблони"]
    Api["web.api: REST контролери към JSON"]
    Service["service: бизнес правила, транзакции, одит, събития"]
    Pricing["pricing: как се дели цената според осигуряването"]
    Ports["интерфейси в service: DocumentRenderer, FileStorage, ReportExporter, Notifier, PersonalNumberVault"]
    Repo["repository: Spring Data JPA интерфейси"]
    Domain["domain: ентити и правила на един обект"]
    Infra["infrastructure: OpenPDF, ZXing, Apache POI, файлове, известия, криптиране на ЕГН"]
    Db[("H2 файл, схема чрез Flyway")]

    Browser --> Security
    Client --> Security
    Security --> Page
    Security --> Api
    Page --> Service
    Api --> Service
    Service --> Pricing
    Pricing -.-> Domain
    Service -- ползва --> Ports
    Service -- ентити --> Repo
    Service -.-> Domain
    Repo -.-> Domain
    Repo -- SQL чрез Hibernate --> Db
    Infra -.implements.-> Ports
```

**Пакети**

```text
bg.elsys.clinic
├── web.page        HTML контролери, по един за всяка задача (график, преглед, отчети и т.н.)
├── web.api         REST контролер
├── web.error       страница и JSON отговор при грешка
├── service         бизнес правила; service.event (събития), service.report (отчети)
├── pricing         ценообразуване (Strategy)
├── domain          ентити и правилата им
├── repository      достъп до данни
├── security        вход и роли
├── infrastructure  PDF, QR, Excel, файлове, известия, криптиране
├── config          настройки и часовник
└── startup         първи администратор и демо данни при стартиране
```

**Правила**

- Контролерите нямат бизнес правила и SQL; само викат сервиз.
- Зависимостите са в една посока: web → service → repository. Няма пакети, които зависят един от друг в кръг.
- Кой има право върху един преглед се решава само в `VisitAccess`. Рецепти, документи, изследвания и файлове
  питат него, вместо всеки да повтаря проверката.
- Сервизите зависят от интерфейси (хранилища, `DocumentRenderer`, `Notifier`, `PersonalNumberVault`), а реализациите се подават през конструктора.
- REST API връща малки записи (`IcdItem`, `PatientSummary`), никога ентити. HTML страниците се правят на
  сървъра и шаблоните четат ентитита, но ЕГН стига до тях само маскирано.
- Тест с ArchUnit проверява тези правила при всяко `./mvnw test`: `web` не ползва `repository` и не взима
  бизнес решения, `domain` не зависи от външните слоеве, `service` не познава `web`, `pricing` не ползва
  базата и няма кръгови зависимости между пакетите.

## 7. База данни

Схемата е нормализирана: всеки факт е записан на едно място, връзките са с външни ключове, а правилата
са записани като ограничения в самата база. Имената на таблиците и полетата са на английски, като в кода.
Схемата се създава от Flyway ([V1__schema.sql](src/main/resources/db/migration/V1__schema.sql)), а
справочните данни (МКБ-10, услуги, цени, лекарства, изследвания) се зареждат от
[V2__reference_data.sql](src/main/resources/db/migration/V2__reference_data.sql).
[V3__packages_and_reminders.sql](src/main/resources/db/migration/V3__packages_and_reminders.sql) добавя
записване на пакет и отметка, че напомнянето е пратено; старите данни се запазват. При старт Hibernate
проверява дали entity класовете съвпадат със схемата (`ddl-auto=validate`).

Пълното описание (диаграми, всички колони, връзки, нормализация) е в [Клиника-Фаза1-ER-модел.pdf](docs/Клиника-Фаза1-ER-модел.pdf).
То е от фаза Plan и не съдържа двете колони от V3 (`appointment.package_id` и `appointment.reminded_at`);
HTML версията му се генерира от схемата с
`python3 docs/er/build_er.py src/main/resources/db/migration/V1__schema.sql er.html` и се отпечатва като PDF от браузъра.

Базата има 29 таблици и една последователност. За да се четат лесно, диаграмите са разделени на три
части. Таблица, която участва в няколко части, има полета само в първата диаграма, в която се появява.

### 7.1. Хора, достъп и одит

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

### 7.2. Услуги, цени и записване на час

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

### 7.3. Преглед, документи, плащане и лаборатория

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

### 7.4. Ограничения, които пази базата

- **Двойно записване.** `appointment.active_start` е изчислимо поле: равно е на `starts_at`, докато
  часът е `BOOKED` или `CONFIRMED`, и е `NULL` при всеки друг статус
  (`COMPLETED`, `CANCELLED`, `NO_SHOW`). Ограничението
  `uq_appointment_doctor_slot UNIQUE (doctor_id, active_start)` не позволява два активни часа при един
  лекар в едно и също време, а отмененият час освобождава мястото. Това е втората защита срещу двойно
  записване; първата е заключването в сервиза (виж раздел 9).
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

## 8. Принципи на проектиране и шаблони

### SOLID в проекта

| Правило | Къде се вижда |
|---------|---------------|
| S: една отговорност | `AppointmentService` записва часове, `BookingRules` решава кога може, `PrescriptionWarnings` търси опасности в рецептата, `InvoicePrinter` подрежда фактурата за печат. Сумите са в отделен клас `Money`. |
| O: отворен за разширение | Нов вид без промяна в работещ клас: нов отчет е само нов клас с `ManagementReport` и страницата го показва сама. Ново осигуряване (`PricingPolicy`), нов формат (`ReportExporter`) и нов вид документ (`MedicalDocument`) са нов клас и един ред в съответния списък (`InsuranceStatus`, `ReportFormat`, `DocumentType`); нито един стар метод не се променя. |
| L: заместване на родителя | `MedicalDocument` съдържа само общото. Периодът на валидност е в отделен интерфейс, защото направлението няма период; няма наследници с празни методи. |
| I: малки интерфейси | `HasValidityPeriod`, `FileStorage`, `ReportExporter`, `Notifier`: всеки клас имплементира само това, което може. |
| D: зависимост от интерфейс | Сервизите получават хранилища, `Notifier` и `Clock` през конструктора, така че могат да се подменят, без да се пипа сервизът. |

**Капсулиране:** `Appointment` няма `setStatus`. Има методи `confirm()`, `cancel()` и `complete()`,
които сами проверяват дали преходът е позволен, така че часът не може да влезе в невалидно
състояние. Акаунтът за вход е отделен обект, към който сочат пациентът и служителят (композиция
вместо наследяване).

### Проектни шаблони

| Шаблон | Проблем | Защо е подходящ | Къде в кода |
|--------|---------|-----------------|-------------|
| Strategy | Сумата за плащане зависи от осигуряването, а видовете могат да се увеличат. Отчетите също са различни сметки с еднаква употреба. | Всяка сметка е отделен клас зад общ интерфейс, вместо дълъг `switch`. Който я ползва, не знае коя точно е. | `pricing`: `PricingPolicy` с `InsuredPricing`, `UninsuredPricing`, `ExemptPricing`; избира `PricingService`. `service.report`: `ManagementReport` с `VisitsPerDoctorReport`, `TopDiagnosesReport`, `RevenueReport`, `WorkloadReport`; избира `ReportService`. |
| Factory Method | Има четири вида документи и лекарят избира вида по време на работа. | Всеки вид знае как се създава, затова сервизът не изброява класовете. | `DocumentType.create(...)`, вика се от `DocumentService`. |
| Template Method | Документите имат обща рамка (клиника, номер, пациент, дата) и различно съдържание. | Редът е написан веднъж в родителя и наследник не може да го обърка. | `MedicalDocument.contentLines()`; наследниците дават само `type()` и `bodyLines()`. |
| Observer | При отменен час трябва да реагира чакащият списък, без `AppointmentService` да го познава. | Сервизът само съобщава какво е станало; нов слушател не го променя. | `service.event`: `AppointmentCancelled` → `WaitlistService`; `LabResultReady` → `LabResultNotifications`; `StaffDeactivated` и `PasswordReset` → `SessionCloser`, който прекратява отворените сесии. |
| Composite | Пакетът от услуги трябва да се записва и таксува като една услуга. | Едната услуга и пакетът имат общ интерфейс, затова записването и цените не ги различават. | `ServiceItem` с `MedicalService` и `ServicePackage`; цената на пакета е сумата на частите му. |

```mermaid
classDiagram
    class MedicalDocument {
        <<abstract>>
        -Visit visit
        -String number
        -String verificationCode
        +type() DocumentType
        +title() String
        +contentLines() List~String~
        #bodyLines() List~String~
    }
    class HasValidityPeriod {
        <<interface>>
        +getValidFrom() LocalDate
        +getValidTo() LocalDate
        +isValidOn(LocalDate day) boolean
    }
    class DocumentType {
        <<enumeration>>
        REFERRAL
        MEDICAL_CERTIFICATE
        SCHOOL_NOTE
        SICK_LEAVE
        +label() String
        +numberPrefix() String
        +create(DocumentHeader header, DocumentDraft draft) MedicalDocument
    }
    class DocumentHeader {
        <<record>>
        +Visit visit
        +String number
        +String verificationCode
        +LocalDateTime issuedAt
    }
    class Referral
    class MedicalCertificate
    class SchoolNote
    class SickLeave

    MedicalDocument <|-- Referral
    MedicalDocument <|-- MedicalCertificate
    MedicalDocument <|-- SchoolNote
    MedicalDocument <|-- SickLeave
    HasValidityPeriod <|.. MedicalCertificate
    HasValidityPeriod <|.. SchoolNote
    HasValidityPeriod <|.. SickLeave
    DocumentType ..> MedicalDocument : creates
    DocumentType ..> DocumentHeader
```

```mermaid
classDiagram
    class ReportService {
        -List~ManagementReport~ kinds
        -List~ReportExporter~ exporters
        +kinds() List~ManagementReport~
        +build(String key, ReportPeriod period) Report
        +export(Report report, ReportFormat format) byte[]
    }
    class ManagementReport {
        <<interface>>
        +key() String
        +label() String
        +build(ReportPeriod period) Report
    }
    class ReportExporter {
        <<interface>>
        +format() ReportFormat
        +export(Report report) byte[]
    }
    class VisitsPerDoctorReport
    class TopDiagnosesReport
    class RevenueReport
    class WorkloadReport
    class ExcelReportExporter
    class PdfReportExporter

    ReportService --> ManagementReport
    ReportService --> ReportExporter
    ManagementReport <|.. VisitsPerDoctorReport
    ManagementReport <|.. TopDiagnosesReport
    ManagementReport <|.. RevenueReport
    ManagementReport <|.. WorkloadReport
    ReportExporter <|.. ExcelReportExporter
    ReportExporter <|.. PdfReportExporter
```

```mermaid
classDiagram
    class PricingService {
        -Map~InsuranceStatus, PricingPolicy~ policies
        +quote(InsuranceStatus status, ServiceItem item, LocalDate date) List~ServiceQuote~
    }
    class PricingPolicy {
        <<interface>>
        +status() InsuranceStatus
        +quote(Money price, int nhifCoveragePct) Quote
    }
    class Quote {
        +Money price
        +Money patientPart
        +Money nhifPart
    }
    class Money {
        +long cents
        +plus(Money m) Money
        +percent(int pct) Money
    }
    class InsuredPricing
    class UninsuredPricing
    class ExemptPricing

    PricingService --> PricingPolicy
    PricingPolicy <|.. InsuredPricing
    PricingPolicy <|.. UninsuredPricing
    PricingPolicy <|.. ExemptPricing
    PricingPolicy ..> Quote : creates
    Quote --> Money
```

## 9. Ключови решения

### Записване на час без застъпване

Двама пациенти могат да изберат един и същ час едновременно. Ако проверката е само „има ли вече
час?“ и после „запиши“, двете заявки могат да минат проверката преди която и да е от тях да запише.
Затова записването е в една транзакция, която първо заключва реда на лекаря: втората заявка чака,
вижда записания час и получава отказ. Уникалното ограничение в базата е втората защита. Проверката
само в интерфейса е отхвърлена, защото REST API или втори таб я заобикалят.

```mermaid
sequenceDiagram
    actor Patient as Пациент
    participant Controller as PatientAppointmentPageController
    participant Service as AppointmentService и BookingRules
    participant Repo as StaffRepository / AppointmentRepository

    Patient->>Controller: POST /patient/book
    Note over Controller: проверка на полетата
    Controller->>Service: book(patientId, doctorId, serviceId, start)
    Note over Service: @Transactional: една транзакция
    Service->>Repo: заключи реда на лекаря
    Service->>Service: работно време? отпуск?
    Service->>Repo: има ли застъпване?
    alt часът е свободен
        Service->>Repo: save(Appointment)
        Note over Service: запис в одита и известие
        Service-->>Controller: Appointment
        Controller-->>Patient: "Часът е записан."
    else зает или извън работното време
        Service-->>Controller: DomainRuleViolation
        Controller-->>Patient: съобщение с най-близките свободни часове
    end
```

### ЕГН: криптиране и търсене

ЕГН се пази криптирано с AES-GCM (`AesEgnVault`, зад интерфейса `PersonalNumberVault`), а в интерфейса се показва маскирано
(`******1234`). Криптираното ЕГН не може да се търси, затова до него се пази HMAC на ЕГН-то и
търсенето е по него. Обикновен хеш е отхвърлен: ЕГН-тата са малко на брой и обикновен хеш може
да се разбие с проба на всички. Двата ключа се извеждат от `CLINIC_CRYPTO_KEY`, която е
променлива на средата и не е в Git.

### Без външни услуги

Напомнянията и известията са в системата (при вход и в списък „Известия“) зад интерфейс
`Notifier`. Ако по-късно се добави имейл, това е нов клас, без промяна в сервизите.

## 10. Тестове

| Вид | С какво | Примери |
|-----|---------|---------|
| Модулни | JUnit 5, AssertJ, Mockito | Проверка на ЕГН (грешна цифра, невъзможна дата, трите века); цени по стратегии; преходи на часа; кога може да се запише и отмени час; свободни часове; кой има достъп до прегледа; предупреждения в рецепта; период на отчет; документи; прикачени файлове. Без база. |
| Работен процес | `@SpringBootTest` с H2 | Двойно записване се отказва; отменен час се освобождава; преместен час известява чакащите; напомняне се праща само веднъж; пакет се таксува по услуги; цял преглед с фактура, сторно и проверка на документ; отчети. |
| Уеб | MockMvc | Пациент не може да отвори `/doctor/**`, нито чужда рецепта или час; търсене по ЕГН; акаунтът се заключва след 3 грешни пароли; нарушено правило дава съобщение, а не страница с грешка. |
| Архитектура | ArchUnit | Контролер не ползва хранилище и не взима бизнес решения; `domain` не зависи от външните слоеве; `service` не познава `web`; няма кръгови зависимости. |

Името на всеки тест казва какво проверява, например
`doubleBookingTheSameSlotIsRefused`. Всички тестове се пускат с `./mvnw test`,
а `./mvnw verify` прави и отчет за покритието с JaCoCo.

## 11. План по фази

| Фаза | Състояние | Какво се прави |
|------|-----------|----------------|
| Plan | готова | Идеята, E/R моделът и този документ. |
| Code | **текуща** | Бизнес логиката и базата, слой по слой: domain, цени, хранилища, сервизи, инфраструктура, сигурност, уеб. Кодът е написан и се преглежда. |
| Build | започната | Готов е [Dockerfile](Dockerfile) за приложението. Предстоят PostgreSQL в отделен контейнер и `docker-compose` с мрежа и том. |
| Test | започната | Тестовете се пишат заедно с кода (раздел 10). Предстои проверка срещу PostgreSQL. |
| Release | започната | [GitHub Actions](.github/workflows/build.yml) пуска компилацията и тестовете на Linux и Windows и сглобява Docker образ при всяко качване. Предстоят качване на образа в регистър и пускане в локален Kubernetes. |

В Git: редовни commit-и с ясни съобщения; без компилирани файлове, IDE файлове, база данни и
пароли в хранилището.

## Стартиране

**Най-лесно:** двоен клик върху един файл. Той сглобява проекта, ако трябва, пуска го с примерните акаунти и отваря
браузъра. Нужна е само Java 21 или по-нова.

| Система | Файл |
|---|---|
| Windows | [start.bat](start.bat) |
| Mac | [start.command](start.command) |
| Linux | `./start.command` в терминала |

Паролата на `admin` тогава е `demo-admin-2026`. Данните са в `data/demo.mv.db`, а ключът за ЕГН-тата се създава сам в
`data/demo.key`; и двете не се качват в Git.

**Ръчно:** нужни са Java 21 (проектът е компилиран с JDK 25 и цел 21) и интернет при първото изтегляне на зависимостите.

```bash
export CLINIC_CRYPTO_KEY='дълга-тайна-фраза'   # задължително: шифрова ЕГН-тата
export CLINIC_ADMIN_PASSWORD='поне-8-символа'  # по желание; иначе се генерира и се показва веднъж в лога
./mvnw clean package
java -jar target/clinic-1.0.0.jar              # http://localhost:8080
java -jar target/clinic-1.0.0.jar --spring.profiles.active=demo   # с примерни служители и пациент
./mvnw test                                    # всички тестове
```

На Windows (в `cmd`) същото е:

```bat
set CLINIC_CRYPTO_KEY=дълга-тайна-фраза
set CLINIC_ADMIN_PASSWORD=поне-8-символа
mvnw.cmd clean package
java -jar target\clinic-1.0.0.jar
```

Без `CLINIC_CRYPTO_KEY` приложението не стартира (това е умишлено). Базата е файл в `./data/`, а качените файлове са в `./uploads/`; и двете не се качват в Git.

С Docker не трябва инсталирана Java. Данните остават в двата тома и след спиране:

```bash
docker build -t clinic .
docker run --rm -p 8080:8080 -e CLINIC_CRYPTO_KEY -e CLINIC_ADMIN_PASSWORD \
  -v clinic-data:/app/data -v clinic-uploads:/app/uploads clinic
```

За примерните акаунти добави `-e SPRING_PROFILES_ACTIVE=demo` преди името на образа.

Примерни акаунти (само с профил `demo`; паролите са само за локално пробване):

| Потребител | Роля | Парола |
|---|---|---|
| `doctor1` | лекар | `demo-doctor-2026` |
| `nurse1` | медицинска сестра | `demo-nurse-2026` |
| `reception1` | рецепция | `demo-reception-2026` |
| `cashier1` | каса | `demo-cashier-2026` |
| `patient1` | пациент (ЕГН 8001010008) | `demo-patient-2026` |
| `admin` | администратор | от `CLINIC_ADMIN_PASSWORD` или от лога при първо стартиране |

### Проверено

- `./mvnw test`: 151 теста, всички минават. GitHub ги пуска на Linux и на Windows.
- Файловете за стартиране: GitHub пуска `start.command` на Linux и `start.bat` на Windows от чисто копие.
- Обиколка с истински браузър с всички роли: записване, пренасрочване и отмяна на час, преглед, рецепта, болничен, изследване, фактура и сторно, администрация, отчети; на компютър и на ширина на телефон.
- Миграцията V3 върху копие на база от предишната версия: минава без грешка и приложението стартира.
- Docker образът: вход, отчети в Excel и PDF, данните остават след рестарт.

### Какво няма

- Забравена парола се сменя само от администратора; няма възстановяване по имейл, защото системата не праща имейли.
- Дублирани картони не се сливат (ЕГН-то е уникално, така че втори картон със същото ЕГН не може да се създаде).
