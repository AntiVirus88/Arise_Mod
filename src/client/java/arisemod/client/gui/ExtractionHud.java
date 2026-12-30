package arisemod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

import arisemod.Arise;
import arisemod.client.ClientState;
import arisemod.client.keybind.AriseKeys;
import arisemod.config.AriseConfig;
import arisemod.data.ShadowType;
import arisemod.network.AriseNetwork;

/** Kartu kecil yang muncul saat pemain berada dekat ritualnya. */
public final class ExtractionHud {
	public static void register() {
		HudElementRegistry.addLast(Arise.id("extraction"), (g, delta) -> draw(g));
	}

	private static void draw(GuiGraphicsExtractor g) {
		Minecraft minecraft = Minecraft.getInstance();
		AriseNetwork.RitualView ritual = ClientState.nearestRitual();
		if (ritual == null || minecraft.gui.screen() != null) return;
		Font font = minecraft.font;
		int w = 150;
		int x = g.guiWidth() - w - Theme.SPACE_M;
		int y = g.guiHeight() / 2 - 22;
		Theme.panel(g, x, y, w, 44);
		g.item(Theme.icon(ritual.type()), x + Theme.SPACE_M, y + 8);
		g.text(font, "ARISE " + ritual.attemptsLeft() + "/" + AriseConfig.MAX_ATTEMPTS + "  " + ritual.chancePercent() + "%", x + 30, y + 8, Theme.ACCENT);
		g.text(font, ShadowType.byName(ritual.type()).label, x + 30, y + 19, Theme.TEXT);
		g.text(font, "Tekan " + AriseKeys.ritual.getTranslatedKeyMessage().getString() + " untuk membuka",
				x + Theme.SPACE_M, y + 31, Theme.TEXT_MUTED);
	}

	private ExtractionHud() {
	}
}
