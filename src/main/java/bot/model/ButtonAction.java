package bot.model;

/**
 * Перечень всех возможных действий кнопок в боте.
 */
public enum ButtonAction {
    CANCEL("❌ Отмена"),
    TODAY("📅 Сегодня"),
    TOMORROW("📅 Завтра"),
    CUSTOM_DATE("📅 Ввести дату"),
    DELETE_CONFIRM("🗑 Удалить"),
    EDIT_TEXT("📝 Текст"),
    EDIT_DATETIME("📅 Дату/время"),
    EDIT_DEADLINE("⏰ Дедлайн"),
    PREV_PAGE("◀️"),
    NEXT_PAGE("▶️"),
    PAGE_INFO(""),
    ONLY_DEADLINE("⏳ Только с дедлайном"),
    WEEK("📅 За эту неделю"),
    TWO_WEEKS("📅 На эти 2 недели"),
    MONTH("📅 За месяц"),
    STAT_TODAY("Сегодня"),
    STAT_LAST_7_DAYS("Последние 7 дней"),
    STAT_THIS_MONTH("Этот месяц"),
    STAT_CUSTOM_PERIOD("Выбрать период"),
    RECORD_VOICE("🎙️ Записать голосовое сообщение"),
    YES("Да"),
    NO("Нет"),
    MARK_DONE("🖊️ Пометить выполненные задачи"),
    REMIND_1_HOUR("За час"),
    REMIND_1_DAY("За сутки"),
    REMIND_1_WEEK("За неделю"),
    REMIND_OFF("Отключить");

    private final String label;

    ButtonAction(String label) {
        this.label = label;
    }

    /**
     * @return надпись на кнопке
     */
    public String label() {
        return label;
    }

    /**
     * @return технический идентификатор
     */
    public String id() {
        return name();
    }
}