package com.sports.manager.service;

import jakarta.mail.*;
import jakarta.mail.search.FlagTerm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Polls IMAP inbox for admin replies. Subjects sent out are:
 *   [APPROVAL #<id> token:<token>] description
 * The reply is parsed for "yes" or "no" (case-insensitive) and the matching
 * pending request is approved or rejected.
 */
@Service
public class EmailListenerService {

    private static final Logger log = LoggerFactory.getLogger(EmailListenerService.class);
    private static final Pattern SUBJECT_PATTERN =
            Pattern.compile("APPROVAL\\s*#(\\d+)\\s*token:([A-Za-z0-9]+)");
    private static final Pattern YES_PATTERN =
            Pattern.compile("\\b(yes|approve|approved|y)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern NO_PATTERN =
            Pattern.compile("\\b(no|reject|rejected|n)\\b", Pattern.CASE_INSENSITIVE);

    @Value("${app.imap.host}")
    private String host;
    @Value("${app.imap.port:993}")
    private int port;
    @Value("${app.imap.username}")
    private String username;
    @Value("${app.imap.password}")
    private String password;
    @Value("${app.imap.folder:INBOX}")
    private String folderName;
    @Value("${app.mail.enabled:true}")
    private boolean enabled;

    private final ApprovalService approvalService;

    public EmailListenerService(ApprovalService approvalService) {
        this.approvalService = approvalService;
    }

    @Scheduled(fixedDelayString = "${app.imap.poll-interval:30000}")
    public void poll() {
        if (!enabled) return;
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return; // not configured yet
        }
        Store store = null;
        Folder folder = null;
        try {
            Properties props = new Properties();
            props.put("mail.store.protocol", "imaps");
            props.put("mail.imaps.host", host);
            props.put("mail.imaps.port", String.valueOf(port));
            props.put("mail.imaps.ssl.enable", "true");
            Session session = Session.getInstance(props);
            store = session.getStore("imaps");
            store.connect(host, username, password);
            folder = store.getFolder(folderName);
            folder.open(Folder.READ_WRITE);

            Message[] unread = folder.search(new FlagTerm(new Flags(Flags.Flag.SEEN), false));
            for (Message msg : unread) {
                try {
                    processMessage(msg);
                } catch (Exception ex) {
                    log.warn("Failed to process message: {}", ex.getMessage());
                } finally {
                    msg.setFlag(Flags.Flag.SEEN, true);
                }
            }
        } catch (Exception e) {
            log.warn("IMAP poll error: {}", e.getMessage());
        } finally {
            try { if (folder != null && folder.isOpen()) folder.close(false); } catch (Exception ignored) {}
            try { if (store != null) store.close(); } catch (Exception ignored) {}
        }
    }

    private void processMessage(Message msg) throws Exception {
        String subject = msg.getSubject();
        if (subject == null) return;
        Matcher m = SUBJECT_PATTERN.matcher(subject);
        if (!m.find()) return;
        String token = m.group(2);
        String body = extractText(msg);
        boolean yes = YES_PATTERN.matcher(body).find();
        boolean no = NO_PATTERN.matcher(body).find();
        if (yes && !no) {
            approvalService.decideByToken(token, true);
            log.info("Approved request token={}", token);
        } else if (no && !yes) {
            approvalService.decideByToken(token, false);
            log.info("Rejected request token={}", token);
        } else {
            log.info("Unrecognized reply for token={}, leaving as pending", token);
        }
    }

    private String extractText(Part p) throws Exception {
        if (p.isMimeType("text/plain")) {
            return (String) p.getContent();
        }
        if (p.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) p.getContent();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < mp.getCount(); i++) {
                sb.append(extractText(mp.getBodyPart(i))).append('\n');
            }
            return sb.toString();
        }
        if (p.isMimeType("text/html")) {
            String html = (String) p.getContent();
            return html.replaceAll("<[^>]+>", " ");
        }
        return "";
    }
}
