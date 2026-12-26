import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface Critic {

    @UserMessage("""
            Ты критик. Определи, подтверждает ли статья Википедии утверждение.

            Утверждение: {{statement}}

            Статья «{{title}}»:
            {{text}}

            Отвечай true, если статья подтверждает суть утверждения, пусть и другими словами. К мелочам не придирайся.
            Если статья на другую тему, опровергает его или этого в ней нет, отвечай false.
            Опирайся только на текст статьи, а не на свои знания.
            """)
    boolean confirms(@V("statement") String statement, @V("title") String title, @V("text") String text);
}
