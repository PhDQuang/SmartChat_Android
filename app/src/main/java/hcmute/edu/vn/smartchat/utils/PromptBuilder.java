package hcmute.edu.vn.smartchat.utils;

import java.util.List;

import hcmute.edu.vn.smartchat.models.Message;

public final class PromptBuilder {
    private PromptBuilder() {
    }

    public static String buildSmartReplyPrompt(List<Message> messages, String currentUserName, String tone) {
        StringBuilder builder = new StringBuilder();
        builder.append("Ban la tro ly sinh ra 3 cau tra loi ngan cho nguoi dung ten ")
                .append(currentUserName)
                .append(". Tone: ")
                .append(tone)
                .append(". Tra ve dung 3 dong, khong danh so.\n");
        appendMessages(builder, messages);
        return builder.toString();
    }

    public static String buildSummaryPrompt(List<Message> messages) {
        StringBuilder builder = new StringBuilder();
        builder.append("Tom tat cuoc tro chuyen sau trong 3-5 cau ngan gon bang tieng Viet.\n");
        appendMessages(builder, messages);
        return builder.toString();
    }

    public static String buildTranslationPrompt(String text, String source, String target) {
        return "Dich tu " + source + " sang " + target + ": " + text;
    }

    public static String buildChatbotPrompt(String message) {
        return "Ban la tro ly ho tro nguoi dung trong ung dung SmartChat. Tra loi ro rang, than thien: " + message;
    }

    private static void appendMessages(StringBuilder builder, List<Message> messages) {
        for (Message message : messages) {
            builder.append(message.getSenderId())
                    .append(": ")
                    .append(Message.TYPE_IMAGE.equals(message.getType()) ? "[image]" : message.getContent())
                    .append("\n");
        }
    }
}
