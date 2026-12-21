package com.aliabullah.dailygoaltracker.service;

import com.aliabullah.dailygoaltracker.model.Achievement;
import com.aliabullah.dailygoaltracker.repos.AchievementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AchievementSeederTest {

    @Mock
    private AchievementRepository achievementRepository;

    @InjectMocks
    private AchievementSeeder achievementSeeder;

    @Test
    void run_whenRepositoryEmpty_seedsAllDefaultAchievements() {
        when(achievementRepository.count()).thenReturn(0L);

        achievementSeeder.run();

        verify(achievementRepository, times(13)).save(any(Achievement.class));
    }

    @Test
    void run_whenRepositoryAlreadySeeded_skipsSeeding() {
        when(achievementRepository.count()).thenReturn(13L);

        achievementSeeder.run();

        verify(achievementRepository, never()).save(any(Achievement.class));
    }
}
