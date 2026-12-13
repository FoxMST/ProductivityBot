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
            /demo_fill — заполнить демо-задачами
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

    private Messages() {
    }
}