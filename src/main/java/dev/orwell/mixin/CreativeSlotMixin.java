package dev.orwell.mixin;

import dev.orwell.Orwell;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public class CreativeSlotMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handleSetCreativeModeSlot", at = @At("HEAD"))
    private void orwell$creative(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
        // метод сначала вызывается в сетевом потоке, считаем только серверный
        if (player.server.isSameThread() && player.isCreative() && !packet.itemStack().isEmpty())
            Orwell.item(player, "креатив", packet.itemStack());
    }
}
