package com.ecommerce.notification.mail;

/** Sends one plain-text email. An interface so tests use a fake instead of SMTP. */
public interface EmailSender {

    void send(String to, String subject, String body);
}
