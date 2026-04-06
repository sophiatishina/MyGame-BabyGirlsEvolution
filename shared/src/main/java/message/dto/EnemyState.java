package message.dto;

import lombok.Data;

@Data
public class EnemyState {
    private int id;
    private float x;
    private float y;
    private int lives;
    private int roomId;
}
