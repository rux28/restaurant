package ro.upt.ssd.restaurant.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import ro.upt.ssd.restaurant.service.EmailService;

// Sends reservation emails only after the booking is saved (transaction committed),
// so nobody gets a confirmation for a booking that was rolled back.
@Component
public class ReservationEmailListener {
    public record ReservationEmail(String to, String subject, String body) {
    }

    @Autowired
    private EmailService emailService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onReservationEmail(ReservationEmail email) {
        emailService.send(email.to(), email.subject(), email.body());
    }
}
