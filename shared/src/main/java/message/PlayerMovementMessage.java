package message;
import lombok.Data;
@Data
public class PlayerMovementMessage {
    private boolean up;
    private boolean down;
    private boolean left;
    private boolean right;
}
