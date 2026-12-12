CREATE TABLE lesson_questions (
    lesson_id BIGINT PRIMARY KEY REFERENCES lessons(id) ON DELETE CASCADE,
    prompt TEXT NOT NULL,
    expected_answer TEXT NOT NULL,
    explanation TEXT NOT NULL
);

DO $migration$
DECLARE
    basics_topic_id BIGINT;
BEGIN
    SELECT t.id INTO basics_topic_id
    FROM topics t
    JOIN courses c ON c.id = t.course_id
    WHERE c.title = 'Полный курс C++ с нуля до Pro'
        AND t.title = 'Основы C++'
    ORDER BY t.id
    LIMIT 1;

    IF basics_topic_id IS NULL THEN
        RETURN;
    END IF;

    INSERT INTO lessons (topic_id, title, order_index)
    SELECT basics_topic_id, material.title, material.order_index
    FROM (VALUES
        ('Ввод и вывод', 3),
        ('Условия if и else', 4),
        ('Циклы for и while', 5),
        ('Функции', 6)
    ) AS material(title, order_index)
    WHERE NOT EXISTS (
        SELECT 1 FROM lessons l WHERE l.topic_id = basics_topic_id AND l.title = material.title
    );

    INSERT INTO lesson_contents (lesson_id, content_type, body, order_index)
    SELECT l.id, material.content_type, material.body, material.order_index
    FROM (VALUES
        ('Привет, Мир!', 'TEXT', $text$Выполнение программы начинается с функции main. Фигурные скобки обозначают её тело, а точка с запятой завершает команду.

Заголовок <iostream> даёт доступ к std::cout. Оператор << отправляет текст в поток вывода. Символ '\n' переносит курсор на новую строку.$text$, 10),
        ('Привет, Мир!', 'CODE', $cpp$#include <iostream>

int main() {
    std::cout << "Hello, World!" << '\n';
    return 0;
}$cpp$, 20),
        ('Привет, Мир!', 'NOTE', 'Значение return 0 сообщает системе, что программа завершилась успешно.', 30),
        ('Переменные и типы данных', 'TEXT', $text$Переменная хранит значение под именем. При объявлении укажите тип, имя и начальное значение. Например, int count = 3; создаёт целочисленную переменную count.

Используйте int для целых чисел, double для чисел с дробной частью, char для одного символа и bool для значений true и false.$text$, 10),
        ('Переменные и типы данных', 'CODE', $cpp$#include <iostream>

int main() {
    int items = 5;
    double price = 2.5;
    char grade = 'A';
    bool inStock = items > 0;
    std::cout << items * price << '\n';
    std::cout << grade << ' ' << std::boolalpha << inStock << '\n';
}$cpp$, 20),
        ('Переменные и типы данных', 'NOTE', 'Деление двух целых чисел отбрасывает дробную часть: 7 / 2 даёт 3. Чтобы получить 3.5, один из операндов должен быть дробным, например 7.0 / 2.', 30),
        ('Ввод и вывод', 'TEXT', $text$Поток std::cin читает данные. Оператор >> извлекает очередное значение и сохраняет его в переменную. При чтении целых чисел пробелы и переводы строк разделяют значения.

В примере программа считывает два числа и печатает их разность. Проверьте успешность чтения до вычисления.$text$, 10),
        ('Ввод и вывод', 'CODE', $cpp$#include <iostream>

int main() {
    int a = 0;
    int b = 0;
    if (!(std::cin >> a >> b)) {
        return 1;
    }
    std::cout << a - b << '\n';
}$cpp$, 20),
        ('Ввод и вывод', 'NOTE', 'При решении задач соблюдайте формат вывода. Если просят вывести число, печатайте только число и перевод строки.', 30),
        ('Условия if и else', 'TEXT', $text$Условие в if проверяется перед выполнением блока. Если оно истинно, запускается первый блок. Иначе управление переходит к else. Для нескольких вариантов используйте else if.$text$, 10),
        ('Условия if и else', 'CODE', $cpp$#include <iostream>

int main() {
    int score = 59;

    if (score >= 80) {
        std::cout << "excellent\n";
    } else if (score >= 60) {
        std::cout << "pass\n";
    } else {
        std::cout << "retry\n";
    }
}$cpp$, 20),
        ('Условия if и else', 'NOTE', 'Оператор == сравнивает значения, а = присваивает значение. Порядок проверок тоже важен: число 85 удовлетворяет обоим условиям примера, но срабатывает первая ветвь.', 30),
        ('Циклы for и while', 'TEXT', $text$Цикл for удобен, когда можно задать начальное значение счётчика, условие и шаг. Цикл while повторяет тело, пока условие истинно. Оба проверяют условие перед очередной итерацией.$text$, 10),
        ('Циклы for и while', 'CODE', $cpp$#include <iostream>

int main() {
    int sum = 0;
    for (int i = 1; i <= 4; ++i) {
        sum += i;
    }
    std::cout << sum << '\n';

    int left = 2;
    while (left > 0) {
        std::cout << left << '\n';
        --left;
    }
}$cpp$, 20),
        ('Циклы for и while', 'NOTE', 'В условии i <= 4 число 4 включено. При i < 4 цикл завершится до обработки числа 4.', 30),
        ('Функции', 'TEXT', $text$Функция объединяет команды, которые можно вызывать из разных частей программы. В объявлении указывают тип результата, имя и параметры. Инструкция return завершает текущий вызов и отдаёт результат вызывающему коду.$text$, 10),
        ('Функции', 'CODE', $cpp$#include <iostream>

int square(int value) {
    return value * value;
}

int main() {
    std::cout << square(3) + square(2) << '\n';
}$cpp$, 20),
        ('Функции', 'NOTE', 'Функцию можно определить до main. Если определение находится ниже, объявите её перед первым вызовом, например int square(int value);', 30)
    ) AS material(title, content_type, body, order_index)
    JOIN lessons l ON l.topic_id = basics_topic_id AND l.title = material.title
    WHERE NOT EXISTS (
        SELECT 1 FROM lesson_contents b WHERE b.lesson_id = l.id AND b.order_index = material.order_index
    );

    INSERT INTO lesson_questions (lesson_id, prompt, expected_answer, explanation)
    SELECT l.id, material.prompt, material.expected_answer, material.explanation
    FROM (VALUES
        ('Привет, Мир!', 'Что выведет пример? Введите строку, как она появится на экране.', 'Hello, World!',
            'Кавычки обозначают границы строки в коде. На экране появится только её содержимое.'),
        ('Переменные и типы данных', 'Что появится в первой строке вывода примера? Используйте точку для дробной части.', '12.5',
            'items равно 5, price равно 2.5. Их произведение равно 12.5.'),
        ('Ввод и вывод', 'Какое число напечатает программа, если ввести 9 4?', '5',
            'std::cin читает 9 в a и 4 в b. Выражение a - b равно 5.'),
        ('Условия if и else', 'Какое слово выведет пример при score = 59?', 'retry',
            '59 меньше 80 и 60, поэтому выполняется блок else.'),
        ('Циклы for и while', 'Какое число появится в первой строке вывода?', '10',
            'Цикл for прибавит к sum числа 1, 2, 3 и 4.'),
        ('Функции', 'Какое число напечатает выражение square(3) + square(2)?', '13',
            'Первый вызов вернёт 9, второй — 4. Сумма равна 13.')
    ) AS material(title, prompt, expected_answer, explanation)
    JOIN lessons l ON l.topic_id = basics_topic_id AND l.title = material.title
    ON CONFLICT (lesson_id) DO NOTHING;

    UPDATE exercises e
    SET description = 'Напишите программу, которая выводит Hello, World! и переводит курсор на новую строку.',
        starter_code = $cpp$#include <iostream>

int main() {
    // Выведите приветствие
    return 0;
}$cpp$
    FROM lessons l
    WHERE l.id = e.lesson_id AND l.topic_id = basics_topic_id
        AND l.title = 'Привет, Мир!' AND e.title = 'Практика: Привет, Мир!'
        AND e.description = 'Напишите программу на C++, удовлетворяющую условию урока «Привет, Мир!».';

    UPDATE exercises e
    SET description = 'Создайте целочисленную переменную a со значением 5 и выведите её.',
        starter_code = $cpp$#include <iostream>

int main() {
    // Объявите переменную a и выведите её
    return 0;
}$cpp$
    FROM lessons l
    WHERE l.id = e.lesson_id AND l.topic_id = basics_topic_id
        AND l.title = 'Переменные и типы данных' AND e.title = 'Практика: Переменные и типы данных'
        AND e.description = 'Напишите программу на C++, удовлетворяющую условию урока «Переменные и типы данных».';

    INSERT INTO exercises (lesson_id, title, description, difficulty)
    SELECT l.id, material.title, material.description, 'EASY'
    FROM (VALUES
        ('Ввод и вывод', 'Произведение двух чисел', 'Считайте два целых числа от −100 до 100 и выведите их произведение. Пример: для ввода 3 4 программа должна вывести 12.'),
        ('Условия if и else', 'Знак числа', 'Считайте целое число. Выведите positive, negative или zero в зависимости от его знака. Пример: для ввода -3 программа должна вывести negative.'),
        ('Циклы for и while', 'Сумма от 1 до n', 'Считайте целое число n от 1 до 1000 и найдите сумму чисел от 1 до n включительно с помощью for или while. Пример: для ввода 5 программа должна вывести 15.'),
        ('Функции', 'Большее из двух чисел', 'Напишите функцию maxOfTwo(int a, int b), которая возвращает большее из двух чисел. В main считайте два целых числа и выведите результат вызова. Пример: для ввода 4 9 программа должна вывести 9.')
    ) AS material(lesson_title, title, description)
    JOIN lessons l ON l.topic_id = basics_topic_id AND l.title = material.lesson_title
    WHERE NOT EXISTS (
        SELECT 1 FROM exercises e WHERE e.lesson_id = l.id AND e.title = material.title
    );
END
$migration$;
