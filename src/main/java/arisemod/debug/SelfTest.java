package arisemod.debug;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;

import org.spongepowered.asm.mixin.MixinEnvironment;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

import arisemod.Arise;
import arisemod.data.AriseData;
import arisemod.data.ShadowRecord;
import arisemod.data.ShadowType;
import arisemod.mixin.MobGoalsAccessor;
import arisemod.shadow.ShadowAi;
import arisemod.shadow.ShadowFactory;
import arisemod.shadow.ShadowRules;
import arisemod.shadow.ai.BrainAdapter;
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
		checkAttackEffects(server, owner);
		checkAlphaTwo(server, owner);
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
			require(names.stream().noneMatch(GoalPolicy::conflicts), type + ": goal bentrok " + names);
			if (BrainAdapter.uses(type)) {
				// Brain: tanpa goal tambahan, dan memory target harus benar-benar terdaftar.
				require(targets.getAvailableGoals().isEmpty(), type + ": target goal");
				Mob victim = target(server.overworld(), "zombie");
				BrainAdapter.aim(mob, victim);
				require(mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == victim,
						type + ": Brain tidak menerima target");
			} else {
				require(targets.getAvailableGoals().size() == 1, type + ": target goal");
				require(VanillaCompat.canAttack(goals), type + ": tidak bisa menyerang");
			}
			require(mob.isAlive() && ShadowRules.isShadow(mob), type + ": kepemilikan");
			if ("bow".equals(type.weapon)) {
				require(VanillaCompat.has(goals, RangedBowAttackGoal.class), type + ": goal busur");
			}
		}
	}

	/** Panah yang ditembakkan selama uji; null di luar uji. */
	private static List<Projectile> shot;

	public static void observe(Entity entity) {
		if (shot != null && entity instanceof Projectile projectile) shot.add(projectile);
	}

	/** Regresi: efek serangan bawaan spesies harus tetap ada pada bayangan. */
	private static void checkAttackEffects(MinecraftServer server, UUID owner) {
		ServerLevel level = server.overworld();
		Difficulty original = level.getDifficulty();

		// Kekebalan vanilla: undead dan laba-laba tidak bisa diracun.
		MobEffectInstance poison = new MobEffectInstance(MobEffects.POISON, 100);
		for (String immune : List.of("zombie", "skeleton", "spider", "cave_spider", "husk", "drowned", "zombified_piglin")) {
			require(!target(level, immune).canBeAffected(poison), immune + " seharusnya kebal Poison");
		}
		for (String open : List.of("creeper", "pillager", "witch", "enderman")) {
			require(target(level, open).canBeAffected(poison), open + " seharusnya bisa diracun");
		}

		int normal = caveSpiderBite(server, owner, "easy", Difficulty.EASY);
		require(normal == 0, "Easy: Cave Spider tidak boleh memberi Poison");
		normal = caveSpiderBite(server, owner, "normal", Difficulty.NORMAL);
		int hard = caveSpiderBite(server, owner, "hard", Difficulty.HARD);
		require(normal > 0 && hard > normal, "Poison Cave Spider: normal=" + normal + " hard=" + hard);
		Arise.LOGGER.info("ARISE Cave Spider Poison (tick): easy=0 normal={} hard={}", normal, hard);

		arrowEffect(server, owner, ShadowType.BOGGED, MobEffects.POISON);
		arrowEffect(server, owner, ShadowType.PARCHED, MobEffects.WEAKNESS);
		arrowEffect(server, owner, ShadowType.STRAY, MobEffects.SLOWNESS);
		arrowEffect(server, owner, ShadowType.SKELETON, null);
		setDifficulty(server, original.name().toLowerCase(Locale.ROOT), original);
	}

	private static void setDifficulty(MinecraftServer server, String name, Difficulty expected) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "difficulty " + name);
		require(server.overworld().getDifficulty() == expected, "tidak bisa mengatur difficulty " + name);
	}

	private static Mob target(ServerLevel level, String id) {
		if (!(ShadowFactory.vanillaType(id).create(level, EntitySpawnReason.COMMAND) instanceof Mob mob)) {
			throw new IllegalStateException("ARISE_SELFTEST gagal: tidak bisa membuat " + id);
		}
		mob.snapTo(0.5, 100.0, 2.5, 0.0F, 0.0F);
		return mob;
	}

	private static Mob shadow(ServerLevel level, UUID owner, ShadowType type) {
		Mob mob = ShadowFactory.create(level, new ShadowRecord(UUID.randomUUID(), type, false, false, List.of(), 20.0F), owner);
		require(mob != null, type + ": entity");
		mob.snapTo(0.5, 100.0, 0.5, 0.0F, 0.0F);
		return mob;
	}

	/** @return durasi Poison pada creeper setelah dua gigitan, 0 bila tidak ada */
	private static int caveSpiderBite(MinecraftServer server, UUID owner, String name, Difficulty difficulty) {
		setDifficulty(server, name, difficulty);
		ServerLevel level = server.overworld();
		Mob spider = shadow(level, owner, ShadowType.CAVE_SPIDER);

		Mob missed = target(level, "creeper");
		missed.setPermanentlyInvulnerable(true);
		require(!spider.doHurtTarget(level, missed) && !missed.hasEffect(MobEffects.POISON),
				name + ": serangan gagal tidak boleh meracuni");

		Mob victim = target(level, "creeper");
		require(spider.doHurtTarget(level, victim), name + ": gigitan harus mengenai target");
		MobEffectInstance first = victim.getEffect(MobEffects.POISON);
		int duration = first == null ? 0 : first.getDuration();
		spider.doHurtTarget(level, victim);
		MobEffectInstance again = victim.getEffect(MobEffects.POISON);
		require((again == null ? 0 : again.getDuration()) == duration, name + ": Poison tidak boleh bertumpuk");
		return duration;
	}

	/** Menembak lewat performRangedAttack asli, lalu memeriksa efek yang dibawa panah. */
	private static void arrowEffect(MinecraftServer server, UUID owner, ShadowType type, Holder<MobEffect> expected) {
		ServerLevel level = server.overworld();
		Mob mob = shadow(level, owner, type);
		require(mob instanceof AbstractSkeleton && mob.getMainHandItem().is(Items.BOW), type + ": harus memegang busur");

		shot = new ArrayList<>();
		((AbstractSkeleton) mob).performRangedAttack(target(level, "creeper"), 1.0F);
		List<Projectile> arrows = shot;
		shot = null;
		require(arrows.size() == 1, type + ": harus menembakkan satu panah, dapat " + arrows.size());

		require(arrows.get(0) instanceof AbstractArrow, type + ": proyektil harus panah");
		AbstractArrow arrow = (AbstractArrow) arrows.get(0);
		PotionContents contents = arrow.getPickupItemStackOrigin().get(DataComponents.POTION_CONTENTS);
		List<MobEffectInstance> effects = contents == null ? List.of() : contents.customEffects();
		boolean ok = expected == null ? effects.isEmpty() : effects.size() == 1 && effects.get(0).is(expected);
		require(ok, type + ": efek panah " + effects);
		Arise.LOGGER.info("ARISE panah {}: {}", type, effects);
		arrow.discard();
	}

	/** Transformasi, perlindungan potion, Witch, dan crossbow. */
	private static void checkAlphaTwo(MinecraftServer server, UUID owner) {
		ServerLevel level = server.overworld();

		// Overworld memicu zombifikasi; bayangan harus tetap spesiesnya.
		require(!((AbstractPiglin) shadow(level, owner, ShadowType.PIGLIN)).isConverting(), "Piglin berubah");
		require(!((AbstractPiglin) shadow(level, owner, ShadowType.PIGLIN_BRUTE)).isConverting(), "Brute berubah");
		require(!((Hoglin) shadow(level, owner, ShadowType.HOGLIN)).isConverting(), "Hoglin berubah");
		require(((AbstractPiglin) target(level, "piglin")).isConverting(), "Piglin liar harus tetap bisa berubah");

		Mob witch = shadow(level, owner, ShadowType.WITCH);
		MobEffectInstance weakness = new MobEffectInstance(MobEffects.WEAKNESS, 200);
		require(!shadow(level, owner, ShadowType.PILLAGER).addEffect(weakness, witch), "potion mengenai sekutu");
		require(!target(level, "villager").addEffect(weakness, witch), "potion mengenai villager");
		require(target(level, "pillager").addEffect(weakness, witch), "potion harus mengenai musuh");

		// Witch vanilla menyembuhkan Raider; Witch bayangan harus menyerangnya.
		shot = new ArrayList<>();
		((Witch) witch).performRangedAttack(target(level, "pillager"), 1.0F);
		List<Projectile> thrown = shot;
		shot = null;
		require(thrown.size() == 1 && thrown.get(0) instanceof ThrowableItemProjectile, "Witch harus melempar potion");
		PotionContents potion = ((ThrowableItemProjectile) thrown.get(0)).getItem().get(DataComponents.POTION_CONTENTS);
		require(potion != null && !potion.is(Potions.HEALING) && !potion.is(Potions.REGENERATION),
				"Witch bayangan menyembuhkan musuh: " + potion);
		Arise.LOGGER.info("ARISE potion Witch ke Raider: {}", potion);
		thrown.get(0).discard();

		// Isi crossbow (komponen item) harus ikut tersimpan saat recall.
		Mob pillager = shadow(level, owner, ShadowType.PILLAGER);
		List<ItemStack> equipment = new ArrayList<>(List.of(new ItemStack(Items.CROSSBOW)));
		ShadowRecord record = new ShadowRecord(UUID.randomUUID(), ShadowType.PILLAGER, false, false, equipment, 24.0F);
		ItemStack live = new ItemStack(Items.CROSSBOW);
		live.set(DataComponents.CUSTOM_NAME, Component.literal("terisi"));
		pillager.setItemSlot(EquipmentSlot.MAINHAND, live);
		ShadowFactory.syncCrossbow(pillager, record);
		require(record.equipment.get(0).has(DataComponents.CUSTOM_NAME), "komponen crossbow tidak tersimpan");
	}

	private static void require(boolean ok, String what) {
		if (!ok) throw new IllegalStateException("ARISE_SELFTEST gagal: " + what);
	}

	private SelfTest() {
	}
}
