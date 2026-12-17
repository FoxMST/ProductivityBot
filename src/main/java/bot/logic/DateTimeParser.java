package bot.logic;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Разбирает пользовательский ввод с датой и/или временем.
 */
public class DateTimeParser {

    /**
     * Формат даты.
     */
    private final DateTimeFormatter dateFormat;
    /**
     * Формат времени.
     */
    private final DateTimeFormatter timeFormat;

    /**
     * Создает разборщик даты и времени.
     */
    public DateTimeParser() {
        this.dateFormat = DateTimeFormatter.ofPattern("dd.MM.uuuu")
                .withResolverStyle(ResolverStyle.STRICT);
        this.timeFormat = DateTimeFormatter.ofPattern("HH:mm");
    }

    /**
     * Разбирает дату и/или время.
     *
     * @param text ввод пользователя
     * @return распознанные дата и/или время
     * @throws DateTimeParseException если формат неверен
     */
    public ParsedDateTime parse(String text) {
        LocalDate date = null;
        LocalTime time = null;
        String[] parts = text.trim().split("\\s+");
        for (String part : parts) {
            if (part.contains(".")) {
                date = LocalDate.parse(part, dateFormat);
            } else if (part.contains(":")) {
                time = LocalTime.parse(part, timeFormat);
            }
        }
        return new ParsedDateTime(date, time);
    }

    /**
     * Разбирает дату.
     *
     * @param text ввод пользователя
     * @return дата
     * @throws DateTimeParseException если формат неверен
     */
    public LocalDate parseDate(String text) {

        return LocalDate.parse(text.trim(), dateFormat);
    }

    /**
     * Разбирает время.
     *
     * @param text ввод пользователя
     * @return время
     * @throws DateTimeParseException если формат неверен
     */
    public LocalTime parseTime(String text) {

        return LocalTime.parse(text.trim(), timeFormat);
    }

    /**
     * Форматирует дату.
     *
     * @param date дата
     * @return дата в формате ДД.ММ.ГГГГ
     */
    public String format(LocalDate date) {

        return dateFormat.format(date);
    }
}