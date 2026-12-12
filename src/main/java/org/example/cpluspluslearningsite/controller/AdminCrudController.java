package org.example.cpluspluslearningsite.controller;

import lombok.RequiredArgsConstructor;
import org.example.cpluspluslearningsite.entity.*;
import org.example.cpluspluslearningsite.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/admin/manage")
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@RequiredArgsConstructor
public class AdminCrudController {
    private final CourseRepository courses;
    private final TopicRepository topics;
    private final LessonRepository lessons;
    private final ExerciseRepository exercises;
    private final CategoryRepository categories;
    private final CommentRepository comments;
    private final SubmissionRepository submissions;

    @PostMapping("/{type}/save")
    public String save(@PathVariable String type, @RequestParam(required=false) Long id,
            @RequestParam(defaultValue="") String title, @RequestParam(defaultValue="") String description,
            @RequestParam(defaultValue="") String level, @RequestParam(defaultValue="") String name,
            @RequestParam(required=false) Long parentId, @RequestParam(defaultValue="1") int orderIndex,
            @RequestParam(defaultValue="EASY") String difficulty,
            @RequestParam(defaultValue="") String starterCode, RedirectAttributes redirect) {
        try {
            if (orderIndex < 1 || orderIndex > 10000) throw new IllegalArgumentException("Порядок должен быть от 1 до 10000.");
            switch(type) {
                case "courses" -> {
                    check(title,150,"Название"); check(description,20000,"Описание");check(level,30,"Уровень");
                    Course c = id == null ? new Course() : courses.findById(id).orElseThrow();
                    c.setTitle(title.strip());c.setDescription(description.strip());c.setLevel(level.strip());
                    if (c.getCreatedAt()==null)c.setCreatedAt(LocalDateTime.now());courses.save(c);
                }
                case "topics" -> {
                    check(title,100,"Название");check(description,20000,"Описание");check(level,30,"Уровень");
                    Topic t=id==null?new Topic():topics.findById(id).orElseThrow();
                    t.setCourse(courses.findById(required(parentId)).orElseThrow());t.setTitle(title.strip());
                    t.setDescription(description.strip());t.setLevel(level.strip());t.setOrderIndex(orderIndex);topics.save(t);
                }
                case "lessons" -> {
                    check(title,150,"Название");
                    Lesson l=id==null?new Lesson():lessons.findById(id).orElseThrow();
                    l.setTopic(topics.findById(required(parentId)).orElseThrow());l.setTitle(title.strip());
                    l.setOrderIndex(orderIndex);lessons.save(l);
                }
                case "exercises" -> {
                    check(title,150,"Название");check(description,20000,"Описание");
                    if (!java.util.Set.of("EASY","MEDIUM","HARD").contains(difficulty)) throw new IllegalArgumentException("Недопустимая сложность.");
                    if(starterCode.length()>16000)throw new IllegalArgumentException("Слишком длинный шаблон кода.");
                    Exercise e=id==null?new Exercise():exercises.findById(id).orElseThrow();
                    e.setLesson(parentId==null?null:lessons.findById(parentId).orElseThrow());
                    e.setTitle(title.strip());e.setDescription(description.strip());e.setDifficulty(difficulty);
                    e.setStarterCode(starterCode);e.setOrderIndex(orderIndex);exercises.save(e);
                }
                case "categories" -> {
                    check(name,80,"Название");if(description.length()>20000)throw new IllegalArgumentException("Слишком длинное описание.");
                    Category c=id==null?new Category():categories.findById(id).orElseThrow();
                    c.setName(name.strip());c.setDescription(description.strip());categories.save(c);
                }
                default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            redirect.addFlashAttribute("noticeSuccess","Изменения сохранены.");
        } catch (IllegalArgumentException | java.util.NoSuchElementException | org.springframework.dao.DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("noticeError", "Не удалось сохранить: проверьте поля, связи и уникальность значений.");
        }
        return "redirect:/admin?tab="+type;
    }

    @PostMapping("/{type}/{id}/delete")
    public String delete(@PathVariable String type,@PathVariable Long id,RedirectAttributes redirect) {
        try {
            switch(type) {
                case "courses" -> courses.deleteById(id);
                case "topics" -> topics.deleteById(id);
                case "lessons" -> lessons.deleteById(id);
                case "exercises" -> exercises.deleteById(id);
                case "categories" -> categories.deleteById(id);
                case "comments" -> comments.deleteById(id);
                case "submissions" -> submissions.deleteById(id);
                default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            redirect.addFlashAttribute("noticeSuccess","Запись удалена.");
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("noticeError","Удаление невозможно: существуют связанные данные.");
        }
        return "redirect:/admin?tab="+type;
    }
    private Long required(Long id) {if(id==null)throw new IllegalArgumentException("Выберите родительский элемент.");return id;}
    private void check(String value,int max,String field) {
        if(value==null || value.isBlank() || value.strip().length()>max)throw new IllegalArgumentException(field+": неверная длина.");
    }
}
