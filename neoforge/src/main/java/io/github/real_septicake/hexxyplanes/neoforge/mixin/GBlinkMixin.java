package io.github.real_septicake.hexxyplanes.neoforge.mixin;

import at.petrak.hexcasting.api.casting.castables.SpellAction;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.iota.Iota;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.real_septicake.hexxyplanes.PlaneTravel;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "miyucomics.hexical.feature.misc.OpGreaterBlink", remap = false)
abstract class GBlinkMixin {
    @Inject(method = "execute", at = @At("RETURN"))
    private void checkDestination(List<? extends Iota> args, CastingEnvironment env,
        CallbackInfoReturnable<SpellAction.Result> result, @Local(name = "destination") Vec3 destination) {
        if (env.getWorld().dimension().equals(PlaneTravel.WORLD)) {
            env.assertVecInWorld(destination);
        }
    }
}
