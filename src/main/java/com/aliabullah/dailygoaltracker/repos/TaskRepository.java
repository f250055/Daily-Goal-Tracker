package com.aliabullah.dailygoaltracker.repos;

import com.aliabullah.dailygoaltracker.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Integer> {

    List<Task> findByTaskDate(String date);

}
