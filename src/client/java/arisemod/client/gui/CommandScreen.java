package arisemod.client.gui;

import java.util.UUID;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import arisemod.client.ClientState;
import arisemod.data.ShadowMode;
import arisemod.data.ShadowType;
import arisemod.network.AriseNetwork;

/** Menu perintah satu bayangan (Shift + klik kanan). */
public class CommandScreen extends Screen {
	private static final int WIDTH = 180;
	private static final int HEIGHT = 84;
	private static final int BUTTON_W = 78;

	private final UUID shadowId;
	private Button guard;
	private Button attack;

	public CommandScreen(UUID shadowId) {
		super(Component.literal("PERINTAH"));
		this.shadowId = shadowId;
	}

	@Override
	protected void init() {
		int left = (width - WIDTH) / 2;
		int top = (height - HEIGHT) / 2;
		guard = addWidget(button(ShadowMode.GUARD, left + 8, top + 56));
		attack = addWidget(button(ShadowMode.ATTACK, left + WIDTH - 8 - BUTTON_W, top + 56));
	}

	private Button button(ShadowMode mode, int x, int y) {
		return Button.builder(Component.literal(mode.label), b -> {
			ClientPlayNetworking.send(new AriseNetwork.CommandPayload(shadowId, mode.name()));
			onClose();
		}).bounds(x, y, BUTTON_W, 20).build();
	}

	private AriseNetwork.ShadowView shadow() {
		for (AriseNetwork.ShadowView view : ClientState.shadows) {
			if (view.id().equals(shadowId)) return view;
		}
		return null;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		int left = (width - WIDTH) / 2;
		int top = (height - HEIGHT) / 2;
		Theme.panel(g, left, top, WIDTH, HEIGHT);
		AriseNetwork.ShadowView view = shadow();
		g.centeredText(font, title, width / 2, top + 9, Theme.ACCENT);
		if (view == null) return;
		ShadowMode current = ShadowMode.byName(view.mode());
		g.centeredText(font, "Shadow " + ShadowType.byName(view.type()).label, width / 2, top + 24, Theme.TEXT);
		g.centeredText(font, "Mode saat ini: " + current.label, width / 2, top + 38, Theme.TEXT_INFO);
		Theme.button(g, font, guard, "Guard", current == ShadowMode.GUARD ? Theme.ACCENT : Theme.TEXT, mouseX, mouseY);
		Theme.button(g, font, attack, "Attack", current == ShadowMode.ATTACK ? Theme.ACCENT : Theme.TEXT, mouseX, mouseY);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
