package arisemod.shadow;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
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

	public static EntityType<?> entityType(ShadowType type) {
		return BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(type.id));
	}

	/** Hanya tipe yang terdaftar di ShadowType; varian lain tidak termasuk. */
	public static ShadowType typeOf(Mob mob) {
		for (ShadowType type : ShadowType.values()) {
			if (mob.getType() == entityType(type)) return type;
		}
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
		if (!(entityType(record.type).create(level, EntitySpawnReason.MOB_SUMMONED) instanceof Mob mob)) return null;

		mob.setAttached(Arise.SHADOW_OWNER, owner.toString());
		if (mob instanceof Zombie zombie) zombie.setBaby(record.baby);
		if (mob instanceof Creeper creeper && record.powered) creeper.setAttached(Arise.POWERED, true);

		for (int i = 0; i < SLOTS.length && i < record.equipment.size(); i++) {
			mob.setItemSlot(SLOTS[i], record.equipment.get(i).copy());
		}
		if (mob.getMainHandItem().isEmpty()) {
			if (record.type == ShadowType.SKELETON || record.type == ShadowType.STRAY) {
				mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
			} else if (record.type == ShadowType.WITHER_SKELETON) {
				mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
			}
		}

		AttributeInstance maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth != null) maxHealth.setBaseValue(record.maxHealth);
		AttributeInstance reinforcements = mob.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
		if (reinforcements != null) reinforcements.setBaseValue(0.0);

		mob.setHealth(Math.max(1.0F, Math.min(record.health, record.maxHealth)));
		mob.setPersistenceRequired();
		mob.setCanPickUpLoot(false);
		mob.setCustomName(Component.literal("Shadow " + record.type.label));
		ShadowAi.install(mob, owner, record);
		return mob;
	}

	private ShadowFactory() {
	}
}
