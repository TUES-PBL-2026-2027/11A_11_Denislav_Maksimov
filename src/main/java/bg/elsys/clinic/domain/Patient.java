package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.List;
import java.util.Objects;

/**
 * A patient. The ЕГН is stored encrypted, and a keyed hash of it is kept for searching.
 */
@Entity
@Table(name = "patient")
public class Patient extends BaseEntity {

    /** The blood types that can be chosen, with the Rh factor. */
    public static final List<String> BLOOD_TYPES = List.of("0+", "0-", "A+", "A-", "B+", "B-", "AB+", "AB-");

    private static final int MAX_PHONE = 20;
    private static final int MAX_EMAIL = 120;
    private static final int MAX_ADDRESS = 200;
    private static final int MAX_EMERGENCY_CONTACT = 120;

    @OneToOne
    @JoinColumn(name = "user_account_id", unique = true)
    private UserAccount userAccount;

    @Column(name = "egn_encrypted", nullable = false, length = 255)
    private String egnEncrypted;

    @Column(name = "egn_hmac", nullable = false, unique = true, length = 64)
    private String egnHmac;

    @Column(nullable = false, length = 60)
    private String firstName;

    @Column(nullable = false, length = 60)
    private String lastName;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(length = 120)
    private String email;

    @Column(length = 200)
    private String address;

    @Column(length = 5)
    private String bloodType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InsuranceStatus insuranceStatus;

    @Column(length = 120)
    private String emergencyContact;

    @ManyToOne
    @JoinColumn(name = "personal_doctor_id")
    private Staff personalDoctor;

    protected Patient() {
    }

    /** The ЕГН must already be encrypted and hashed by the caller; the plain number is never stored. */
    public Patient(String egnEncrypted, String egnHmac, String firstName, String lastName, String phone,
                   InsuranceStatus insuranceStatus) {
        this.egnEncrypted = Texts.required(egnEncrypted, "ЕГН е задължително");
        this.egnHmac = Texts.required(egnHmac, "ЕГН е задължително");
        this.firstName = Texts.required(firstName, "Името е задължително");
        this.lastName = Texts.required(lastName, "Фамилията е задължителна");
        this.phone = Texts.required(phone, "Телефонът е задължителен");
        this.insuranceStatus = Objects.requireNonNull(insuranceStatus, "insuranceStatus");
    }

    public UserAccount getUserAccount() {
        return userAccount;
    }

    public void linkAccount(UserAccount account) {
        this.userAccount = account;
    }

    public String getEgnEncrypted() {
        return egnEncrypted;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String fullName() {
        return firstName + " " + lastName;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getAddress() {
        return address;
    }

    public String getBloodType() {
        return bloodType;
    }

    public InsuranceStatus getInsuranceStatus() {
        return insuranceStatus;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public Staff getPersonalDoctor() {
        return personalDoctor;
    }

    public void updateContact(String phone, String email, String address, String emergencyContact) {
        String newPhone = Texts.required(phone, "Телефонът е задължителен");
        Texts.requireLength(newPhone, MAX_PHONE, "Телефонът");
        Texts.requireLength(email, MAX_EMAIL, "Имейлът");
        Texts.requireLength(address, MAX_ADDRESS, "Адресът");
        Texts.requireLength(emergencyContact, MAX_EMERGENCY_CONTACT, "Контактът при спешност");
        this.phone = newPhone;
        this.email = Texts.optional(email);
        this.address = Texts.optional(address);
        this.emergencyContact = Texts.optional(emergencyContact);
    }

    /** An empty value means that the blood type is not known. */
    public void updateBloodType(String bloodType) {
        String chosen = Texts.optional(bloodType);
        if (chosen != null && !BLOOD_TYPES.contains(chosen)) {
            throw new IllegalArgumentException("Непозната кръвна група: " + chosen);
        }
        this.bloodType = chosen;
    }

    public void updateInsurance(InsuranceStatus insuranceStatus) {
        this.insuranceStatus = Objects.requireNonNull(insuranceStatus, "insuranceStatus");
    }

    /** {@code null} removes the personal doctor. */
    public void assignPersonalDoctor(Staff doctor) {
        this.personalDoctor = doctor;
    }
}
