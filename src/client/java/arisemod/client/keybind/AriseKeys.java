package arisemod.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import arisemod.Arise;
import arisemod.client.ClientState;
import arisemod.client.gui.ExtractionScreen;
import arisemod.client.gui.ShadowStorageScreen;
import arisemod.network.AriseNetwork;

/** consumeClick hanya terisi saat tidak ada screen, jadi tidak aktif saat mengetik. */
public final class AriseKeys {
	public static KeyMapping summon;
	public static KeyMapping storage;
	public static KeyMapping ritual;

	public static void register() {
		KeyMapping.Category category = KeyMapping.Category.register(Arise.id("main"));
		summon = bind("key.arise.summon", InputConstants.KEY_R, category);
		storage = bind("key.arise.storage", InputConstants.KEY_K, category);
		ritual = bind("key.arise.ritual", InputConstants.KEY_G, category);

		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
			while (summon.consumeClick()) {
				if (minecraft.player != null) ClientPlayNetworking.send(new AriseNetwork.TogglePayload());
			}
			while (storage.consumeClick()) {
				if (minecraft.player != null) minecraft.gui.setScreen(new ShadowStorageScreen());
			}
			while (ritual.consumeClick()) {
				AriseNetwork.RitualView near = ClientState.nearestRitual();
				if (near != null) minecraft.gui.setScreen(new ExtractionScreen(near.id()));
			}
		});
	}

	private static KeyMapping bind(String name, int key, KeyMapping.Category category) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYBOARD, key, category));
	}

	private AriseKeys() {
	}
}
