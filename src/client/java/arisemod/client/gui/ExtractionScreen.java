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
	private static final int BUTTON_W = 120;
	private static final int BUTTON_H = 20;

	private final UUID ritualId;
	private final long openedAt = System.currentTimeMillis();
	/** Waktu tombol ditekan dan waktu packet dikirim; 0 berarti belum. */
	private long pressedAt;
	private long sentAt;
	private Button awaken;
	private String mob = "ZOMBIE";
	private int attempts = AriseConfig.MAX_ATTEMPTS;
	private int chance;

	public ExtractionScreen(UUID ritualId) {
		super(Component.literal("ARISE"));
		this.ritualId = ritualId;
	}

	@Override
	protected void init() {
		awaken = addWidget(Button.builder(Component.literal("BANGKITKAN"), b -> {
			pressedAt = System.currentTimeMillis();
			sentAt = 0;
			b.active = false;
		}).bounds(buttonX(), (height - HEIGHT) / 2 + 112, BUTTON_W, BUTTON_H).build());
	}

	private int buttonX() {
		return (width - BUTTON_W) / 2;
	}

	private boolean waiting() {
		return pressedAt > 0 && sentAt == 0;
	}

	@Override
	public void tick() {
		long now = System.currentTimeMillis();
		// Server baru dihubungi setelah jeda, jadi dunia tidak membocorkan hasil lebih dulu.
		if (waiting() && now - pressedAt >= AriseConfig.EXTRACTION_WAIT_MS) {
			sentAt = now;
			ClientPlayNetworking.send(new AriseNetwork.ExtractPayload(ritualId));
		}
		boolean open = false;
		for (AriseNetwork.RitualView ritual : ClientState.rituals) {
			if (ritual.id().equals(ritualId)) {
				mob = ritual.type();
				attempts = ritual.attemptsLeft();
				chance = ritual.chancePercent();
				open = true;
			}
		}
		awaken.active = open && !waiting() && now - sentAt > AriseConfig.ATTEMPT_COOLDOWN_TICKS * 50L + 100;
		// Ritual selesai: tahan sebentar agar hasilnya terbaca, lalu tutup.
		if (!open && now - openedAt > 500 && now - sentAt > 1400) {
			onClose();
		} else if (open && ClientState.nearestRitual() == null) {
			onClose();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		long now = System.currentTimeMillis();
		// Panel meluncur naik selama 200 ms saat muncul.
		float progress = Math.min(1.0F, (now - openedAt) / 200.0F);
		int left = (width - WIDTH) / 2;
		int top = (height - HEIGHT) / 2 + Math.round((1 - progress) * (1 - progress) * 16);
		Theme.panel(g, left, top, WIDTH, HEIGHT);

		int centre = width / 2;
		g.centeredText(font, title, centre, top + 9, Theme.ACCENT);
		int frame = waiting() && (now / 120) % 2 == 0 ? Theme.TEXT : Theme.BORDER;
		Theme.box(g, centre - 12, top + 21, 24, 24, Theme.SURFACE_SLOT, frame);
		g.item(Theme.icon(mob), centre - 8, top + 25);
		g.centeredText(font, ShadowType.byName(mob).label, centre, top + 50, Theme.TEXT);
		g.centeredText(font, "Percobaan " + attempts + "/" + AriseConfig.MAX_ATTEMPTS + "   Peluang " + chance + "%", centre, top + 63, Theme.TEXT_INFO);
		g.centeredText(font, "Kapasitas " + ClientState.shadows.size() + "/" + AriseConfig.MAX_SHADOWS, centre, top + 75, Theme.TEXT_MUTED);

		AriseNetwork.ResultPayload result = sentAt > 0 ? ClientState.resultSince(sentAt) : null;
		if (waiting()) {
			float fill = Math.min(1.0F, (now - pressedAt) / (float) AriseConfig.EXTRACTION_WAIT_MS);
			g.centeredText(font, "Mengekstraksi" + ".".repeat((int) (now / 200 % 4)), centre, top + 90, Theme.TEXT_INFO);
			g.fill(centre - 60, top + 102, centre + 60, top + 105, Theme.BORDER);
			g.fill(centre - 60, top + 102, centre - 60 + Math.round(120 * fill), top + 105, Theme.ACCENT);
		} else if (result != null) {
			String text = result.success() ? "Berhasil. Bayangan bangkit."
					: result.attemptsLeft() > 0 ? "Gagal. Coba lagi." : "Gagal. Jiwa mob telah pergi.";
			g.centeredText(font, text, centre, top + 94, result.success() ? Theme.SUCCESS : Theme.DANGER);
		}
		drawButton(g, top + 112, mouseX, mouseY);
	}

	private void drawButton(GuiGraphicsExtractor g, int y, int mouseX, int mouseY) {
		int x = buttonX();
		boolean hovered = mouseX >= x && mouseX < x + BUTTON_W && mouseY >= y && mouseY < y + BUTTON_H;
		boolean lit = awaken.active && (hovered || awaken.isFocused());
		Theme.box(g, x, y, BUTTON_W, BUTTON_H, lit ? Theme.SURFACE_SELECTED : Theme.SURFACE_SLOT,
				lit ? Theme.TEXT : Theme.BORDER);
		g.centeredText(font, awaken.getMessage(), width / 2, y + 6, awaken.active ? Theme.TEXT : Theme.TEXT_MUTED);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
