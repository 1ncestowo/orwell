package dev.orwell.mixin;

import dev.orwell.Orwell;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "mezz.jei.common.util.ServerCommandUtil", remap = false)
public class JeiGiveMixin {
    @Inject(method = "executeGive", at = @At("HEAD"), require = 0, remap = false)
    private static void orwell$give(@Coerce Object context, ItemStack stack, @Coerce Object mode, CallbackInfo ci) {
        orwell$report(context, stack);
    }

    @Inject(method = "setHotbarSlot", at = @At("HEAD"), require = 0, remap = false)
    private static void orwell$hotbar(@Coerce Object context, ItemStack stack, int slot, CallbackInfo ci) {
        orwell$report(context, stack);
    }

    @org.spongepowered.asm.mixin.Unique
    private static void orwell$report(Object context, ItemStack stack) {
        try {
            var player = (ServerPlayer) context.getClass().getMethod("player").invoke(context);
            if (!stack.isEmpty()) Orwell.item(player, "JEI (запрос)", stack);
        } catch (ReflectiveOperationException e) {
            System.err.println("[Orwell] не удалось прочитать запрос JEI: " + e);
        }
    }
}
