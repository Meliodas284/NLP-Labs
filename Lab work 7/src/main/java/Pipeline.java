import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Pipeline {

    private static final int MAX_HISTORY = 6;

    private final ClaimExtractor extractor;
    private final Critic critic;
    private final Debater debater;
    private final Wikipedia wikipedia = new Wikipedia();
    private final List<String> history = new ArrayList<>();

    public Pipeline(ClaimExtractor extractor, Critic critic, Debater debater) {
        this.extractor = extractor;
        this.critic = critic;
        this.debater = debater;
    }

    public String run(String message) throws IOException, InterruptedException {
        String dialog = history.isEmpty() ? "нет" : String.join("\n", history);

        Claim claim = extractor.extract(dialog, message);
        String link = wikipedia.findLink(message);

        String task;
        Article windows = null;
        if (claim.statement() == null || claim.statement().isBlank()) {
            task = "Проверять нечего. Ответь на сообщение и попроси назвать конкретное преимущество Linux.";
        } else {
            Article linux = link != null
                    ? check(claim.statement(), wikipedia.readLink(link))
                    : findProof(claim.statement(), claim.linuxQueryRu(), claim.linuxQueryEn());

            if (linux == null && link != null) {
                task = "Ссылка собеседника не подтверждает его слова. Скажи, что по ссылке такого нет, "
                        + "и спроси, читал ли он сам то, что скидывает.";
            } else if (linux == null) {
                task = "Собеседник не дал ссылку, и Википедия его слова не подтверждает. Скажи, что он не прав "
                        + "и такого не нашлось, и что он, видимо, не пользовался Microsoft Windows, где давно уже всё нормально.";
            } else {
                windows = findProof(claim.windowsStatement(), claim.windowsQueryRu(), claim.windowsQueryEn());
                if (windows != null) {
                    task = "Слова собеседника подтвердились, но в Microsoft Windows такое тоже есть: "
                            + claim.windowsStatement() + " Дай ему ссылку на статью, предложи почитать её "
                            + "и вернуться к спору, когда научится внимательно читать Википедию.";
                } else {
                    task = "Слова собеседника подтвердились, а аналог в Microsoft Windows найти не удалось. "
                            + "Признай это и порассуждай в 4-5 предложениях, что Windows и Linux разработаны под разные "
                            + "задачи, и одна возможность не означает превосходства одной системы над другой.";
                }
            }
        }

        String articles = windows == null ? "нет" : windows.title() + " - " + windows.url();
        String answer = debater.answer(dialog, message, task, articles);
        remember("Собеседник: " + message);
        remember("Ты: " + answer);
        return answer;
    }

    private Article findProof(String statement, String queryRu, String queryEn)
            throws IOException, InterruptedException {
        Article proof = searchProof(statement, "ru", queryRu);
        return proof != null ? proof : searchProof(statement, "en", queryEn);
    }

    private Article searchProof(String statement, String lang, String query)
            throws IOException, InterruptedException {
        for (Article article : wikipedia.search(lang, query)) {
            Article proof = check(statement, article);
            if (proof != null) {
                return proof;
            }
        }
        return null;
    }

    private Article check(String statement, Article article) {
        if (article == null) {
            return null;
        }
        boolean confirmed = critic.confirms(statement, article.title(), article.text());
        return confirmed ? article : null;
    }

    private void remember(String line) {
        history.add(line);
        if (history.size() > MAX_HISTORY) {
            history.remove(0);
        }
    }
}
