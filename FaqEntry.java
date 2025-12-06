import java.util.*;

public class FaqEntry {
    String question;
    String answer;
    Set<String> keywords;

    public FaqEntry(String question, String answer) {
        this.question = question;
        this.answer = answer;
        this.keywords = new HashSet<>(NlpUtils.tokenize(question));
    }
}
