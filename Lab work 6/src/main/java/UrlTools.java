import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.jsoup.Jsoup;

public class UrlTools {

    private static final int MAX_CHARS = 3000;

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .proxy(ProxySelector.getDefault())
            .build();

    @Tool(name = "fetchURL", value = "Fetches the page by the requested URL and returns its content as a string.")
    public String fetchURL(@P("The address of the page to fetch") String url) {
        System.out.println("[fetchURL] " + url);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0 (nlp-lab6)")
                    .timeout(Duration.ofSeconds(30))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            String contentType = response.headers().firstValue("Content-Type").orElse("");
            System.out.println("[fetchURL] " + response.statusCode() + ", " + contentType);

            if (response.statusCode() != 200) {
                return "Error: the server returned HTTP " + response.statusCode();
            }
            if (isBinary(contentType)) {
                return "This is a binary file (" + contentType + "), it cannot be read as text. "
                        + "Think again carefully.";
            }

            String text = response.body();
            if (contentType.contains("html")) {
                text = Jsoup.parse(text).text();
            }
            return text.length() > MAX_CHARS ? text.substring(0, MAX_CHARS) : text;
        } catch (Exception e) {
            return "Error: the page was not loaded: " + e;
        }
    }

    private boolean isBinary(String contentType) {
        String type = contentType.split(";")[0].trim().toLowerCase();
        boolean isText = type.isEmpty() || type.startsWith("text/")
                || type.endsWith("json") || type.endsWith("xml") || type.endsWith("javascript");
        return !isText;
    }
}
