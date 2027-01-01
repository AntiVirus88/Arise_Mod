package arisemod.network;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

import arisemod.Arise;

public final class AriseNetwork {
	public record ShadowView(UUID id, boolean selected, String mode, String type, String state, float health, float maxHealth, int timer) {
	}

	public record RitualView(UUID id, String type, boolean baby, String dimension, double x, double y, double z, int attemptsLeft, int chancePercent) {
	}

	public record SyncPayload(List<ShadowView> shadows, List<RitualView> rituals) implements CustomPacketPayload {
		public static final Type<SyncPayload> TYPE = new Type<>(Arise.id("sync"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC = StreamCodec.of((buf, p) -> {
			buf.writeVarInt(p.shadows.size());
			for (ShadowView s : p.shadows) {
				buf.writeUUID(s.id);
				buf.writeBoolean(s.selected);
				buf.writeUtf(s.mode);
				buf.writeUtf(s.type);
				buf.writeUtf(s.state);
				buf.writeFloat(s.health);
				buf.writeFloat(s.maxHealth);
				buf.writeVarInt(s.timer);
			}
			buf.writeVarInt(p.rituals.size());
			for (RitualView r : p.rituals) {
				buf.writeUUID(r.id);
				buf.writeUtf(r.type);
				buf.writeBoolean(r.baby);
				buf.writeUtf(r.dimension);
				buf.writeDouble(r.x);
				buf.writeDouble(r.y);
				buf.writeDouble(r.z);
				buf.writeVarInt(r.attemptsLeft);
				buf.writeVarInt(r.chancePercent);
			}
		}, buf -> {
			List<ShadowView> shadows = new ArrayList<>();
			for (int i = buf.readVarInt(); i > 0; i--) {
				shadows.add(new ShadowView(buf.readUUID(), buf.readBoolean(), buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readFloat(), buf.readFloat(), buf.readVarInt()));
			}
			List<RitualView> rituals = new ArrayList<>();
			for (int i = buf.readVarInt(); i > 0; i--) {
				rituals.add(new RitualView(buf.readUUID(), buf.readUtf(), buf.readBoolean(), buf.readUtf(),
						buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt(), buf.readVarInt()));
			}
			return new SyncPayload(shadows, rituals);
		});

		@Override
		public Type<SyncPayload> type() {
			return TYPE;
		}
	}

	public record ResultPayload(boolean success, int attemptsLeft) implements CustomPacketPayload {
		public static final Type<ResultPayload> TYPE = new Type<>(Arise.id("result"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ResultPayload> CODEC = StreamCodec.of((buf, p) -> {
			buf.writeBoolean(p.success);
			buf.writeVarInt(p.attemptsLeft);
		}, buf -> new ResultPayload(buf.readBoolean(), buf.readVarInt()));

		@Override
		public Type<ResultPayload> type() {
			return TYPE;
		}
	}

	public record AwakeningPayload(String mob, double x, double y, double z, boolean baby, int ownerId) implements CustomPacketPayload {
		public static final Type<AwakeningPayload> TYPE = new Type<>(Arise.id("awakening"));
		public static final StreamCodec<RegistryFriendlyByteBuf, AwakeningPayload> CODEC = StreamCodec.of((buf, p) -> {
			buf.writeUtf(p.mob);
			buf.writeDouble(p.x);
			buf.writeDouble(p.y);
			buf.writeDouble(p.z);
			buf.writeBoolean(p.baby);
			buf.writeVarInt(p.ownerId);
		}, buf -> new AwakeningPayload(buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readBoolean(), buf.readVarInt()));

		@Override
		public Type<AwakeningPayload> type() {
			return TYPE;
		}
	}

	public record Member(String mob, boolean baby, boolean powered, double x, double y, double z) {
	}

	/** Animasi summon (summon = true) atau recall seluruh pasukan. */
	public record SquadPayload(boolean summon, int ownerId, List<Member> members) implements CustomPacketPayload {
		public static final Type<SquadPayload> TYPE = new Type<>(Arise.id("squad"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SquadPayload> CODEC = StreamCodec.of((buf, p) -> {
			buf.writeBoolean(p.summon);
			buf.writeVarInt(p.ownerId);
			buf.writeVarInt(p.members.size());
			for (Member m : p.members) {
				buf.writeUtf(m.mob);
				buf.writeBoolean(m.baby);
				buf.writeBoolean(m.powered);
				buf.writeDouble(m.x);
				buf.writeDouble(m.y);
				buf.writeDouble(m.z);
			}
		}, buf -> {
			boolean summon = buf.readBoolean();
			int ownerId = buf.readVarInt();
			List<Member> members = new ArrayList<>();
			for (int i = buf.readVarInt(); i > 0; i--) {
				members.add(new Member(buf.readUtf(), buf.readBoolean(), buf.readBoolean(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
			}
			return new SquadPayload(summon, ownerId, members);
		});

		@Override
		public Type<SquadPayload> type() {
			return TYPE;
		}
	}

	public record ExtractPayload(UUID ritualId) implements CustomPacketPayload {
		public static final Type<ExtractPayload> TYPE = new Type<>(Arise.id("extract"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ExtractPayload> CODEC = StreamCodec.of(
				(buf, p) -> buf.writeUUID(p.ritualId), buf -> new ExtractPayload(buf.readUUID()));

		@Override
		public Type<ExtractPayload> type() {
			return TYPE;
		}
	}

	/** all = true mengubah seluruh bayangan; id diabaikan. */
	public record SelectPayload(boolean all, UUID id, boolean selected) implements CustomPacketPayload {
		public static final Type<SelectPayload> TYPE = new Type<>(Arise.id("select"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SelectPayload> CODEC = StreamCodec.of((buf, p) -> {
			buf.writeBoolean(p.all);
			buf.writeUUID(p.id);
			buf.writeBoolean(p.selected);
		}, buf -> new SelectPayload(buf.readBoolean(), buf.readUUID(), buf.readBoolean()));

		@Override
		public Type<SelectPayload> type() {
			return TYPE;
		}
	}

	public record ReleasePayload(UUID id) implements CustomPacketPayload {
		public static final Type<ReleasePayload> TYPE = new Type<>(Arise.id("release"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ReleasePayload> CODEC = StreamCodec.of(
				(buf, p) -> buf.writeUUID(p.id), buf -> new ReleasePayload(buf.readUUID()));

		@Override
		public Type<ReleasePayload> type() {
			return TYPE;
		}
	}

	/** Client meminta mode baru; server memeriksa kepemilikan. */
	public record CommandPayload(UUID id, String mode) implements CustomPacketPayload {
		public static final Type<CommandPayload> TYPE = new Type<>(Arise.id("command"));
		public static final StreamCodec<RegistryFriendlyByteBuf, CommandPayload> CODEC = StreamCodec.of((buf, p) -> {
			buf.writeUUID(p.id);
			buf.writeUtf(p.mode);
		}, buf -> new CommandPayload(buf.readUUID(), buf.readUtf(16)));

		@Override
		public Type<CommandPayload> type() {
			return TYPE;
		}
	}

	public record OpenCommandPayload(UUID id) implements CustomPacketPayload {
		public static final Type<OpenCommandPayload> TYPE = new Type<>(Arise.id("open_command"));
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenCommandPayload> CODEC = StreamCodec.of(
				(buf, p) -> buf.writeUUID(p.id), buf -> new OpenCommandPayload(buf.readUUID()));

		@Override
		public Type<OpenCommandPayload> type() {
			return TYPE;
		}
	}

	public record TogglePayload() implements CustomPacketPayload {
		public static final Type<TogglePayload> TYPE = new Type<>(Arise.id("toggle"));
		public static final StreamCodec<RegistryFriendlyByteBuf, TogglePayload> CODEC = StreamCodec.of(
				(buf, p) -> { }, buf -> new TogglePayload());

		@Override
		public Type<TogglePayload> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(SyncPayload.TYPE, SyncPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ResultPayload.TYPE, ResultPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(AwakeningPayload.TYPE, AwakeningPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SquadPayload.TYPE, SquadPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ExtractPayload.TYPE, ExtractPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SelectPayload.TYPE, SelectPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ReleasePayload.TYPE, ReleasePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CommandPayload.TYPE, CommandPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenCommandPayload.TYPE, OpenCommandPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TogglePayload.TYPE, TogglePayload.CODEC);
	}

	private AriseNetwork() {
	}
}
