package arisemod.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class RitualRecord {
	public static final Codec<RitualRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(r -> r.id),
			UUIDUtil.STRING_CODEC.fieldOf("owner").forGetter(r -> r.owner),
			Vec3.CODEC.fieldOf("pos").forGetter(r -> r.pos),
			Codec.STRING.fieldOf("dimension").forGetter(r -> r.dimension),
			Codec.INT.fieldOf("attempts_used").forGetter(r -> r.attemptsUsed),
			Codec.INT.fieldOf("age").forGetter(r -> r.age),
			ShadowRecord.CODEC.fieldOf("shadow").forGetter(r -> r.shadow),
			// Hanya terisi untuk ritual yang dibuat sebelum 1.0.3; loot baru ada di dunia (HeldLoot).
			ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("drops", List.of()).forGetter(r -> r.drops),
			Codec.STRING.optionalFieldOf("victim", "").forGetter(r -> r.victim)
	).apply(i, (id, owner, pos, dimension, used, age, shadow, drops, victim) -> {
		RitualRecord record = new RitualRecord(id, owner, pos, dimension, shadow, drops);
		record.attemptsUsed = DataRules.attempts(used);
		record.age = Math.max(0, age);
		record.victim = victim;
		return record;
	}));

	public final UUID id;
	public final UUID owner;
	public final Vec3 pos;
	public final String dimension;
	public final ShadowRecord shadow;
	public final List<ItemStack> drops;
	public int attemptsUsed;
	public int age;
	/** UUID mob yang mati; bila ia hidup lagi (rollback crash), ritual dibatalkan. */
	public String victim = "";

	public RitualRecord(UUID id, UUID owner, Vec3 pos, String dimension, ShadowRecord shadow, List<ItemStack> drops) {
		this.id = id;
		this.owner = owner;
		this.pos = pos;
		this.dimension = dimension;
		this.shadow = shadow;
		this.drops = new ArrayList<>(drops);
	}
}
