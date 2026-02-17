package com.example.contactform;

import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;

public class SesService {
    private final SesClient sesClient = SesClient.builder().build();
    // Hardcoded emails to bypass environment variable issues
    private final String adminEmail = "nakulydv71@gmail.com";
    private final String sourceEmail = "nakulydv71@gmail.com";

    public void sendAdminNotification(String name, String email, String message, String fileKey) {
        String subject = "New Contact Form Submission from " + name;
        String htmlBody = "<h1>New Submission</h1>"
                + "<p><b>Name:</b> " + name + "</p>"
                + "<p><b>Email:</b> " + email + "</p>"
                + "<p><b>Message:</b></p><p>" + message + "</p>"
                + (fileKey != null ? "<p><b>Attachment Key:</b> " + fileKey + "</p>" : "");

        sendEmail(adminEmail, subject, htmlBody);
    }

    public void sendUserConfirmation(String name, String email) {
        String subject = "Thank you for your submission!";
        String htmlBody = "<h1>Confirmation</h1>"
                + "<p>Hi " + name + ",</p>"
                + "<p>We have received your message and will get back to you shortly.</p>"
                + "<p>Thank you!</p>";

        sendEmail(email, subject, htmlBody);
    }

    private void sendEmail(String toAddress, String subject, String htmlBody) {
        Destination destination = Destination.builder().toAddresses(toAddress).build();
        Content subjectContent = Content.builder().data(subject).build();
        Body body = Body.builder().html(Content.builder().data(htmlBody).build()).build();
        Message message = Message.builder().subject(subjectContent).body(body).build();

        SendEmailRequest request = SendEmailRequest.builder()
                .source(sourceEmail)
                .destination(destination)
                .message(message)
                .build();

        sesClient.sendEmail(request);
    }
}