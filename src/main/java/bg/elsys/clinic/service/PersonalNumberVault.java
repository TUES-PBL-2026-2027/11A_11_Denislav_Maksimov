package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Egn;

/**
 * Protects patients' ЕГН. The number is stored encrypted, and a keyed hash is stored beside it so that
 * a patient can be found by ЕГН without decrypting every row.
 */
public interface PersonalNumberVault {

    String encrypt(Egn egn);

    Egn decrypt(String encrypted);

    /** The value stored for searching. The same ЕГН always gives the same value. */
    String searchKey(Egn egn);
}
