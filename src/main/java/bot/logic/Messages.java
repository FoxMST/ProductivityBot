package bot.logic;

/**
 * Все текстовые сообщения бота в одном месте.
 */
public final class Messages {

    /**
     * Приветствие.
     */
    public static final String START =
            "👋 Привет! Я бот-продуктивность.\n"
                    + "Напиши /help, чтобы увидеть команды.";
    /**
     * Справка по командам.
     */
    public static final String HELP = """
            📖 Доступные команды:
            /start — начать
            /help — справка
            /add_task — добавить задачу
            /show_tasklist — показать задачи за день
            /edit_task — изменить задачу
            /delete_task — удалить задачу
            /mark_as_done — отметить выполненные
            Во время любой команды можно нажать ❌ Отмена.""";
    /**
     * Ответ на неизвестный ввод.
     */
    public static final String UNKNOWN =
            "Неизвестная команда. Напишите /help, чтобы увидеть список команд.";
    /**
     * Сценарий отменен.
     */
    public static final String CANCELLED =
            "Черновик задачи удален. Введите любую команду.";
    /**
     * Нажата устаревшая кнопка.
     */
    public static final String STALE =
            "Это действие уже недоступно. Введите любую команду.";
    /**
     * Неверный формат даты.
     */
    public static final String BAD_DATE =
            "❌ Неправильный формат. Введите ДД.ММ.ГГГГ";
    /**
     * Неверный формат времени.
     */
    public static final String BAD_TIME =
            "❌ Неправильный формат. Введите ЧЧ:ММ";
    /**
     * Неверные дата или время.
     */
    public static final String BAD_DATETIME =
            "❌ Ошибка. Введите дату и/или время (ДД.ММ.ГГГГ ЧЧ:ММ)";
    /**
     * Задача не найдена.
     */
    public static final String NOT_FOUND = "❌ Задача не найдена.";
    /**
     * Задача добавлена.
     */
    public static final String TASK_ADDED = "✅ Задача добавлена.";
    /**
     * Задача обновлена.
     */
    public static final String TASK_UPDATED = "✅ Задача обновлена.";
    /**
     * Задача удалена.
     */
    public static final String TASK_DELETED = "🗑 Задача удалена.";
    /**
     * Заголовок списка задач.
     */
    public static final String LIST_HEADER =
            "📋 Задачи на %s. Формат: (Номер) - (Задача) - (ID) - "
                    + "(Время) - (Дедлайн) - (Статус):";

    /**
     * Запрещает создавать экземпляры.
     */
    private Messages() {
    }
}
