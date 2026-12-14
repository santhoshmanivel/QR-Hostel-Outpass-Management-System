package com.hostel.outpass.service;

import com.hostel.outpass.util.AppConfig;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Optional SMTP e-mail. Disabled unless mail.enabled=true and SMTP settings are provided.
 * NOTE: this class has NOT been tested against a real SMTP server by the author of this
 * project skeleton; test it with your own SMTP account (see docs/setup_guide.md).
 * In-app notifications always work without it.
 */
public final class EmailService {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "outpass-mail");
        t.setDaemon(true);
        return t;
    });

    private EmailService() {
    }

    public static boolean isEnabled() {
        return AppConfig.getBool("mail.enabled", false) && !AppConfig.get("mail.host", "").isEmpty();
    }

    public static void sendAsync(String to, String subject, String body) {
        if (!isEnabled() || to == null || to.isBlank()) {
            return;
        }
        EXECUTOR.submit(() -> {
            try {
                send(to, subject, body);
            } catch (Exception e) {
                System.err.println("[Email] failed to send to " + to + ": " + e.getMessage());
            }
        });
    }

    static void send(String to, String subject, String body) throws MessagingException {
        final String user = AppConfig.get("mail.user", "");
        final String pass = AppConfig.get("mail.password", "");
        Properties p = new Properties();
        p.put("mail.smtp.host", AppConfig.get("mail.host", ""));
        p.put("mail.smtp.port", AppConfig.get("mail.port", "587"));
        p.put("mail.smtp.starttls.enable", AppConfig.get("mail.starttls", "true"));
        p.put("mail.smtp.connectiontimeout", "8000");
        p.put("mail.smtp.timeout", "8000");
        Session session;
        if (!user.isEmpty()) {
            p.put("mail.smtp.auth", "true");
            session = Session.getInstance(p, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(user, pass);
                }
            });
        } else {
            session = Session.getInstance(p);
        }
        MimeMessage msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(AppConfig.get("mail.from", "outpass@example.com")));
        msg.setRecipient(Message.RecipientType.TO, new InternetAddress(to));
        msg.setSubject(subject, "UTF-8");
        msg.setText(body, "UTF-8");
        Transport.send(msg);
    }

    public static void shutdown() {
        EXECUTOR.shutdown();
        try {
            EXECUTOR.awaitTermination(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
