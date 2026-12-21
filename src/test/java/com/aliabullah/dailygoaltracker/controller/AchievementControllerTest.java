package com.aliabullah.dailygoaltracker.controller;

import com.aliabullah.dailygoaltracker.model.Achievement;
import com.aliabullah.dailygoaltracker.model.AchievementType;
import com.aliabullah.dailygoaltracker.model.Category;
import com.aliabullah.dailygoaltracker.model.Priority;
import com.aliabullah.dailygoaltracker.model.Task;
import com.aliabullah.dailygoaltracker.repos.AchievementRepository;
import com.aliabullah.dailygoaltracker.repos.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AchievementControllerTest {

    private static final ZoneId PAKISTAN_ZONE = ZoneId.of("Asia/Karachi");

    @Mock
    private AchievementRepository achievementRepository;

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private AchievementController achievementController;

    private Task buildTask(Category category, Priority priority, String date, boolean completed) {
        Task task = new Task();
        task.setCategory(category);
        task.setPriority(priority);
        task.setTaskDate(date);
        task.setCompleted(completed);
        return task;
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAchievements_unlocksEligibleAchievementsAcrossAllTypes() {
        LocalDate today = LocalDate.now(PAKISTAN_ZONE);
        LocalDate yesterday = today.minusDays(1);

        Task studyHighToday = buildTask(Category.STUDY, Priority.HIGH, today.toString(), true);
        Task studyHighYesterday = buildTask(Category.STUDY, Priority.HIGH, yesterday.toString(), true);
        Task incomplete = buildTask(Category.PROJECT, Priority.LOW, today.minusDays(2).toString(), false);

        Achievement milestone = new Achievement("Starter", "Complete 2 tasks", AchievementType.MILESTONE, 2);
        Achievement streak = new Achievement("2 Day Streak", "2 days in a row", AchievementType.STREAK, 2);
        Achievement category = new Achievement("Study Champ", "2 study tasks", AchievementType.CATEGORY_MILESTONE, 2, "STUDY", null);
        Achievement priority = new Achievement("High Focus", "2 high priority tasks", AchievementType.PRIORITY_MILESTONE, 2, null, "HIGH");
        Achievement unmet = new Achievement("Century", "Complete 100 tasks", AchievementType.MILESTONE, 100);
        Achievement alreadyUnlocked = new Achievement("Already Done", "Unlocked earlier", AchievementType.MILESTONE, 1);
        alreadyUnlocked.setUnlocked(true);

        List<Achievement> allAchievements = List.of(milestone, streak, category, priority, unmet, alreadyUnlocked);

        when(taskRepository.findAll()).thenReturn(List.of(studyHighToday, studyHighYesterday, incomplete));
        when(taskRepository.findByTaskDate(anyString())).thenReturn(List.of());
        when(taskRepository.findByTaskDate(today.toString())).thenReturn(List.of(studyHighToday));
        when(taskRepository.findByTaskDate(yesterday.toString())).thenReturn(List.of(studyHighYesterday));
        when(achievementRepository.findAll()).thenReturn(allAchievements);

        Map<String, Object> response = achievementController.getAchievements();
        List<Achievement> newlyUnlocked = (List<Achievement>) response.get("newlyUnlocked");

        assertEquals(allAchievements, response.get("achievements"));
        assertEquals(4, newlyUnlocked.size());
        assertTrue(milestone.isUnlocked());
        assertTrue(streak.isUnlocked());
        assertTrue(category.isUnlocked());
        assertTrue(priority.isUnlocked());
        assertEquals(today.toString(), milestone.getUnlockedDate());
        assertFalse(unmet.isUnlocked());
        verify(achievementRepository, times(4)).save(any(Achievement.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAchievements_whenNoThresholdsMet_savesNothing() {
        Achievement milestone = new Achievement("First Steps", "Complete 5 tasks", AchievementType.MILESTONE, 5);
        when(taskRepository.findAll()).thenReturn(List.of());
        when(taskRepository.findByTaskDate(anyString())).thenReturn(List.of());
        when(achievementRepository.findAll()).thenReturn(List.of(milestone));

        Map<String, Object> response = achievementController.getAchievements();
        List<Achievement> newlyUnlocked = (List<Achievement>) response.get("newlyUnlocked");

        assertTrue(newlyUnlocked.isEmpty());
        assertFalse(milestone.isUnlocked());
        verify(achievementRepository, never()).save(any(Achievement.class));
    }
}
