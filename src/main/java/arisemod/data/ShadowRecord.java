package arisemod.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ShadowRecord {
	public static final Codec<ShadowRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(r -> r.id),
			// Tipe tak dikenal tidak boleh diam-diam menjadi Zombie.
			Codec.STRING.comapFlatMap(ShadowRecord::parseType, ShadowType::name)
					.fieldOf("type").forGetter(r -> r.type),
			Codec.BOOL.fieldOf("baby").forGetter(r -> r.baby),
			Codec.BOOL.fieldOf("powered").forGetter(r -> r.powered),
			// Item tak dikenal membuat entri disimpan mentah oleh AriseData, bukan dikosongkan.
			ItemStack.OPTIONAL_CODEC.listOf().fieldOf("equipment").forGetter(r -> r.equipment),
			Codec.FLOAT.fieldOf("health").forGetter(r -> r.health),
			Codec.FLOAT.fieldOf("max_health").forGetter(r -> r.maxHealth),
			Codec.STRING.fieldOf("state").forGetter(r -> r.state.name()),
			Codec.INT.fieldOf("timer").forGetter(r -> r.timer),
			// optional: data dari 1.0.1 belum punya field ini.
			Codec.BOOL.optionalFieldOf("selected", true).forGetter(r -> r.selected),
			Codec.STRING.optionalFieldOf("mode", "ATTACK").forGetter(r -> r.mode.name()),
			Vec3.CODEC.optionalFieldOf("guard_pos", Vec3.ZERO).forGetter(r -> r.guardPos),
			Codec.STRING.optionalFieldOf("guard_dimension", "").forGetter(r -> r.guardDimension),
			Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("traits", Map.of()).forGetter(r -> r.traits)
	).apply(i, (id, type, baby, powered, equipment, health, maxHealth, state, timer, selected, mode, guardPos, guardDimension, traits) -> {
		ShadowRecord record = new ShadowRecord(id, type, baby, powered, equipment, DataRules.maxHealth(maxHealth));
		record.health = DataRules.health(health, record.maxHealth);
		record.state = ShadowState.byName(state);
		record.timer = Math.max(0, timer);
		record.selected = selected;
		record.mode = ShadowMode.byName(mode);
		record.guardPos = DataRules.finite(guardPos.x, guardPos.y, guardPos.z) ? guardPos : Vec3.ZERO;
		record.guardDimension = guardDimension;
		record.traits.putAll(traits);
		return record;
	}));

	private static DataResult<ShadowType> parseType(String name) {
		ShadowType type = ShadowType.find(name);
		return type != null ? DataResult.success(type) : DataResult.error(() -> "Tipe bayangan tak dikenal: " + name);
	}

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
	public ShadowMode mode = ShadowMode.ATTACK;
	/** Pusat penjagaan untuk mode Guard. */
	public Vec3 guardPos = Vec3.ZERO;
	public String guardDimension = "";
	/** Ciri khas spesies (mis. "sheared"); ciri baru cukup menambah kunci. */
	public final Map<String, String> traits = new HashMap<>();
	/** Tidak disimpan: status pulang ke pos Guard. */
	public boolean returning;
	public double lastPostDistance;
	public int stuckSeconds;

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
