# Архитектура, шаблони и решения

[← Към README](../README.md)

## Технологии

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

## Архитектура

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

## Принципи на проектиране и шаблони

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

## Ключови решения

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

## Тестове

| Вид | С какво | Примери |
|-----|---------|---------|
| Модулни | JUnit 5, AssertJ, Mockito | Проверка на ЕГН (грешна цифра, невъзможна дата, трите века); цени по стратегии; преходи на часа; кога може да се запише и отмени час; свободни часове; кой има достъп до прегледа; предупреждения в рецепта; период на отчет; документи; прикачени файлове. Без база. |
| Работен процес | `@SpringBootTest` с H2 | Двойно записване се отказва; отменен час се освобождава; преместен час известява чакащите; напомняне се праща само веднъж; пакет се таксува по услуги; цял преглед с фактура, сторно и проверка на документ; отчети. |
| Уеб | MockMvc | Пациент не може да отвори `/doctor/**`, нито чужда рецепта или час; търсене по ЕГН; акаунтът се заключва след 3 грешни пароли; нарушено правило дава съобщение, а не страница с грешка. |
| Архитектура | ArchUnit | Контролер не ползва хранилище и не взима бизнес решения; `domain` не зависи от външните слоеве; `service` не познава `web`; няма кръгови зависимости. |

Името на всеки тест казва какво проверява, например
`doubleBookingTheSameSlotIsRefused`. Всички тестове се пускат с `./mvnw test`,
а `./mvnw verify` прави и отчет за покритието с JaCoCo.

### Проверено

- `./mvnw test`: 151 теста, всички минават. GitHub ги пуска на Linux и на Windows.
- Файловете за стартиране: GitHub пуска `start.command` на Linux и `start.bat` на Windows от чисто копие.
- Обиколка с истински браузър с всички роли: записване, пренасрочване и отмяна на час, преглед, рецепта, болничен, изследване, фактура и сторно, администрация, отчети; на компютър и на ширина на телефон.
- Миграцията V3 върху копие на база от предишната версия: минава без грешка и приложението стартира.
- Docker образът: вход, отчети в Excel и PDF, данните остават след рестарт.
