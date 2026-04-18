package message.dto;

import lombok.Data;

@Data
public class ChatMessageState {
    private int speakerId;
    private String author;
    private String text;
    private int roomId;
    private boolean bot;
    private long createdAt;
}
