package arisemod.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;

public final class ShadowRecord {
	public static final Codec<ShadowRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(r -> r.id),
			Codec.STRING.fieldOf("type").forGetter(r -> r.type.name()),
			Codec.BOOL.fieldOf("baby").forGetter(r -> r.baby),
			Codec.BOOL.fieldOf("powered").forGetter(r -> r.powered),
			ItemStack.OPTIONAL_CODEC.listOf().fieldOf("equipment").forGetter(r -> r.equipment),
			Codec.FLOAT.fieldOf("health").forGetter(r -> r.health),
			Codec.FLOAT.fieldOf("max_health").forGetter(r -> r.maxHealth),
			Codec.STRING.fieldOf("state").forGetter(r -> r.state.name()),
			Codec.INT.fieldOf("timer").forGetter(r -> r.timer),
			// optional: data dari 1.0.1 belum punya field ini.
			Codec.BOOL.optionalFieldOf("selected", true).forGetter(r -> r.selected)
	).apply(i, (id, type, baby, powered, equipment, health, maxHealth, state, timer, selected) -> {
		ShadowRecord record = new ShadowRecord(id, ShadowType.byName(type), baby, powered, equipment, maxHealth);
		record.health = health;
		record.state = ShadowState.byName(state);
		record.timer = timer;
		record.selected = selected;
		return record;
	}));

	public final UUID id;
	public final ShadowType type;
	public final boolean baby;
	public final boolean powered;
	/** Urutan mengikuti EquipmentSlot yang dipakai ShadowFactory.SLOTS. */
	public final List<ItemStack> equipment;
	public final float maxHealth;
	public float health;
	public ShadowState state = ShadowState.STORED;
	/** Sisa tick untuk RECOVERING atau AWAKENING. */
	public int timer;
	/** Ikut dipanggil saat tombol summon ditekan. */
	public boolean selected = true;

	public ShadowRecord(UUID id, ShadowType type, boolean baby, boolean powered, List<ItemStack> equipment, float maxHealth) {
		this.id = id;
		this.type = type;
		this.baby = baby;
		this.powered = powered;
		this.equipment = new ArrayList<>(equipment);
		this.maxHealth = maxHealth;
		this.health = maxHealth;
	}
}
