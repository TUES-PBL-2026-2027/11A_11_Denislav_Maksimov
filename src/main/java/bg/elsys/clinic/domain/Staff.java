package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * An employee: doctor, nurse, receptionist, cashier or administrator. The role lives on the account.
 */
@Entity
@Table(name = "staff")
public class Staff extends BaseEntity {

    @OneToOne(optional = false)
    @JoinColumn(name = "user_account_id", nullable = false, unique = true)
    private UserAccount userAccount;

    @Column(nullable = false, length = 60)
    private String firstName;

    @Column(nullable = false, length = 60)
    private String lastName;

    @Column(length = 120)
    private String specialty;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(length = 120)
    private String email;

    @Column(nullable = false)
    private boolean active = true;

    protected Staff() {
    }

    public Staff(UserAccount userAccount, String firstName, String lastName, String specialty,
                 String phone, String email) {
        this.userAccount = userAccount;
        this.firstName = Patient.requireText(firstName, "Името е задължително");
        this.lastName = Patient.requireText(lastName, "Фамилията е задължителна");
        this.specialty = specialty == null || specialty.isBlank() ? null : specialty.trim();
        this.phone = Patient.requireText(phone, "Телефонът е задължителен");
        this.email = email == null || email.isBlank() ? null : email.trim();
    }

    public UserAccount getUserAccount() {
        return userAccount;
    }

    public Role getRole() {
        return userAccount.getRole();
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

    public String getSpecialty() {
        return specialty;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public boolean isActive() {
        return active;
    }

    /** A deactivated employee keeps their history but gets no new appointments. */
    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }
}
