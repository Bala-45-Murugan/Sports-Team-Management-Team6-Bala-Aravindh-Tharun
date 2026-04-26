package com.sports.manager.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    @Value("${app.mail.admin}")
    private String adminEmail;

    @Value("${app.mail.enabled:true}")
    private boolean enabled;

    public boolean isEnabled() {
        return enabled && mailSender != null;
    }

    public String getAdminEmail() {
        return adminEmail;
    }

    /**
     * Sends an approval email to the admin. Subject contains the request token so the
     * IMAP listener can correlate replies.
     */
    public void sendApprovalRequest(Long requestId, String token, String description) {
        if (!isEnabled()) {
            log.warn("Email disabled - approval email NOT sent for request {}", requestId);
            return;
        }
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, "UTF-8");
            helper.setFrom(from);
            helper.setTo(adminEmail);
            helper.setSubject("[APPROVAL #" + requestId + " token:" + token + "] " + description);
            String body = "A new action requires your approval.\n\n" +
                    "Request ID: " + requestId + "\n" +
                    "Description: " + description + "\n\n" +
                    "Reply to this email with 'Yes' to approve or 'No' to reject.\n" +
                    "(Keep the subject line intact so the system can match your reply.)\n";
            helper.setText(body);
            mailSender.send(msg);
            log.info("Approval email sent for request {}", requestId);
        } catch (MessagingException e) {
            log.error("Failed to send approval email for request {}: {}", requestId, e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error sending approval email", e);
        }
    }

    public void sendNotification(String to, String subject, String body) {
        if (!isEnabled()) return;
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body);
            mailSender.send(msg);
        } catch (Exception e) {
            log.error("Failed to send notification email", e);
        }
    }
}
