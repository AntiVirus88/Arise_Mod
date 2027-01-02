package arisemod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.raid.Raider;

import arisemod.shadow.ShadowRules;

/**
 * Witch vanilla menganggap Raider kawan dan melemparinya potion penyembuh.
 * Bagi Witch bayangan, Raider yang ditarget adalah musuh.
 */
@Mixin(Witch.class)
abstract class WitchMixin {
	@WrapOperation(method = "performRangedAttack", constant = @Constant(classValue = Raider.class))
	private boolean arise$raiderIsEnemy(Object target, Operation<Boolean> original) {
		return !ShadowRules.isShadow((Entity) (Object) this) && original.call(target);
	}
}
