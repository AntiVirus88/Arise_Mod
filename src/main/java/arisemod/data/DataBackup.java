package arisemod.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import arisemod.Arise;

/** Dua generasi cadangan, dibuat sebelum data dibaca. */
public final class DataBackup {
	public static void rotate(MinecraftServer server) {
		Path folder = server.getWorldPath(LevelResource.DATA).resolve("arise");
		Path data = folder.resolve("shadows.dat");
		try {
			if (!Files.exists(data) || Files.size(data) == 0) return;
			Path recent = folder.resolve("shadows.dat.bak");
			if (Files.exists(recent)) {
				Files.copy(recent, folder.resolve("shadows.dat.bak2"), StandardCopyOption.REPLACE_EXISTING);
			}
			Files.copy(data, recent, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			Arise.LOGGER.warn("Tidak bisa membuat cadangan data Arise", e);
		}
	}

	private DataBackup() {
	}
}
