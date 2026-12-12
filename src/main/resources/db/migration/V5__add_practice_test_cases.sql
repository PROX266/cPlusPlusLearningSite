WITH examples (lesson_title, exercise_title, input_data, expected_output, is_hidden) AS (
    VALUES
        ('Ввод и вывод', 'Произведение двух чисел', '3 4', '12', false),
        ('Ввод и вывод', 'Произведение двух чисел', '-7 8', '-56', true),
        ('Ввод и вывод', 'Произведение двух чисел', '100 0', '0', true),
        ('Условия if и else', 'Знак числа', '-3', 'negative', false),
        ('Условия if и else', 'Знак числа', '7', 'positive', true),
        ('Условия if и else', 'Знак числа', '0', 'zero', true),
        ('Циклы for и while', 'Сумма от 1 до n', '5', '15', false),
        ('Циклы for и while', 'Сумма от 1 до n', '1', '1', true),
        ('Циклы for и while', 'Сумма от 1 до n', '1000', '500500', true),
        ('Функции', 'Большее из двух чисел', '4 9', '9', false),
        ('Функции', 'Большее из двух чисел', '-2 -15', '-2', true),
        ('Функции', 'Большее из двух чисел', '6 6', '6', true)
)
INSERT INTO test_cases (exercise_id, input_data, expected_output, is_hidden)
SELECT e.id, x.input_data, x.expected_output, x.is_hidden
FROM examples x
JOIN exercises e ON e.title = x.exercise_title
JOIN lessons l ON l.id = e.lesson_id AND l.title = x.lesson_title
JOIN topics t ON t.id = l.topic_id AND t.title = 'Основы C++'
JOIN courses c ON c.id = t.course_id AND c.title = 'Полный курс C++ с нуля до Pro'
WHERE NOT EXISTS (
    SELECT 1 FROM test_cases existing WHERE existing.exercise_id = e.id AND existing.input_data = x.input_data
)
ORDER BY e.id, x.is_hidden, x.input_data;

UPDATE exercises
SET starter_code = $cpp$#include <iostream>

int main() {
    int a, b;
    std::cin >> a >> b;
    // Выведите сумму
    return 0;
}$cpp$
WHERE lesson_id IS NULL
  AND title = 'Сумма двух чисел'
  AND starter_code = $legacy$#include <iostream>\n\nint main() {\n    int a, b;\n    std::cin >> a >> b;\n    // Выведите сумму\n    return 0;\n}$legacy$;
