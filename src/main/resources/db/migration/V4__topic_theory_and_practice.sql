-- V4: наполнение страницы темы — теория, примеры кода и практические задания.
-- Миграция additive: ничего не удаляет и не меняет уже существующие данные.

-- =====================================================================
-- 1. Дополнительные пояснения (TEXT) к урокам темы «Основы C++»
-- =====================================================================
INSERT INTO lesson_contents (lesson_id, content_type, body, order_index)
SELECT l.id, 'TEXT',
'Каждая программа на C++ начинается с функции main() — это точка входа, с которой запускается приложение. Директива #include <iostream> подключает библиотеку ввода-вывода, чтобы можно было использовать std::cout. Оператор << отправляет данные в поток вывода, std::endl переводит строку и сбрасывает буфер, а return 0; сообщает операционной системе об успешном завершении программы.',
       3
FROM lessons l
WHERE l.title = 'Привет, Мир!'
  AND NOT EXISTS (
    SELECT 1 FROM lesson_contents c
    WHERE c.lesson_id = l.id AND c.content_type = 'TEXT' AND c.order_index = 3
  );

INSERT INTO lesson_contents (lesson_id, content_type, body, order_index)
SELECT l.id, 'TEXT',
'Переменная — это именованная область памяти, в которой хранится значение определённого типа. int хранит целые числа, double — числа с плавающей точкой, char — один символ, bool — true или false, а std::string — строку. При объявлении переменной можно сразу присвоить значение: int age = 20;. Тип определяет, какие операции допустимы и сколько памяти занимает переменная.',
       3
FROM lessons l
WHERE l.title = 'Переменные и типы данных'
  AND NOT EXISTS (
    SELECT 1 FROM lesson_contents c
    WHERE c.lesson_id = l.id AND c.content_type = 'TEXT' AND c.order_index = 3
  );

-- =====================================================================
-- 2. Примеры кода (CODE) к урокам
-- =====================================================================
INSERT INTO lesson_contents (lesson_id, content_type, body, order_index)
SELECT l.id, 'CODE',
'#include <iostream>

int main() {
    std::cout << "Hello, World!" << std::endl;
    return 0;
}',
       2
FROM lessons l
WHERE l.title = 'Привет, Мир!'
  AND NOT EXISTS (
    SELECT 1 FROM lesson_contents c
    WHERE c.lesson_id = l.id AND c.content_type = 'CODE'
  );

INSERT INTO lesson_contents (lesson_id, content_type, body, order_index)
SELECT l.id, 'CODE',
'#include <iostream>
#include <string>

int main() {
    int age = 20;
    double height = 1.75;
    std::string name = "Anna";
    bool isStudent = true;

    std::cout << "Name: " << name << "\n";
    std::cout << "Age: " << age << "\n";
    std::cout << "Height: " << height << "\n";
    std::cout << "Student: " << isStudent << "\n";

    return 0;
}',
       2
FROM lessons l
WHERE l.title = 'Переменные и типы данных'
  AND NOT EXISTS (
    SELECT 1 FROM lesson_contents c
    WHERE c.lesson_id = l.id AND c.content_type = 'CODE'
  );

-- =====================================================================
-- 3. Третий урок темы «Основы C++» — условия if / else
-- =====================================================================
INSERT INTO lessons (topic_id, title, order_index)
SELECT t.id, 'Условия if / else', 3
FROM topics t
WHERE t.title = 'Основы C++'
  AND NOT EXISTS (
    SELECT 1 FROM lessons l
    WHERE l.topic_id = t.id AND l.title = 'Условия if / else'
  )
ORDER BY t.id
LIMIT 1;

INSERT INTO lesson_contents (lesson_id, content_type, body, order_index)
SELECT l.id, 'TEXT',
'Конструкция if проверяет условие и выполняет блок кода только тогда, когда условие истинно. Ветка else срабатывает во всех остальных случаях. Для сравнения используются операторы ==, !=, >, <, >= и <=, а для объединения условий — логические && (И), || (ИЛИ) и ! (НЕ). Например, условие x > 0 && x < 10 истинно только для чисел от 1 до 9.',
       1
FROM lessons l
WHERE l.title = 'Условия if / else'
  AND NOT EXISTS (
    SELECT 1 FROM lesson_contents c WHERE c.lesson_id = l.id
  );

INSERT INTO lesson_contents (lesson_id, content_type, body, order_index)
SELECT l.id, 'CODE',
'#include <iostream>

int main() {
    int x = 10;

    if (x > 0) {
        std::cout << "positive";
    } else {
        std::cout << "negative";
    }

    return 0;
}',
       2
FROM lessons l
WHERE l.title = 'Условия if / else'
  AND NOT EXISTS (
    SELECT 1 FROM lesson_contents c
    WHERE c.lesson_id = l.id AND c.content_type = 'CODE'
  );

-- Практическое задание к третьему уроку
INSERT INTO exercises (lesson_id, title, description, difficulty, starter_code, order_index)
SELECT l.id,
       'Практика: Условия if / else',
       'Считайте целое число и выведите positive, если оно больше нуля, и negative в противном случае.',
       'EASY',
       '#include <iostream>

int main() {
    int x;
    std::cin >> x;
    // Проверьте число и выведите результат
    return 0;
}',
       1
FROM lessons l
WHERE l.title = 'Условия if / else'
  AND NOT EXISTS (
    SELECT 1 FROM exercises e WHERE e.lesson_id = l.id
  );

INSERT INTO test_cases (exercise_id, input_data, expected_output, is_hidden)
SELECT e.id, '5', 'positive', FALSE
FROM exercises e
WHERE e.title = 'Практика: Условия if / else'
  AND NOT EXISTS (
    SELECT 1 FROM test_cases t WHERE t.exercise_id = e.id
  );
