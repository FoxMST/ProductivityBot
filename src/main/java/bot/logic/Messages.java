package bot.logic;

/**
 * Все текстовые сообщения бота в одном месте.
 */
public final class Messages {

    public static final String START =
            "👋 Привет! Я бот-продуктивность.\n"
                    + "Напиши /help, чтобы увидеть команды.";
    public static final String HELP = """
            📖 Доступные команды:
            /start — начать
            /help — справка
            /add_task — добавить задачу
            /show_tasklist — показать задачи за день
            /edit_task — изменить задачу
            /delete_task — удалить задачу
            /mark_as_done — отметить выполненные на сегодня
            /stat — статистика выполнения задач
            /reminding — настроить напоминания о дедлайнах
            /demo_fill — заполнить демо-задачами
            /reminding — настроить напоминания о дедлайнах
            Во время любой команды можно нажать ❌ Отмена.""";
    public static final String UNKNOWN =
            "Неизвестная команда. Напишите /help, чтобы увидеть список команд.";
    public static final String CANCELLED =
            "Черновик задачи удален. Введите любую команду.";
    public static final String STALE =
            "Это действие уже недоступно. Введите любую команду.";
    public static final String BAD_DATE =
            "❌ Неправильный формат. Введите ДД.ММ.ГГГГ";
    public static final String BAD_TIME =
            "❌ Неправильный формат. Введите ЧЧ:ММ";
    public static final String BAD_DATETIME =
            "❌ Ошибка. Введите дату и/или время (ДД.ММ.ГГГГ ЧЧ:ММ)";
    public static final String NOT_FOUND = "❌ Задача не найдена.";
    public static final String TASK_ADDED = "✅ Задача добавлена.";
    public static final String TASK_UPDATED = "✅ Задача обновлена.";
    public static final String TASK_DELETED = "🗑 Задача удалена.";
    public static final String LIST_HEADER =
            "📋 Задачи на %s. Формат: (Номер) - (Задача) - (ID) - "
                    + "(Время) - (Дедлайн) - (Статус)";
    public static final String DEADLINE_LIST_HEADER = """
            📋 Задачи с дедлайном на интервале %s-%s в порядке срочности.
            Формат: (Номер) - (Задача) - (ID) - (Дата, время) - (Дедлайн) - (Статус)""";
    public static final String ASK_INTERVAL = """
            Введите интервал в формате ДД.ММ.ГГГГ-ДД.ММ.ГГГГ, чтобы показать \
            задачи с дедлайном за этот период, или выберите диапазон кнопкой:""";
    public static final String BAD_INTERVAL = """
            ❌ Неправильный формат. Введите ДД.ММ.ГГГГ-ДД.ММ.ГГГГ \
            (начало не позже конца) или выберите диапазон кнопкой:""";
    public static final String ASK_DONE = """
            Выберите номер/номера задач в списке, которые необходимо пометить \
            выполненными. Если задач несколько, введите номера через пробел.""";
    public static final String STALE_LIST =
            "❌ Список задач устарел. Откройте его заново.";

    public static final String ASK_DATE = "📅 Введите дату задачи (ДД.ММ.ГГГГ)";
    public static final String ASK_STAT_PERIOD =
            "За какой период показать статистику?";
    public static final String CHOOSE_STAT_PERIOD =
            "Выберите период кнопками или нажмите ❌ Отмена.";
    public static final String ASK_STAT_INTERVAL = """
            Введите интервал в формате ДД.ММ.ГГГГ-ДД.ММ.ГГГГ, \
            чтобы показать статистику за этот период""";
    public static final String BAD_STAT_DATE =
            "❌ Неправильный формат. Введите ДД.ММ.ГГГГ-ДД.ММ.ГГГГ";
    public static final String BAD_STAT_RANGE = """
            ❌ Неправильный формат. Введите ДД.ММ.ГГГГ-ДД.ММ.ГГГГ \
            (начало не позже конца)""";
    public static final String ASK_VOICE = "🎙️ Отправьте голосовое сообщение";
    public static final String VOICE_NOT_EXPECTED = """
            🎙️ Голосовое сообщение принимается при добавлении задачи: \
            введите /add_task и нажмите «Записать голосовое сообщение».""";
    public static final String VOICE_NO_SPEECH = """
            🎙️ Не удалось разобрать речь. \
            Отправьте голосовое сообщение еще раз:""";
    public static final String VOICE_CONFIRM = """
            🗳️ Правильно ли сформулирована задача? Если выберете нет, \
            то я предложу перезаписать аудио:
            “%s”""";

    public static final String ASK_REMINDING =
            "Настройте напоминания о своих задачах.";
    public static final String CHOOSE_REMINDING =
            "Выберите вариант напоминания кнопками или нажмите ❌ Отмена.";
    public static final String REMINDING_HOUR_SET = """
            ✅ Напоминания настроены. Уведомление придет за 1 час \
            до наступления дедлайна задач.""";
    public static final String REMINDING_DAY_SET = """
            ✅ Напоминания настроены. Уведомление придет за 1 сутки \
            до наступления дедлайна задач.""";
    public static final String REMINDING_WEEK_SET = """
            ✅ Напоминания настроены. Уведомление придет за 1 неделю \
            до наступления дедлайна задач.""";
    public static final String REMINDING_OFF = "🔕 Напоминания отключены.";

    private Messages() {
    }
}