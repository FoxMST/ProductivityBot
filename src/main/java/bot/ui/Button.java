package bot.ui;

import bot.model.ButtonAction;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Набор готовых ответов бота с inline-кнопками.
 */
public class Button {

    /**
     * Создает набор ответов.
     */
    public Button() {
    }

    /**
     * Ответ с кнопкой отмены.
     *
     * @param text текст сообщения
     * @return ответ с кнопкой отмены
     */
    public BotResponse cancel(String text) {

        return new BotResponse(text, rows(row(button(ButtonAction.CANCEL))));
    }

    /**
     * Ответ с выбором дня.
     *
     * @param text текст сообщения
     * @return ответ с выбором дня
     */
    public BotResponse dayChoice(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.TODAY), button(ButtonAction.TOMORROW)),
                row(button(ButtonAction.CUSTOM_DATE), button(ButtonAction.CANCEL))));
    }

    /**
     * Ответ с подтверждением удаления.
     *
     * @param text текст сообщения
     * @return ответ с подтверждением удаления
     */
    public BotResponse deleteConfirm(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.DELETE_CONFIRM), button(ButtonAction.CANCEL))));
    }

    /**
     * Ответ с выбором поля.
     *
     * @param text текст сообщения
     * @return ответ с выбором поля для редактирования
     */
    public BotResponse editField(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.EDIT_TEXT), button(ButtonAction.EDIT_DATETIME)),
                row(button(ButtonAction.EDIT_DEADLINE), button(ButtonAction.CANCEL))));
    }

    /**
     * Ответ с кнопками Да и Нет.
     *
     * @param text текст сообщения
     * @return ответ с кнопками Да/Нет
     */
    public BotResponse yesNo(String text) {
        return new BotResponse(text, rows(
                row(button(ButtonAction.YES), button(ButtonAction.NO),
                        button(ButtonAction.CANCEL))));
    }

    /**
     * Ответ с кнопкой пометки выполнения.
     *
     * @param text текст сообщения
     * @return ответ с кнопкой пометки выполнения
     */
    public BotResponse markDone(String text) {
        return new BotResponse(text, rows(row(button(ButtonAction.MARK_DONE))));
    }

    /**
     * Определяет действие по идентификатору.
     *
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

    /**
     * Создает кнопку.
     *
     * @param action действие
     * @return кнопка для Telegram
     */
    private ResponseButton button(ButtonAction action) {

        return new ResponseButton(action.label(), action.id());
    }

    /**
     * Собирает ряд кнопок.
     *
     * @param buttons кнопки одного ряда
     * @return ряд кнопок
     */
    private List<ResponseButton> row(ResponseButton... buttons) {

        return Arrays.asList(buttons);
    }

    /**
     * Собирает ряды кнопок.
     *
     * @param rows ряды кнопок
     * @return список рядов
     */
    @SafeVarargs
    private List<List<ResponseButton>> rows(List<ResponseButton>... rows) {

        return Arrays.asList(rows);
    }
}