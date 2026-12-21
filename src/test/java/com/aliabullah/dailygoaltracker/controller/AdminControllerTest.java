package com.aliabullah.dailygoaltracker.controller;

import com.aliabullah.dailygoaltracker.model.Category;
import com.aliabullah.dailygoaltracker.model.Priority;
import com.aliabullah.dailygoaltracker.model.Task;
import com.aliabullah.dailygoaltracker.repos.TaskRepository;
import com.aliabullah.dailygoaltracker.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    private static final ZoneId PAKISTAN_ZONE = ZoneId.of("Asia/Karachi");

    @Mock
    private EmailService emailService;

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private AdminController adminController;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(adminController, "adminApiKey", "secret-key");
    }

    @Test
    void triggerSummary_withInvalidKey_returnsForbiddenWithoutSendingEmail() {
        ResponseEntity<String> response = adminController.triggerSummary("wrong-key");

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("Forbidden", response.getBody());
        verifyNoInteractions(emailService);
    }

    @Test
    void triggerSummary_withValidKey_andEmptyTasks_sendsNoTasksMessage() {
        String yesterday = LocalDate.now(PAKISTAN_ZONE).minusDays(1).toString();
        when(taskRepository.findByTaskDate(yesterday)).thenReturn(List.of());

        ResponseEntity<String> response = adminController.triggerSummary("secret-key");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Summary sent!", response.getBody());

        ArgumentCaptor<String> htmlCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendSummaryEmail(htmlCaptor.capture());
        String html = htmlCaptor.getValue();
        assertTrue(html.contains("Dated: " + yesterday));
        assertTrue(html.contains("No tasks for this day."));
    }

    @Test
    void generateDailySummary_withMixedTasks_formatsStatusPriorityAndCategory() {
        String yesterday = LocalDate.now(PAKISTAN_ZONE).minusDays(1).toString();
        Task completed = new Task();
        completed.setDescription("Submit lab");
        completed.setPriority(Priority.HIGH);
        completed.setCategory(Category.ASSIGNMENT);
        completed.setCompleted(true);

        Task pending = new Task();
        pending.setDescription("Read chapter 4");
        pending.setPriority(Priority.MEDIUM);
        pending.setCategory(Category.STUDY);
        pending.setCompleted(false);

        when(taskRepository.findByTaskDate(yesterday)).thenReturn(List.of(completed, pending));

        adminController.generateDailySummary();

        ArgumentCaptor<String> htmlCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendSummaryEmail(htmlCaptor.capture());
        String html = htmlCaptor.getValue();
        assertTrue(html.contains("Submit lab"));
        assertTrue(html.contains("Read chapter 4"));
        assertTrue(html.contains("✅"));
        assertTrue(html.contains("❌"));
        assertTrue(html.contains("#D32F2F"));
        assertTrue(html.contains("#FFA000"));
        assertTrue(html.contains("ASSIGNMENT"));
        assertTrue(html.contains("STUDY"));
    }
}
