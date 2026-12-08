import java.util.Arrays;
import java.util.List;

/**
 * Набор готовых ответов бота с inline-кнопками.
 */
public class Button {

    /**
     * Создает экземпляр набора ответов.
     */
    public Button() {
    }

    /**
     * @param text текст сообщения @return ответ с кнопкой отмены
     */
    public BotResponse cancel(String text) {
        return new BotResponse(text, rows(row(button(ButtonAction.CANCEL))));
    }

    /**
     * @param text текст сообщения @return ответ с выбором дня
     */
    public BotResponse dayChoice(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.TODAY), button(ButtonAction.TOMORROW)),
                row(button(ButtonAction.CUSTOM_DATE), button(ButtonAction.CANCEL))));
    }

    /**
     * @param text текст сообщения @return ответ с подтверждением удаления
     */
    public BotResponse deleteConfirm(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.DELETE_CONFIRM), button(ButtonAction.CANCEL))));
    }

    /**
     * @param text текст сообщения @return ответ с выбором поля для редактирования
     */
    public BotResponse editField(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.EDIT_TEXT), button(ButtonAction.EDIT_DATETIME)),
                row(button(ButtonAction.EDIT_DEADLINE), button(ButtonAction.CANCEL))));
    }

    /**
     * @param text текст сообщения @return ответ с кнопками Да/Нет
     */
    public BotResponse yesNo(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.YES), button(ButtonAction.NO), button(ButtonAction.CANCEL))));
    }

    /**
     * @param text текст сообщения @return ответ с кнопкой пометки выполнения
     */
    public BotResponse markDone(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.MARK_DONE))));
    }

    /**
     * Создает ответ с выбором дня для /show_tasklist: Сегодня, Завтра,
     * Ввести дату, Только с дедлайном и Отмена.
     *
     * @param text текст сообщения
     * @return ответ с кнопками выбора дня
     */
    public BotResponse showDayChoice(String text) {
        return new BotResponse(text, rows(
                row(
                        button(ButtonAction.TODAY),
                        button(ButtonAction.TOMORROW),
                        button(ButtonAction.CUSTOM_DATE)),
                row(
                        button(ButtonAction.ONLY_DEADLINE),
                        button(ButtonAction.CANCEL))));
    }

    /**
     * Создает ответ с готовыми интервалами дат: неделя, 2 недели, месяц и Отмена.
     *
     * @param text текст сообщения
     * @return ответ с кнопками выбора интервала
     */
    public BotResponse intervalChoice(String text) {
        return new BotResponse(text, rows(
                row(
                        button(ButtonAction.WEEK),
                        button(ButtonAction.TWO_WEEKS),
                        button(ButtonAction.MONTH)),
                row(button(ButtonAction.CANCEL))));
    }

    /**
     * Создает ответ с выбором периода статистики:
     * Сегодня, Последние 7 дней, Этот месяц, Выбрать период и Отмена.
     *
     * @param text текст сообщения
     * @return ответ с кнопками выбора периода
     */
    public BotResponse statPeriodChoice(String text) {
        return new BotResponse(text, rows(
                row(
                        button(ButtonAction.STAT_TODAY),
                        button(ButtonAction.STAT_LAST_7_DAYS)),
                row(
                        button(ButtonAction.STAT_THIS_MONTH),
                        button(ButtonAction.STAT_CUSTOM_PERIOD),
                        button(ButtonAction.CANCEL))));
    }

    /**
     * Создает ответ с запросом текста задачи: кнопка записи голосового
     * сообщения и кнопка отмены.
     *
     * @param text текст сообщения
     * @return ответ с кнопками «Записать голосовое сообщение» и «Отмена»
     */
    public BotResponse textInputWithVoice(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.RECORD_VOICE)),
                row(button(ButtonAction.CANCEL))));
    }

    /**
     * @param id идентификатор из нажатой кнопки @return действие или null
     */
    public ButtonAction fromId(String id) {
        if (id == null) return null;
        try {
            return ButtonAction.valueOf(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private ResponseButton button(ButtonAction action) {
        return new ResponseButton(action.label(), action.id());
    }

    private List<ResponseButton> row(ResponseButton... buttons) {
        return Arrays.asList(buttons);
    }

    @SafeVarargs
    private final List<List<ResponseButton>> rows(List<ResponseButton>... rows) {
        return Arrays.asList(rows);
    }
}