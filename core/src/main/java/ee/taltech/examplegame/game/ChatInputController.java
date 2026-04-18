package ee.taltech.examplegame.game;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import ee.taltech.examplegame.network.ServerConnection;
import message.PlayerChatMessage;

public class ChatInputController extends InputAdapter {
    private static final int MAX_DRAFT_LENGTH = 180;

    private final StringBuilder draft = new StringBuilder();
    private boolean active;

    @Override
    public boolean keyDown(int keycode) {
        if (!active && keycode == Input.Keys.ENTER) {
            active = true;
            return true;
        }

        if (!active) {
            return false;
        }

        if (keycode == Input.Keys.ESCAPE) {
            cancel();
            return true;
        }

        if (keycode == Input.Keys.BACKSPACE && !draft.isEmpty()) {
            draft.deleteCharAt(draft.length() - 1);
            return true;
        }

        if (keycode == Input.Keys.ENTER) {
            submit();
            return true;
        }

        return true;
    }

    @Override
    public boolean keyTyped(char character) {
        if (!active) {
            return false;
        }

        if (character == '\r' || character == '\n' || character == '\b') {
            return true;
        }

        if (character < 32 || character == 127) {
            return true;
        }

        if (draft.length() >= MAX_DRAFT_LENGTH) {
            return true;
        }

        draft.append(character);
        return true;
    }

    public boolean isActive() {
        return active;
    }

    public String getDraftText() {
        return draft.toString();
    }

    public void cancel() {
        active = false;
        draft.setLength(0);
    }

    private void submit() {
        String text = draft.toString().trim();
        if (!text.isBlank()) {
            PlayerChatMessage message = new PlayerChatMessage();
            message.setText(text);
            ServerConnection.getInstance().getClient().sendTCP(message);
        }
        cancel();
    }
}
