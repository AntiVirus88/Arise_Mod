package arisemod.debug;

import java.util.List;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;

import org.spongepowered.asm.mixin.MixinEnvironment;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;

import arisemod.Arise;
import arisemod.data.AriseData;
import arisemod.data.ShadowRecord;
import arisemod.data.ShadowType;
import arisemod.mixin.MobGoalsAccessor;
import arisemod.shadow.ShadowAi;
import arisemod.shadow.ShadowFactory;
import arisemod.shadow.ai.GoalPolicy;
import arisemod.shadow.ai.VanillaCompat;

/** Hanya untuk CI (variabel ARISE_SELFTEST): audit mixin dan simpan/muat data di Minecraft asli. */
public final class SelfTest {
	private static final String SHADOW = """
			{"id":"00000000-0000-0000-0000-0000000000aa","type":"%s","baby":false,"powered":false,
			 "equipment":[{"id":"minecraft:iron_sword","count":1}],"health":15.0,"max_health":20.0,
			 "state":"ACTIVE","timer":0}""";

	public static boolean enabled() {
		return System.getenv("ARISE_SELFTEST") != null;
	}

	public static void run(MinecraftServer server) {
		MixinEnvironment.getCurrentEnvironment().audit();

		UUID owner = UUID.fromString("00000000-0000-0000-0000-000000000001");
		String known = SHADOW.formatted("ZOMBIE");
		String unknown = SHADOW.formatted("BUKAN_TIPE").replace("0000000000aa", "0000000000bb");
		String ritual = "{\"id\":\"00000000-0000-0000-0000-0000000000cc\",\"owner\":\"" + owner
				+ "\",\"pos\":[0.0,64.0,0.0],\"dimension\":\"minecraft:overworld\",\"attempts_used\":1,\"age\":0,\"shadow\":"
				+ known + "}";
		// Format 1.0.4 (tanpa data_version), dengan duplikat dan tipe tak dikenal.
		String old = "{\"players\":{\"" + owner + "\":[" + known + "," + known + "," + unknown + "]},\"rituals\":[" + ritual + "]}";

		DynamicOps<JsonElement> ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
		AriseData first = AriseData.CODEC.parse(ops, JsonParser.parseString(old)).getOrThrow();
		check(first, owner, "muat");
		JsonElement saved = AriseData.CODEC.encodeStart(ops, first).getOrThrow();
		AriseData second = AriseData.CODEC.parse(ops, saved).getOrThrow();
		check(second, owner, "muat ulang");
		second.shadows(owner).get(0).traits.put("sheared", "true");
		JsonElement withTraits = AriseData.CODEC.encodeStart(ops, second).getOrThrow();
		require("true".equals(AriseData.CODEC.parse(ops, withTraits).getOrThrow().shadows(owner).get(0).traits.get("sheared")),
				"traits harus tersimpan");
		checkSpecies(server, owner);
		require(saved.toString().contains("BUKAN_TIPE"), "entri tak dikenal harus tetap tersimpan");
		Arise.LOGGER.info("ARISE_SELFTEST OK");
	}

	private static void check(AriseData data, UUID owner, String step) {
		require(data.shadows(owner).size() == 1, step + ": duplikat harus dibuang");
		require(data.unknownCount(owner) == 1, step + ": tipe tak dikenal harus disimpan");
		require(data.count(owner) == 2, step + ": jumlah slot");
		require(data.rituals.isEmpty(), step + ": ritual yang bayangannya sudah ada harus ditutup");
		require(data.shadows(owner).get(0).equipment.size() == 1
				&& !data.shadows(owner).get(0).equipment.get(0).isEmpty(), step + ": perlengkapan");
	}

	/** Semua spesies dibuat di server asli: AI terpasang, tanpa goal bentrok atau ganda. */
	private static void checkSpecies(MinecraftServer server, UUID owner) {
		require(GoalPolicy.conflicts("WaterAvoidingRandomStrollGoal") && GoalPolicy.conflicts("EndermanTakeBlockGoal")
				&& !GoalPolicy.conflicts("ZombieAttackGoal") && !GoalPolicy.conflicts("SwellGoal"), "kebijakan goal");
		for (ShadowType type : ShadowType.values()) {
			ShadowRecord record = new ShadowRecord(UUID.randomUUID(), type, false, false, List.of(), 20.0F);
			Mob mob = ShadowFactory.create(server.overworld(), record, owner);
			require(mob != null && ShadowFactory.typeOf(mob) == type, type + ": entity");
			GoalSelector goals = ((MobGoalsAccessor) mob).arise$goalSelector();
			GoalSelector targets = ((MobGoalsAccessor) mob).arise$targetSelector();
			int before = goals.getAvailableGoals().size();
			ShadowAi.install(mob, owner, record);
			List<String> names = goals.getAvailableGoals().stream()
					.map(wrapped -> wrapped.getGoal().getClass().getSimpleName()).toList();
			Arise.LOGGER.info("ARISE goals {}: {}", type, names);
			require(goals.getAvailableGoals().size() == before, type + ": goal ganda");
			require(targets.getAvailableGoals().size() == 1, type + ": target goal");
			require(names.stream().noneMatch(GoalPolicy::conflicts), type + ": goal bentrok " + names);
			require(VanillaCompat.canAttack(goals), type + ": tidak bisa menyerang");
			if ("bow".equals(type.weapon)) {
				require(VanillaCompat.has(goals, RangedBowAttackGoal.class), type + ": goal busur");
			}
		}
	}

	private static void require(boolean ok, String what) {
		if (!ok) throw new IllegalStateException("ARISE_SELFTEST gagal: " + what);
	}

	private SelfTest() {
	}
}
