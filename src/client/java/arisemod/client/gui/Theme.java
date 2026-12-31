package arisemod.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import arisemod.data.ShadowType;

/** Design token GUI Arise. Screen dan HUD hanya memakai nilai dari sini. */
public final class Theme {
	// Global: palet biru, gelap ke terang
	private static final int NAVY_950 = 0xD0060F22;
	private static final int NAVY_800 = 0xD0122A50;
	private static final int NAVY_700 = 0xA0102446;
	private static final int BLUE_700 = 0xC81C4580;
	private static final int BLUE_600 = 0xFF2F63A8;
	private static final int BLUE_400 = 0xFF8CCCFF;
	private static final int BLUE_200 = 0xFFA8DCFF;
	private static final int BLUE_100 = 0xFFC3D6F0;
	private static final int WHITE = 0xFFF0F7FF;

	// Semantik
	public static final int SURFACE_PANEL_TOP = NAVY_800;
	public static final int SURFACE_PANEL_BOTTOM = NAVY_950;
	public static final int SURFACE_SLOT = NAVY_700;
	public static final int SURFACE_SELECTED = BLUE_700;
	public static final int BORDER = BLUE_600;
	public static final int ACCENT = BLUE_400;
	public static final int TEXT = WHITE;
	public static final int TEXT_MUTED = BLUE_100;
	public static final int TEXT_INFO = BLUE_200;
	public static final int SUCCESS = 0xFF9DF5C4;
	public static final int DANGER = 0xFFFFADB6;

	public static final int SPACE_S = 4;
	public static final int SPACE_M = 8;

	/** Panel semi-transparan: gradasi biru terang di atas ke gelap di bawah. */
	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		int bands = 16;
		for (int i = 0; i < bands; i++) {
			g.fill(x + 1, y + 1 + (h - 2) * i / bands, x + w - 1, y + 1 + (h - 2) * (i + 1) / bands,
					mix(SURFACE_PANEL_TOP, SURFACE_PANEL_BOTTOM, i / (float) (bands - 1)));
		}
		outline(g, x, y, w, h, BORDER);
		g.fill(x + 1, y + 1, x + w - 1, y + 2, ACCENT);
	}

	/** Kotak berisi warna transparan; garis tepi tidak menimpa isinya. */
	public static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border) {
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
		outline(g, x, y, w, h, border);
	}

	private static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		g.fill(x, y, x + w, y + 1, color);
		g.fill(x, y + h - 1, x + w, y + h, color);
		g.fill(x, y + 1, x + 1, y + h - 1, color);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	private static int mix(int from, int to, float t) {
		int out = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int a = from >>> shift & 0xFF;
			int b = to >>> shift & 0xFF;
			out |= Math.round(a + (b - a) * t) << shift;
		}
		return out;
	}

	/** Tombol bertema; {@code button} hanya menangani klik dan fokus. */
	public static void button(GuiGraphicsExtractor g, Font font, Button button, String label, int color, int mouseX, int mouseY) {
		int x = button.getX(), y = button.getY(), w = button.getWidth(), h = button.getHeight();
		boolean lit = button.active && (button.isMouseOver(mouseX, mouseY) || button.isFocused());
		box(g, x, y, w, h, lit ? SURFACE_SELECTED : SURFACE_SLOT, lit ? TEXT : BORDER);
		g.centeredText(font, label, x + w / 2, y + (h - 8) / 2, button.active ? color : TEXT_MUTED);
	}

	/** Ikon memakai kepala mob atau spawn egg vanilla. */
	public static ItemStack icon(String type) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(
				Identifier.withDefaultNamespace(ShadowType.byName(type).icon)));
	}

	private Theme() {
	}
}
