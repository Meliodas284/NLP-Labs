import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface ClaimExtractor {

    @UserMessage("""
            Пользователь хвалит Linux. Выдели из его последнего сообщения одно главное утверждение, которое можно проверить.

            Предыдущие реплики (нужны, только чтобы понять, о чём речь):
            {{history}}

            Последнее сообщение:
            {{message}}

            Заполни поля:
            statement - утверждение о Linux одним предложением на русском. Не исправляй его, даже если оно ложное.
            Если проверяемого утверждения нет (приветствие, эмоции, «Linux лучше всех»), оставь пустую строку.
            windowsStatement - утверждение, что в Microsoft Windows есть то же самое или прямой аналог. Не подменяй суть:
            если речь об открытом коде Linux, то и здесь пиши об открытом коде Windows, даже если это неправда.
            linuxQueryRu, linuxQueryEn - запрос для поиска в Википедии на русском и на английском: 1-3 ключевых слова.
            windowsQueryRu, windowsQueryEn - такой же запрос, но про аналог в Microsoft Windows.
            Запрос должен приводить к статье о самой технологии: её обычное название, а не имена функций и флагов.
            """)
    Claim extract(@V("history") String history, @V("message") String message);
}
