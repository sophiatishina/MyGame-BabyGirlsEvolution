package network;

import com.esotericsoftware.kryo.Kryo;

import message.dto.BossState;
import message.dto.BulletState;
import message.dto.ChatMessageState;
import message.dto.Direction;
import message.dto.EnemyState;
import message.dto.PlayerState;
import message.UseGunMessage;
import message.UseKnifeMessage;
import message.UseVodkaMessage;
import message.dto.MoneyDropState;

import java.util.ArrayList;

public class KryoHelper {

    public static void registerClasses(Kryo kryo) {
        System.out.println("Kryo opened.");
        // all classes that you want to send over the network
        // must be registered here. To make the handling of these classes
        // easier they are all stored in the "messages" package
        kryo.register(message.GameJoinMessage.class);
        kryo.register(message.GamePauseMessage.class);
        kryo.register(message.PlayerChatMessage.class);
        kryo.register(message.PurchaseRequestMessage.class);
        kryo.register(message.PurchaseResultMessage.class);
        kryo.register(message.PlayerMovementMessage.class);
        kryo.register(Direction.class);
        kryo.register(ArrayList.class);
        kryo.register(message.GameStateMessage.class);
        kryo.register(PlayerState.class);
        kryo.register(BulletState.class);
        kryo.register(EnemyState.class);
        kryo.register(ChatMessageState.class);
        kryo.register(message.PlayerShootingMessage.class);
        kryo.register(BossState.class);
        kryo.register(UseKnifeMessage.class);
        kryo.register(MoneyDropState.class);
        kryo.register(UseGunMessage.class);
        kryo.register(UseVodkaMessage.class);
    }
}
