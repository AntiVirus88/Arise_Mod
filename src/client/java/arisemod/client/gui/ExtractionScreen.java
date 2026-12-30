package arisemod.client.gui;

import java.util.UUID;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import arisemod.client.ClientState;
import arisemod.config.AriseConfig;
import arisemod.data.ShadowType;
import arisemod.network.AriseNetwork;

public class ExtractionScreen extends Screen {
	private static final int WIDTH = 200;
	private static final int HEIGHT = 140;

	private final UUID ritualId;
	private final long openedAt = System.currentTimeMillis();
	private long pressedAt;
	private Button awaken;
	private String mob = "ZOMBIE";
	private int attempts = AriseConfig.MAX_ATTEMPTS;

	public ExtractionScreen(UUID ritualId) {
		super(Component.literal("ARISE"));
		this.ritualId = ritualId;
	}

	@Override
	protected void init() {
		awaken = addRenderableWidget(Button.builder(Component.literal("BANGKITKAN"), b -> {
			pressedAt = System.currentTimeMillis();
			ClientPlayNetworking.send(new AriseNetwork.ExtractPayload(ritualId));
		}).bounds((width - 120) / 2, (height - HEIGHT) / 2 + 108, 120, 20).build());
	}

	@Override
	public void tick() {
		boolean open = false;
		for (AriseNetwork.RitualView ritual : ClientState.rituals) {
			if (ritual.id().equals(ritualId)) {
				mob = ritual.type();
				attempts = ritual.attemptsLeft();
				open = true;
			}
		}
		awaken.active = open && System.currentTimeMillis() - pressedAt > AriseConfig.ATTEMPT_COOLDOWN_TICKS * 50L + 100;
		// Ritual selesai: tahan sebentar agar hasilnya terbaca, lalu tutup.
		if (!open && System.currentTimeMillis() - openedAt > 500 && System.currentTimeMillis() - pressedAt > 1200) {
			onClose();
		}
		AriseNetwork.RitualView near = ClientState.nearestRitual();
		if (open && near == null) onClose();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		// Panel meluncur naik selama 200 ms saat muncul.
		float progress = Math.min(1.0F, (System.currentTimeMillis() - openedAt) / 200.0F);
		int left = (width - WIDTH) / 2;
		int top = (height - HEIGHT) / 2 + Math.round((1 - progress) * (1 - progress) * 16);
		Theme.panel(g, left, top, WIDTH, HEIGHT);
		super.extractRenderState(g, mouseX, mouseY, a);

		int centre = width / 2;
		g.centeredText(font, title, centre, top + 9, Theme.ACCENT);
		g.item(Theme.icon(mob), centre - 8, top + 24);
		g.centeredText(font, ShadowType.byName(mob).label, centre, top + 46, Theme.TEXT);
		g.centeredText(font, "Percobaan " + attempts + "/" + AriseConfig.MAX_ATTEMPTS, centre, top + 60, Theme.TEXT_INFO);
		g.centeredText(font, "Kapasitas " + ClientState.shadows.size() + "/" + AriseConfig.MAX_SHADOWS, centre, top + 72, Theme.TEXT_MUTED);

		AriseNetwork.ResultPayload result = ClientState.recentResult();
		if (result != null && pressedAt > 0) {
			String text = result.success() ? "Berhasil. Bayangan bangkit."
					: result.attemptsLeft() > 0 ? "Gagal. Coba lagi." : "Gagal. Jiwa mob telah pergi.";
			g.centeredText(font, text, centre, top + 90, result.success() ? Theme.SUCCESS : Theme.DANGER);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
