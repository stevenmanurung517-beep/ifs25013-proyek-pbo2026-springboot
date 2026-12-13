package org.delcom.ifs25013springbootdeliverycost.domain.exception;

/**
 * Checked exception dasar untuk hierarki domain model aplikasi DeliveryCost.
 */
public class DomainException extends Exception {
    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
