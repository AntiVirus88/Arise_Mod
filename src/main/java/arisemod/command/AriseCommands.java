package arisemod.command;

import java.util.UUID;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import arisemod.data.AriseData;
import arisemod.data.RitualRecord;
import arisemod.ritual.RitualManager;

/** /arise status | recover | recover all */
public final class AriseCommands {
	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("arise")
						.then(Commands.literal("status").executes(context -> status(context.getSource())))
						.then(Commands.literal("recover")
								.executes(context -> recover(context.getSource(), false))
								.then(Commands.literal("all")
										.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
										.executes(context -> recover(context.getSource(), true))))));
	}

	private static int status(CommandSourceStack source) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		AriseData data = AriseData.get(source.getServer());
		UUID owner = player.getUUID();
		int count = 0;
		for (RitualRecord ritual : data.rituals.values()) {
			if (!ritual.owner.equals(owner)) continue;
			count++;
			String where = (int) ritual.pos.x + " " + (int) ritual.pos.y + " " + (int) ritual.pos.z;
			source.sendSuccess(() -> Component.literal(
					"- " + ritual.shadow.type.label + " di " + where + " (" + ritual.dimension + ")"), false);
		}
		int pending = count;
		int shadows = data.shadows(owner).size();
		source.sendSuccess(() -> Component.translatable("message.arise.status", shadows, pending), false);
		return count;
	}

	private static int recover(CommandSourceStack source, boolean all) throws CommandSyntaxException {
		UUID owner = all ? null : source.getPlayerOrException().getUUID();
		int count = RitualManager.recover(source.getServer(), owner, source.getLevel(), source.getPosition());
		source.sendSuccess(() -> Component.translatable("message.arise.recovered", count), all);
		return count;
	}

	private AriseCommands() {
	}
}
