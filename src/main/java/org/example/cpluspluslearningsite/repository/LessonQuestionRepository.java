package org.example.cpluspluslearningsite.repository;

import org.example.cpluspluslearningsite.entity.LessonQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonQuestionRepository extends JpaRepository<LessonQuestion, Long> {
}
