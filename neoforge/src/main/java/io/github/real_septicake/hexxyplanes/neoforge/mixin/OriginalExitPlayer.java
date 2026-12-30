package io.github.real_septicake.hexxyplanes.neoforge.mixin;

import io.github.real_septicake.hexxyplanes.PlaneTravel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class OriginalExitPlayer {
    @Unique private CompoundTag hexxyplanes$components;
    @Unique private CompoundTag hexxyplanes$capabilities;
    @Unique private boolean hexxyplanes$originalExitHandled;

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void hexxyplanes$readOriginalExit(ValueInput input, CallbackInfo callback) {
        hexxyplanes$components = input.read("cardinal_components", CompoundTag.CODEC).orElse(null);
        hexxyplanes$capabilities = input.read("ForgeCaps", CompoundTag.CODEC).orElse(null);
        hexxyplanes$originalExitHandled = input.getBooleanOr("hexxyplanes:original_exit_handled", false);
        if (!hexxyplanes$originalExitHandled && (hexxyplanes$components != null || hexxyplanes$capabilities != null)) {
            hexxyplanes$originalExitHandled = PlaneTravel.restoreOriginalMark((ServerPlayer) (Object) this,
                hexxyplanes$components, hexxyplanes$capabilities);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void hexxyplanes$preserveOriginalExit(ValueOutput output, CallbackInfo callback) {
        if (hexxyplanes$components != null) output.store("cardinal_components", CompoundTag.CODEC, hexxyplanes$components);
        if (hexxyplanes$capabilities != null) output.store("ForgeCaps", CompoundTag.CODEC, hexxyplanes$capabilities);
        if (hexxyplanes$originalExitHandled) output.putBoolean("hexxyplanes:original_exit_handled", true);
    }
}
