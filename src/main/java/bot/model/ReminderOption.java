package bot.model;

import java.time.Duration;

/**
 * Настройка напоминаний о дедлайнах.
 * Персональная настройка пользователя: применяется ко всем задачам,
 * у которых задан дедлайн.
 */
public enum ReminderOption {

    /**
     * Напоминания отключены.
     */
    OFF("Отключить", null),

    /**
     * Уведомление приходит за час до наступления дедлайна.
     */
    ONE_HOUR("За час", Duration.ofHours(1)),

    /**
     * Уведомление приходит за сутки до наступления дедлайна.
     */
    ONE_DAY("За сутки", Duration.ofDays(1)),

    /**
     * Уведомление приходит за неделю до наступления дедлайна.
     */
    ONE_WEEK("За неделю", Duration.ofDays(7));

    /**
     * Надпись для кнопки.
     */
    private final String label;

    /**
     * Сдвиг уведомления относительно дедлайна; {@code null} для {@link #OFF}.
     */
    private final Duration offset;

    /**
     * @param label  надпись для кнопки
     * @param offset сдвиг от дедлайна (может быть null для {@link #OFF})
     */
    ReminderOption(String label, Duration offset) {
        this.label = label;
        this.offset = offset;
    }

    /**
     * @return надпись для кнопки
     */
    public String label() {
        return label;
    }

    /**
     * @return за сколько до дедлайна приходит напоминание
     *         (null, если напоминания отключены)
     */
    public Duration getOffset() {
        return offset;
    }
}