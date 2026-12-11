package com.stargym.security;

import com.stargym.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Emails the code immediately (OTPs are NOT stored in the outbox and NEVER written to logs). */
@Component
public class MailOtpSender implements OtpSender {
    private static final Logger log = LoggerFactory.getLogger(MailOtpSender.class);
    private final EmailService email;

    public MailOtpSender(EmailService email) { this.email = email; }

    @Override
    public void send(String to, String code) throws Exception {
        if (!email.isEnabled()) {
            log.warn("Email is not configured, so the sign-in code could not be sent to {}. Set MAIL_ENABLED=true and SMTP_* "
                    + "(or run the dev profile, which returns the code on screen).", to);
            return;
        }
        email.send(to, "Your StarGym verification code",
                "Your StarGym verification code is " + code + ".\n\nIt is valid for 5 minutes. "
                        + "If you did not ask for it, ignore this email. Never share this code with anyone.", null, null);
    }
}
