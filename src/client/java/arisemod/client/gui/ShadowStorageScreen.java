package arisemod.client.gui;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import arisemod.client.ClientState;
import arisemod.client.keybind.AriseKeys;
import arisemod.config.AriseConfig;
import arisemod.data.ShadowState;
import arisemod.data.ShadowType;
import arisemod.network.AriseNetwork;

public class ShadowStorageScreen extends Screen {
	private static final int WIDTH = 300;
	private static final int HEIGHT = 208;
	private static final int SLOT_W = 92;
	private static final int SLOT_H = 52;

	private final Button[] slots = new Button[AriseConfig.MAX_SHADOWS];
	private int left;
	private int top;
	private int selected;

	public ShadowStorageScreen() {
		super(Component.literal("SHADOW ARMY"));
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		for (int i = 0; i < slots.length; i++) {
			int index = i;
			// addWidget: klik dan keyboard tetap jalan, tanpa gambar tombol vanilla.
			slots[i] = addWidget(Button.builder(Component.literal("Slot " + (i + 1)), b -> selected = index)
					.bounds(slotX(i), slotY(i), SLOT_W, SLOT_H).build());
		}
	}

	private int slotX(int i) {
		return left + Theme.SPACE_M + (i % 3) * (SLOT_W + Theme.SPACE_S);
	}

	private int slotY(int i) {
		return top + 40 + (i / 3) * (SLOT_H + Theme.SPACE_S);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		Theme.panel(g, left, top, WIDTH, HEIGHT);

		List<AriseNetwork.ShadowView> shadows = ClientState.shadows;
		long active = shadows.stream().filter(s -> s.state().equals(ShadowState.ACTIVE.name())).count();

		g.text(font, title, left + Theme.SPACE_M, top + 9, Theme.ACCENT);
		String capacity = shadows.size() + "/" + AriseConfig.MAX_SHADOWS;
		g.text(font, capacity, left + WIDTH - Theme.SPACE_M - font.width(capacity), top + 9, Theme.TEXT);
		g.text(font, "Pasukan yang bangkit atas perintahmu", left + Theme.SPACE_M, top + 23, Theme.TEXT_MUTED);
		String summoned = "Aktif: " + active;
		g.text(font, summoned, left + WIDTH - Theme.SPACE_M - font.width(summoned), top + 23, Theme.TEXT_INFO);

		for (int i = 0; i < slots.length; i++) {
			boolean hovered = mouseX >= slotX(i) && mouseX < slotX(i) + SLOT_W && mouseY >= slotY(i) && mouseY < slotY(i) + SLOT_H;
			drawSlot(g, i, i < shadows.size() ? shadows.get(i) : null, hovered || slots[i].isFocused());
		}

		int detailY = slotY(3) + SLOT_H + Theme.SPACE_M;
		if (selected < shadows.size()) {
			AriseNetwork.ShadowView s = shadows.get(selected);
			g.text(font, "Shadow " + ShadowType.byName(s.type()).label + "  (slot " + (selected + 1) + ")",
					left + Theme.SPACE_M, detailY, Theme.TEXT);
			g.text(font, detail(s), left + Theme.SPACE_M, detailY + 11, Theme.TEXT_MUTED);
		} else {
			g.text(font, "Slot kosong", left + Theme.SPACE_M, detailY, Theme.TEXT_MUTED);
		}

		String hint = AriseKeys.summon.getTranslatedKeyMessage().getString() + ": Summon / Recall   "
				+ AriseKeys.storage.getTranslatedKeyMessage().getString() + " atau ESC: Tutup";
		g.centeredText(font, hint, left + WIDTH / 2, top + HEIGHT - 12, Theme.TEXT_INFO);
	}

	private void drawSlot(GuiGraphicsExtractor g, int i, AriseNetwork.ShadowView shadow, boolean highlighted) {
		int x = slotX(i);
		int y = slotY(i);
		Theme.box(g, x, y, SLOT_W, SLOT_H, i == selected ? Theme.SURFACE_SELECTED : Theme.SURFACE_SLOT,
				highlighted ? Theme.TEXT : i == selected ? Theme.ACCENT : Theme.BORDER);
		if (shadow == null) {
			g.centeredText(font, "Kosong", x + SLOT_W / 2, y + SLOT_H / 2 - 4, Theme.TEXT_MUTED);
			return;
		}
		g.item(Theme.icon(shadow.type()), x + Theme.SPACE_S, y + Theme.SPACE_S);
		g.text(font, ShadowType.byName(shadow.type()).label, x + 24, y + 8, Theme.TEXT);
		g.text(font, ShadowState.byName(shadow.state()).label, x + Theme.SPACE_S, y + 25, stateColor(shadow.state()));
		int barW = SLOT_W - 2 * Theme.SPACE_S;
		int filled = Math.round(barW * Math.clamp(shadow.health() / Math.max(1, shadow.maxHealth()), 0.0F, 1.0F));
		g.fill(x + Theme.SPACE_S, y + 40, x + Theme.SPACE_S + barW, y + 44, Theme.BORDER);
		g.fill(x + Theme.SPACE_S, y + 40, x + Theme.SPACE_S + filled, y + 44, Theme.ACCENT);
	}

	private static int stateColor(String state) {
		return switch (ShadowState.byName(state)) {
			case ACTIVE -> Theme.SUCCESS;
			case RECOVERING -> Theme.DANGER;
			case AWAKENING, SUMMONING -> Theme.ACCENT;
			case STORED -> Theme.TEXT_MUTED;
		};
	}

	private static String detail(AriseNetwork.ShadowView s) {
		String text = "Jenis " + ShadowType.byName(s.type()).label + ", " + ShadowState.byName(s.state()).label
				+ ", HP " + (int) Math.ceil(s.health()) + "/" + (int) s.maxHealth();
		return s.state().equals(ShadowState.RECOVERING.name()) ? text + " (" + (s.timer() + 19) / 20 + " dtk)" : text;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (AriseKeys.storage.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
