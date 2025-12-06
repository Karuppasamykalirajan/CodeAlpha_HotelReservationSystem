import javax.swing.*;
import java.awt.BorderLayout;

public class ChatbotGUI extends JFrame {

    private JTextArea chatArea;
    private JTextField inputField;
    private JButton send;
    private ChatbotCore bot;

    public ChatbotGUI() {
        super("Java Chatbot");
        bot = new ChatbotCore();
        buildUI();
    }

    private void buildUI() {
        setSize(600, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);

        JScrollPane scroll = new JScrollPane(chatArea);
        inputField = new JTextField();
        send = new JButton("Send");

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(inputField, BorderLayout.CENTER);
        bottom.add(send, BorderLayout.EAST);

        add(scroll, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        appendBot("Hello! I am your Java chatbot.");

        send.addActionListener(e -> sendMsg());
        inputField.addActionListener(e -> sendMsg());
    }

    private void sendMsg() {
        String msg = inputField.getText().trim();
        if (msg.isEmpty()) return;

        appendUser(msg);
        appendBot(bot.getResponse(msg));
        inputField.setText("");
    }

    private void appendUser(String msg) {
        chatArea.append("You: " + msg + "\n");
    }

    private void appendBot(String msg) {
        chatArea.append("Bot: " + msg + "\n\n");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChatbotGUI().setVisible(true));
    }
}
