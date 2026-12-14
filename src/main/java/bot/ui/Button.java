package bot.ui;

import bot.model.ButtonAction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Набор готовых ответов бота с inline-кнопками.
 */
public class Button {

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
                row(button(ButtonAction.YES), button(ButtonAction.NO),
                        button(ButtonAction.CANCEL))));
    }

    /**
     * @param text текст сообщения @return ответ с кнопкой пометки выполнения
     */
    public BotResponse markDone(String text) {
        return new BotResponse(text, rows(row(button(ButtonAction.MARK_DONE))));
    }

    /**
     * @param text текст сообщения
     * @return выбор дня для /show_tasklist с фильтром по дедлайну
     */
    public BotResponse showDayChoice(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.TODAY), button(ButtonAction.TOMORROW),
                        button(ButtonAction.CUSTOM_DATE)),
                row(button(ButtonAction.ONLY_DEADLINE),
                        button(ButtonAction.CANCEL))));
    }

    /**
     * @param text текст сообщения @return ответ с выбором интервала
     */
    public BotResponse intervalChoice(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.WEEK), button(ButtonAction.TWO_WEEKS),
                        button(ButtonAction.MONTH)),
                row(button(ButtonAction.CANCEL))));
    }

    /**
     * @param text текст сообщения @return ответ с выбором периода статистики
     */
    public BotResponse statPeriodChoice(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.STAT_TODAY),
                        button(ButtonAction.STAT_LAST_7_DAYS)),
                row(button(ButtonAction.STAT_THIS_MONTH),
                        button(ButtonAction.STAT_CUSTOM_PERIOD),
                        button(ButtonAction.CANCEL))));
    }

    /**
     * @param text текст сообщения
     * @return запрос текста задачи с кнопкой голосового ввода
     */
    public BotResponse textInputWithVoice(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.RECORD_VOICE)),
                row(button(ButtonAction.CANCEL))));
    }

    /**
     * @param text текст сообщения
     * @return варианты настройки напоминаний
     */
    public BotResponse remindChoice(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.REMIND_1_HOUR),
                        button(ButtonAction.REMIND_1_DAY),
                        button(ButtonAction.REMIND_1_WEEK)),
                row(button(ButtonAction.REMIND_OFF),
                        button(ButtonAction.CANCEL))));
    }

    /**
     * @param text   текст страницы списка
     * @param page   текущая страница
     * @param total  всего страниц
     * @param bottom кнопка под списком (может быть null)
     * @return ответ с кнопками списка
     */
    public BotResponse taskList(String text, int page, int total,
                                ButtonAction bottom) {
        List<List<ResponseButton>> keyboard = new ArrayList<>();
        if (total > 1) {
            keyboard.add(row(
                    button(ButtonAction.PREV_PAGE),
                    new ResponseButton(page + "/" + total,
                            ButtonAction.PAGE_INFO.id()),
                    button(ButtonAction.NEXT_PAGE)));
        }
        if (bottom != null) {
            keyboard.add(row(button(bottom)));
        }
        return new BotResponse(text, keyboard);
    }

    /**
     * @param id идентификатор нажатой кнопки
     * @return действие, если идентификатор известен
     */
    public Optional<ButtonAction> fromId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(ButtonAction.valueOf(id));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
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