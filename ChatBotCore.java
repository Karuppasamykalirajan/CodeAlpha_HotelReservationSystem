import java.util.*;

public class ChatbotCore {

    private final List<FaqEntry> faqs = new ArrayList<>();

    public ChatbotCore() {
        loadFaqs();
    }

    private void loadFaqs() {
        faqs.add(new FaqEntry("What is your name?", "I am NeoBot, your Java chatbot."));
        faqs.add(new FaqEntry("What is artificial intelligence?", "AI means machines that think or act like humans."));
        faqs.add(new FaqEntry("What is machine learning?", "ML means computers learn patterns from data."));
        faqs.add(new FaqEntry("How are you?", "I am doing great! How can I help you?"));
    }

    public String getResponse(String userInput) {
        String lower = userInput.toLowerCase();

        if (lower.contains("hello") || lower.contains("hi"))
            return "Hello! How can I help you today?";

        if (lower.contains("thank"))
            return "You're welcome!";

        List<String> userTokens = NlpUtils.tokenize(userInput);
        Set<String> userSet = new HashSet<>(userTokens);

        FaqEntry best = null;
        double bestScore = 0;

        for (FaqEntry faq : faqs)
            if (similarity(userSet, faq.keywords) > bestScore) {
                bestScore = similarity(userSet, faq.keywords);
                best = faq;
            }

        return (bestScore >= 0.2)
                ? best.answer
                : "Sorry, I didn't understand that.";
    }

    private double similarity(Set<String> a, Set<String> b) {
        Set<String> inter = new HashSet<>(a);
        inter.retainAll(b);

        Set<String> uni = new HashSet<>(a);
        uni.addAll(b);

        return (double) inter.size() / uni.size();
    }
}
