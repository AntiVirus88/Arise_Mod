package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import arisemod.Arise;

/** Hopper dan hopper minecart tidak boleh mengambil loot selama ritualnya berlangsung. */
@Mixin(HopperBlockEntity.class)
abstract class HopperMixin {
	@Inject(method = "addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/entity/item/ItemEntity;)Z",
			at = @At("HEAD"), cancellable = true)
	private static void arise$keepRitualLoot(Container container, ItemEntity item, CallbackInfoReturnable<Boolean> cir) {
		if (item.getAttached(Arise.HELD_LOOT) != null) cir.setReturnValue(false);
	}
}
