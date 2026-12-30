package arisemod.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Design token GUI Arise. Screen dan HUD hanya memakai nilai dari sini. */
public final class Theme {
	// Global: palet
	private static final int INK_900 = 0xF20B0913;
	private static final int INK_800 = 0xFF15121F;
	private static final int INK_700 = 0xFF221D33;
	private static final int VIOLET_500 = 0xFF9B6BFF;
	private static final int VIOLET_800 = 0xFF453072;
	private static final int INDIGO_300 = 0xFF9FB0FF;
	private static final int WHITE = 0xFFECE9FF;
	private static final int GREY = 0xFFA7A0C8;

	// Semantik
	public static final int SURFACE_PANEL = INK_900;
	public static final int SURFACE_SLOT = INK_800;
	public static final int SURFACE_SELECTED = INK_700;
	public static final int BORDER = VIOLET_800;
	public static final int ACCENT = VIOLET_500;
	public static final int TEXT = WHITE;
	public static final int TEXT_MUTED = GREY;
	public static final int TEXT_INFO = INDIGO_300;
	public static final int SUCCESS = 0xFF8DF0B8;
	public static final int DANGER = 0xFFFF8F9C;
	public static final int SCRIM = 0x66000000;

	public static final int SPACE_S = 4;
	public static final int SPACE_M = 8;

	/** Panel dengan satu garis cahaya ungu di tepi atas. */
	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		box(g, x, y, w, h, SURFACE_PANEL, BORDER);
		g.fill(x + 1, y + 1, x + w - 1, y + 2, ACCENT);
	}

	public static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border) {
		g.fill(x, y, x + w, y + h, border);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
	}

	/** Ikon memakai kepala mob vanilla. */
	public static ItemStack icon(String type) {
		return new ItemStack(switch (type) {
			case "SKELETON" -> Items.SKELETON_SKULL;
			case "CREEPER" -> Items.CREEPER_HEAD;
			default -> Items.ZOMBIE_HEAD;
		});
	}

	private Theme() {
	}
}
