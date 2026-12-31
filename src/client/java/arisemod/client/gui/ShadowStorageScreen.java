package arisemod.client.gui;

import java.util.List;
import java.util.UUID;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import arisemod.client.ClientState;
import arisemod.client.keybind.AriseKeys;
import arisemod.config.AriseConfig;
import arisemod.data.ShadowMode;
import arisemod.data.ShadowState;
import arisemod.data.ShadowType;
import arisemod.network.AriseNetwork;

/** Panel "Shadow Preservation": 5 kolom, bisa digulir, pilih dan lepaskan bayangan. */
public class ShadowStorageScreen extends Screen {
	private static final int COLUMNS = 5;
	private static final int VISIBLE_ROWS = 2;
	private static final int ROWS = (AriseConfig.MAX_SHADOWS + COLUMNS - 1) / COLUMNS;
	private static final int WIDTH = 310;
	private static final int HEIGHT = 198;
	private static final int SLOT_W = 54;
	private static final int SLOT_H = 44;
	private static final int BUTTON_W = 70;
	private static final int BUTTON_H = 18;

	private final Button[] slots = new Button[AriseConfig.MAX_SHADOWS];
	private Button choose;
	private Button release;
	private Button chooseAll;
	private Button mode;
	private int left;
	private int top;
	private int scroll;
	private int selected;
	/** Id yang menunggu konfirmasi pelepasan. */
	private UUID confirming;
	private long confirmAt;

	public ShadowStorageScreen() {
		super(Component.literal("SHADOW PRESERVATION"));
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		// addWidget: klik dan keyboard tetap jalan, tanpa gambar tombol vanilla.
		for (int i = 0; i < slots.length; i++) {
			int index = i;
			slots[i] = addWidget(Button.builder(Component.literal("Slot " + (i + 1)), b -> selected = index)
					.bounds(slotX(i), slotY(i), SLOT_W, SLOT_H).build());
		}
		choose = addWidget(button("Pilih", 0, b -> {
			AriseNetwork.ShadowView shadow = focused();
			if (shadow != null) send(new AriseNetwork.SelectPayload(false, shadow.id(), !shadow.selected()));
		}));
		mode = addWidget(button("Mode", 1, b -> {
			AriseNetwork.ShadowView shadow = focused();
			if (shadow == null) return;
			ShadowMode next = ShadowMode.byName(shadow.mode()) == ShadowMode.GUARD ? ShadowMode.ATTACK : ShadowMode.GUARD;
			send(new AriseNetwork.CommandPayload(shadow.id(), next.name()));
		}));
		release = addWidget(button("Lepaskan", 2, b -> releaseFocused()));
		chooseAll = addWidget(button("Semua", 3,
				b -> send(new AriseNetwork.SelectPayload(true, new UUID(0, 0), !allSelected()))));
		layoutSlots();
	}

	private Button button(String label, int column, Button.OnPress action) {
		return Button.builder(Component.literal(label), action)
				.bounds(left + Theme.SPACE_M + column * (BUTTON_W + Theme.SPACE_S), top + 160, BUTTON_W, BUTTON_H).build();
	}

	private static void send(net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
		ClientPlayNetworking.send(payload);
	}

	private AriseNetwork.ShadowView focused() {
		return selected < ClientState.shadows.size() ? ClientState.shadows.get(selected) : null;
	}

	private static boolean allSelected() {
		return ClientState.shadows.stream().allMatch(AriseNetwork.ShadowView::selected);
	}

	/** Klik pertama meminta konfirmasi, klik kedua (dalam 3 detik) melepaskan. */
	private void releaseFocused() {
		AriseNetwork.ShadowView shadow = focused();
		if (shadow == null) return;
		if (shadow.id().equals(confirming) && System.currentTimeMillis() - confirmAt < 3000) {
			send(new AriseNetwork.ReleasePayload(shadow.id()));
			confirming = null;
		} else {
			confirming = shadow.id();
			confirmAt = System.currentTimeMillis();
		}
	}

	private int slotX(int i) {
		return left + Theme.SPACE_M + (i % COLUMNS) * (SLOT_W + Theme.SPACE_S);
	}

	private int slotY(int i) {
		return top + 36 + (i / COLUMNS - scroll) * (SLOT_H + Theme.SPACE_S);
	}

	private void layoutSlots() {
		for (int i = 0; i < slots.length; i++) {
			int row = i / COLUMNS - scroll;
			slots[i].visible = row >= 0 && row < VISIBLE_ROWS;
			slots[i].setY(slotY(i));
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (scrollY != 0) {
			scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, ROWS - VISIBLE_ROWS);
			layoutSlots();
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		Theme.panel(g, left, top, WIDTH, HEIGHT);

		List<AriseNetwork.ShadowView> shadows = ClientState.shadows;
		long active = shadows.stream().filter(s -> s.state().equals(ShadowState.ACTIVE.name())).count();
		long picked = shadows.stream().filter(AriseNetwork.ShadowView::selected).count();

		g.text(font, title, left + Theme.SPACE_M, top + 9, Theme.ACCENT);
		String capacity = shadows.size() + "/" + AriseConfig.MAX_SHADOWS;
		g.text(font, capacity, left + WIDTH - Theme.SPACE_M - font.width(capacity), top + 9, Theme.TEXT);
		g.text(font, "Dipilih " + picked + "   Aktif " + active, left + Theme.SPACE_M, top + 22, Theme.TEXT_INFO);

		for (int i = 0; i < slots.length; i++) {
			if (!slots[i].visible) continue;
			boolean hovered = slots[i].isMouseOver(mouseX, mouseY);
			drawSlot(g, i, i < shadows.size() ? shadows.get(i) : null, hovered || slots[i].isFocused());
		}

		// Scrollbar
		int barX = left + WIDTH - 8;
		int trackH = VISIBLE_ROWS * SLOT_H + Theme.SPACE_S;
		int thumbH = trackH * VISIBLE_ROWS / ROWS;
		int thumbY = top + 36 + (trackH - thumbH) * scroll / Math.max(1, ROWS - VISIBLE_ROWS);
		g.fill(barX, top + 36, barX + 3, top + 36 + trackH, Theme.SURFACE_SLOT);
		g.fill(barX, thumbY, barX + 3, thumbY + thumbH, Theme.ACCENT);

		AriseNetwork.ShadowView focus = focused();
		if (focus != null) {
			ShadowType type = ShadowType.byName(focus.type());
			g.text(font, type.label + "  (slot " + (selected + 1) + ")", left + Theme.SPACE_M, top + 134, Theme.TEXT);
			g.text(font, detail(focus), left + Theme.SPACE_M, top + 146, Theme.TEXT_MUTED);
		} else {
			g.text(font, "Slot kosong", left + Theme.SPACE_M, top + 134, Theme.TEXT_MUTED);
		}

		boolean asking = focus != null && focus.id().equals(confirming) && System.currentTimeMillis() - confirmAt < 3000;
		choose.active = focus != null;
		release.active = focus != null && !focus.state().equals(ShadowState.AWAKENING.name());
		chooseAll.active = !shadows.isEmpty();
		mode.active = focus != null;
		Theme.button(g, font, choose, focus != null && focus.selected() ? "Batal pilih" : "Pilih", Theme.TEXT, mouseX, mouseY);
		Theme.button(g, font, mode, focus == null ? "Mode" : ShadowMode.byName(focus.mode()).label, Theme.TEXT_INFO, mouseX, mouseY);
		Theme.button(g, font, release, asking ? "Yakin?" : "Lepaskan", asking ? Theme.DANGER : Theme.TEXT, mouseX, mouseY);
		Theme.button(g, font, chooseAll, !shadows.isEmpty() && allSelected() ? "Kosongkan" : "Pilih semua", Theme.TEXT, mouseX, mouseY);

		String hint = AriseKeys.summon.getTranslatedKeyMessage().getString() + ": Summon yang dipilih / Recall   "
				+ AriseKeys.storage.getTranslatedKeyMessage().getString() + ": Tutup";
		g.centeredText(font, hint, left + WIDTH / 2, top + HEIGHT - 12, Theme.TEXT_INFO);
	}

	private void drawSlot(GuiGraphicsExtractor g, int i, AriseNetwork.ShadowView shadow, boolean highlighted) {
		int x = slotX(i);
		int y = slotY(i);
		Theme.box(g, x, y, SLOT_W, SLOT_H, i == selected ? Theme.SURFACE_SELECTED : Theme.SURFACE_SLOT,
				highlighted ? Theme.TEXT : i == selected ? Theme.ACCENT : Theme.BORDER);
		if (shadow == null) {
			g.centeredText(font, String.valueOf(i + 1), x + SLOT_W / 2, y + SLOT_H / 2 - 4, Theme.TEXT_MUTED);
			return;
		}
		g.item(Theme.icon(shadow.type()), x + SLOT_W / 2 - 8, y + 4);
		// Kotak kanan atas: terisi berarti ikut disummon.
		Theme.box(g, x + SLOT_W - 10, y + 3, 7, 7, shadow.selected() ? Theme.ACCENT : Theme.SURFACE_SLOT, Theme.ACCENT);
		g.fill(x + 3, y + 3, x + 7, y + 7, stateColor(shadow.state()));
		if (ShadowMode.byName(shadow.mode()) == ShadowMode.GUARD) g.text(font, "G", x + 3, y + 11, Theme.TEXT_INFO);
		g.centeredText(font, ShadowType.byName(shadow.type()).shortLabel, x + SLOT_W / 2, y + 23, Theme.TEXT);
		int barW = SLOT_W - 2 * Theme.SPACE_S;
		int filled = Math.round(barW * Math.clamp(shadow.health() / Math.max(1, shadow.maxHealth()), 0.0F, 1.0F));
		g.fill(x + Theme.SPACE_S, y + 36, x + Theme.SPACE_S + barW, y + 39, Theme.BORDER);
		g.fill(x + Theme.SPACE_S, y + 36, x + Theme.SPACE_S + filled, y + 39, Theme.ACCENT);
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
		String text = ShadowState.byName(s.state()).label + ", HP " + (int) Math.ceil(s.health()) + "/" + (int) s.maxHealth()
				+ ", " + ShadowMode.byName(s.mode()).label + (s.selected() ? ", dipilih" : ", tidak dipilih");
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
