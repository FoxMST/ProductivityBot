package bot.logic;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Результат разбора строки с датой и/или временем.
 *
 * @param date дата (может быть null)
 * @param time время (может быть null)
 */
public record ParsedDateTime(LocalDate date, LocalTime time) {

    /**
     * Проверяет, что ничего не распознано.
     *
     * @return true, если не распознано ни даты, ни времени
     */
    public boolean isEmpty() {
        return date == null && time == null;
    }
}
