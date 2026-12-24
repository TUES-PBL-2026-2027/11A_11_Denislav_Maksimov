package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.UserAccount;

/**
 * Tells a user something. Today the message is kept inside the system; a future e-mail sender
 * would be another implementation of this interface, with no change to the services that call it.
 */
public interface Notifier {

    void notify(UserAccount recipient, String message);
}
