package com.stargym.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/** Thin wrapper over JavaMail. SMTP credentials come from environment variables, never from code. */
@Service
public class EmailService {
    private final ObjectProvider<JavaMailSender> mailer;
    private final boolean enabled;
    private final String from;

    public EmailService(ObjectProvider<JavaMailSender> mailer,
                        @Value("${app.mail.enabled:false}") boolean enabled,
                        @Value("${app.mail.from:no-reply@stargym.local}") String from) {
        this.mailer = mailer;
        this.enabled = enabled;
        this.from = from;
    }

    /** True only when MAIL_ENABLED=true AND an SMTP host is configured. */
    public boolean isEnabled() { return enabled && mailer.getIfAvailable() != null; }

    public void send(String to, String subject, String body, byte[] pdf, String pdfName) throws Exception {
        JavaMailSender sender = mailer.getIfAvailable();
        if (!enabled || sender == null) throw new IllegalStateException("Email is not configured");
        MimeMessage msg = sender.createMimeMessage();
        MimeMessageHelper h = new MimeMessageHelper(msg, pdf != null, "UTF-8");
        h.setFrom(from);
        h.setTo(to);
        h.setSubject(subject);
        h.setText(body, false);
        if (pdf != null) h.addAttachment(pdfName, new org.springframework.core.io.ByteArrayResource(pdf), "application/pdf");
        sender.send(msg);
    }
}
