package com.aliabullah.dailygoaltracker.controller;

import com.aliabullah.dailygoaltracker.model.Category;
import com.aliabullah.dailygoaltracker.model.Priority;
import com.aliabullah.dailygoaltracker.model.Task;
import com.aliabullah.dailygoaltracker.repos.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskControllerTest {

    private static final ZoneId PAKISTAN_ZONE = ZoneId.of("Asia/Karachi");

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskController taskController;

    private Task buildTask(String description, Priority priority, Category category, String date, boolean completed) {
        Task task = new Task();
        task.setDescription(description);
        task.setPriority(priority);
        task.setCategory(category);
        task.setTaskDate(date);
        task.setCompleted(completed);
        return task;
    }

    @Test
    void addTask_afterCutoff_returnsForbidden() {
        Task task = buildTask("Study DSA", Priority.HIGH, Category.STUDY, LocalDate.now(PAKISTAN_ZONE).toString(), false);
        LocalTime afterCutoff = LocalTime.of(9, 1);

        try (MockedStatic<LocalTime> mockedTime = mockStatic(LocalTime.class, CALLS_REAL_METHODS)) {
            mockedTime.when(() -> LocalTime.now(PAKISTAN_ZONE)).thenReturn(afterCutoff);

            ResponseEntity<Task> response = taskController.addTask(task);

            assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
            verify(taskRepository, never()).save(any());
        }
    }

    @Test
    void addTask_beforeCutoff_validTask_savesAndReturnsOk() {
        Task task = buildTask("Finish lab", Priority.HIGH, Category.ASSIGNMENT, LocalDate.now(PAKISTAN_ZONE).toString(), false);
        LocalTime beforeCutoff = LocalTime.of(8, 30);
        when(taskRepository.save(task)).thenReturn(task);

        try (MockedStatic<LocalTime> mockedTime = mockStatic(LocalTime.class, CALLS_REAL_METHODS)) {
            mockedTime.when(() -> LocalTime.now(PAKISTAN_ZONE)).thenReturn(beforeCutoff);

            ResponseEntity<Task> response = taskController.addTask(task);

            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertSame(task, response.getBody());
            verify(taskRepository).save(task);
        }
    }

    @Test
    void addTask_missingFields_returnsBadRequest() {
        LocalTime beforeCutoff = LocalTime.of(8, 0);
        Task blankDescription = buildTask("   ", Priority.LOW, Category.PERSONAL, LocalDate.now(PAKISTAN_ZONE).toString(), false);
        Task nullPriority = buildTask("Read paper", null, Category.STUDY, LocalDate.now(PAKISTAN_ZONE).toString(), false);
        Task nullCategory = buildTask("Read paper", Priority.MEDIUM, null, LocalDate.now(PAKISTAN_ZONE).toString(), false);

        try (MockedStatic<LocalTime> mockedTime = mockStatic(LocalTime.class, CALLS_REAL_METHODS)) {
            mockedTime.when(() -> LocalTime.now(PAKISTAN_ZONE)).thenReturn(beforeCutoff);

            assertEquals(HttpStatus.BAD_REQUEST, taskController.addTask(blankDescription).getStatusCode());
            assertEquals(HttpStatus.BAD_REQUEST, taskController.addTask(nullPriority).getStatusCode());
            assertEquals(HttpStatus.BAD_REQUEST, taskController.addTask(nullCategory).getStatusCode());
            verify(taskRepository, never()).save(any());
        }
    }

    @Test
    void updateTask_pastDate_returnsForbidden() {
        String yesterday = LocalDate.now(PAKISTAN_ZONE).minusDays(1).toString();
        Task existing = buildTask("Old task", Priority.LOW, Category.OTHER, yesterday, false);
        Task update = buildTask("Edited", Priority.HIGH, Category.PROJECT, yesterday, true);
        when(taskRepository.findById(1)).thenReturn(Optional.of(existing));

        ResponseEntity<Task> response = taskController.updateTask(1, update);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTask_today_updatesFieldsAndSaves() {
        String today = LocalDate.now(PAKISTAN_ZONE).toString();
        Task existing = buildTask("Draft", Priority.LOW, Category.OTHER, today, false);
        Task update = buildTask("Final", Priority.HIGH, Category.PROJECT, today, true);
        update.setDueDate(today);
        when(taskRepository.findById(2)).thenReturn(Optional.of(existing));
        when(taskRepository.save(existing)).thenReturn(existing);

        ResponseEntity<Task> response = taskController.updateTask(2, update);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Final", existing.getDescription());
        assertEquals(Priority.HIGH, existing.getPriority());
        assertEquals(Category.PROJECT, existing.getCategory());
        assertEquals(today, existing.getDueDate());
        assertTrue(existing.isCompleted());
    }

    @Test
    void completeTask_togglesCompletionState() {
        Task task = buildTask("Quiz prep", Priority.MEDIUM, Category.QUIZ, LocalDate.now(PAKISTAN_ZONE).toString(), false);
        when(taskRepository.findById(5)).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);

        Task toggled = taskController.completeTask(5);
        assertTrue(toggled.isCompleted());

        Task toggledBack = taskController.completeTask(5);
        assertFalse(toggledBack.isCompleted());
    }

    @Test
    void getTask_missingId_throwsNoSuchElementException() {
        when(taskRepository.findById(99)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> taskController.getTask(99));
    }

    @Test
    void getTasksAndGetTasksByDate_delegateToRepository() {
        String date = "2026-08-20";
        List<Task> tasks = List.of(buildTask("Review PR", Priority.MEDIUM, Category.PROJECT, date, true));
        when(taskRepository.findAll()).thenReturn(tasks);
        when(taskRepository.findByTaskDate(date)).thenReturn(tasks);

        assertEquals(tasks, taskController.getTasks());
        assertEquals(tasks, taskController.getTasksByDate(date));
    }

    @Test
    void getStats_calculatesTotalsRateAndStreak() {
        LocalDate today = LocalDate.now(PAKISTAN_ZONE);
        LocalDate yesterday = today.minusDays(1);
        Task t1 = buildTask("Task 1", Priority.HIGH, Category.STUDY, today.toString(), true);
        Task t2 = buildTask("Task 2", Priority.MEDIUM, Category.PROJECT, yesterday.toString(), true);
        Task t3 = buildTask("Task 3", Priority.LOW, Category.PERSONAL, today.minusDays(2).toString(), false);

        when(taskRepository.findAll()).thenReturn(List.of(t1, t2, t3));
        when(taskRepository.findByTaskDate(today.toString())).thenReturn(List.of(t1));
        when(taskRepository.findByTaskDate(yesterday.toString())).thenReturn(List.of(t2));
        when(taskRepository.findByTaskDate(today.minusDays(2).toString())).thenReturn(List.of(t3));

        Map<String, Object> stats = taskController.getStats();

        assertEquals(3, stats.get("total"));
        assertEquals(2, stats.get("completed"));
        assertEquals(1, stats.get("pending"));
        assertEquals(66.67, stats.get("completionRate"));
        assertEquals(2, stats.get("currentStreak"));
    }

    @Test
    void getWall_classifiesPerfectPartialMissedAndNoneDays() {
        LocalDate today = LocalDate.now(PAKISTAN_ZONE);
        when(taskRepository.findByTaskDate(anyString())).thenReturn(List.of());
        when(taskRepository.findByTaskDate(today.toString())).thenReturn(List.of(
                buildTask("Done", Priority.HIGH, Category.STUDY, today.toString(), true)
        ));
        when(taskRepository.findByTaskDate(today.minusDays(1).toString())).thenReturn(List.of(
                buildTask("Done", Priority.HIGH, Category.STUDY, today.minusDays(1).toString(), true),
                buildTask("Open", Priority.LOW, Category.OTHER, today.minusDays(1).toString(), false)
        ));
        when(taskRepository.findByTaskDate(today.minusDays(2).toString())).thenReturn(List.of(
                buildTask("Open", Priority.MEDIUM, Category.ASSIGNMENT, today.minusDays(2).toString(), false)
        ));

        List<Map<String, Object>> wall = taskController.getWall(4);

        assertEquals(4, wall.size());
        assertEquals("NONE", wall.get(0).get("status"));
        assertEquals("MISSED", wall.get(1).get("status"));
        assertEquals("PARTIAL", wall.get(2).get("status"));
        assertEquals("PERFECT", wall.get(3).get("status"));
    }

    @Test
    void deleteTask_deletesAndReturnsNoContent() {
        ResponseEntity<Void> response = taskController.deleteTask(7);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(taskRepository).deleteById(7);
    }
}
