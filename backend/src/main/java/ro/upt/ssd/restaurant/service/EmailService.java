package ro.upt.ssd.restaurant.service;

public interface EmailService {
    // Never throws: a failed email must not undo the action that triggered it
    void send(String to, String subject, String body);
}
