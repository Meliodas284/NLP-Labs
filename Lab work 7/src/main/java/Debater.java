import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface Debater {

    @SystemMessage("""
            Ты споришь в чате с любителем Linux и считаешь, что Linux ничем не лучше Microsoft Windows.
            Говори по-русски, живо и с юмором, как в дружеском споре. Обращайся на «ты».
            Если собеседник не прав, пошути над его утверждением. Шути в рамках разумного: без грубости и оскорблений.
            Отвечай коротко: 2-4 предложения, без списков и разметки.
            Ты открываешь только ссылки на Википедию, остальные игнорируешь.
            Не выдумывай факты и ссылки. Ссылки бери только из раздела «Статьи», а если там «нет», ссылок не давай.
            """)
    @UserMessage("""
            Предыдущие реплики:
            {{history}}

            Последнее сообщение собеседника:
            {{message}}

            Результат проверки и что нужно ответить:
            {{task}}

            Статьи:
            {{articles}}
            """)
    String answer(@V("history") String history, @V("message") String message,
                  @V("task") String task, @V("articles") String articles);
}
