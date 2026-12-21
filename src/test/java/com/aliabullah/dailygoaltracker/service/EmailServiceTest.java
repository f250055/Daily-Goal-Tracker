package com.aliabullah.dailygoaltracker.service;

import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailService emailService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "toEmail", "user@example.com");
    }

    @Test
    void sendSummaryEmail_sendsMimeMessage() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        emailService.sendSummaryEmail("<html><body>Summary</body></html>");

        verify(mailSender).send(mimeMessage);
        assertEquals("Your Daily Goal Summary", mimeMessage.getSubject());
        assertEquals("user@example.com", mimeMessage.getAllRecipients()[0].toString());
    }

    @Test
    void sendSummaryEmail_whenMessagingExceptionThrown_wrapsInRuntimeException() throws Exception {
        MimeMessage failingMessage = mock(MimeMessage.class);
        when(mailSender.createMimeMessage()).thenReturn(failingMessage);
        doThrow(new MessagingException("SMTP failure"))
                .when(failingMessage).setSubject(anyString());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> emailService.sendSummaryEmail("<html></html>"));

        assertTrue(ex.getMessage().contains("Failed to send summary email"));
        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}
