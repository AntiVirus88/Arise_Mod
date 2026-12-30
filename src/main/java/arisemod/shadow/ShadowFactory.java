package arisemod.shadow;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import arisemod.Arise;
import arisemod.data.ShadowRecord;
import arisemod.data.ShadowType;

/** Konversi antara mob vanilla dan ShadowRecord. */
public final class ShadowFactory {
	private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET,
			EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
	};

	/** Hanya tipe persis; husk, drowned, stray dan varian lain tidak termasuk. */
	public static ShadowType typeOf(Mob mob) {
		EntityType<?> type = mob.getType();
		if (type == EntityTypes.ZOMBIE) return ShadowType.ZOMBIE;
		if (type == EntityTypes.SKELETON) return ShadowType.SKELETON;
		if (type == EntityTypes.CREEPER) return ShadowType.CREEPER;
		return null;
	}

	public static ShadowRecord snapshot(Mob mob) {
		List<ItemStack> equipment = new ArrayList<>();
		for (EquipmentSlot slot : SLOTS) {
			equipment.add(mob.getItemBySlot(slot).copy());
		}
		boolean baby = mob instanceof Zombie zombie && zombie.isBaby();
		boolean powered = mob instanceof Creeper creeper && creeper.isPowered();
		return new ShadowRecord(UUID.randomUUID(), typeOf(mob), baby, powered, equipment, mob.getMaxHealth());
	}

	public static Mob create(ServerLevel level, ShadowRecord record, UUID owner) {
		Mob mob = switch (record.type) {
			case ZOMBIE -> EntityTypes.ZOMBIE.create(level, EntitySpawnReason.MOB_SUMMONED);
			case SKELETON -> EntityTypes.SKELETON.create(level, EntitySpawnReason.MOB_SUMMONED);
			case CREEPER -> EntityTypes.CREEPER.create(level, EntitySpawnReason.MOB_SUMMONED);
		};
		if (mob == null) return null;

		mob.setAttached(Arise.SHADOW_OWNER, owner.toString());
		if (mob instanceof Zombie zombie) zombie.setBaby(record.baby);
		if (mob instanceof Creeper creeper && record.powered) creeper.setAttached(Arise.POWERED, true);

		for (int i = 0; i < SLOTS.length && i < record.equipment.size(); i++) {
			mob.setItemSlot(SLOTS[i], record.equipment.get(i).copy());
		}
		if (record.type == ShadowType.SKELETON && mob.getMainHandItem().isEmpty()) {
			mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
		}

		AttributeInstance maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth != null) maxHealth.setBaseValue(record.maxHealth);
		AttributeInstance reinforcements = mob.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
		if (reinforcements != null) reinforcements.setBaseValue(0.0);

		mob.setHealth(Math.max(1.0F, Math.min(record.health, record.maxHealth)));
		mob.setPersistenceRequired();
		mob.setCanPickUpLoot(false);
		mob.setCustomName(Component.literal("Shadow " + record.type.label));
		ShadowAi.install(mob, owner);
		return mob;
	}

	private ShadowFactory() {
	}
}
