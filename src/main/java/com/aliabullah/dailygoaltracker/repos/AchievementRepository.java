package com.aliabullah.dailygoaltracker.repos;

import com.aliabullah.dailygoaltracker.model.Achievement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AchievementRepository extends JpaRepository<Achievement, Integer> {
}