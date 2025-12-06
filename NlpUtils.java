import java.util.*;

public class NlpUtils {
    private static final Set<String> STOPWORDS = new HashSet<>(Arrays.asList(
            "a","an","the","is","am","are","was","were","and","or","but",
            "to","of","in","on","for","with","as","by","at","it","this",
            "that","be"
    ));

    public static List<String> tokenize(String text) {
        text = text.toLowerCase();
        text = text.replaceAll("[^a-z0-9]", " ");
        String[] parts = text.split("\\s+");

        List<String> tokens = new ArrayList<>();
        for (String p : parts) {
            if (!p.isEmpty() && !STOPWORDS.contains(p)) {
                tokens.add(p);
            }
        }
        return tokens;
    }
}
