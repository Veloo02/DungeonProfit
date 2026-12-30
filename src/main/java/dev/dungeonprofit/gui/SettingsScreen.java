package dev.dungeonprofit.gui;

import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.DungeonProfitClient;
import dev.dungeonprofit.config.Config;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;

/** Die eine Einstellungsseite. */
public class SettingsScreen extends Screen {
	private static final int[] CAP = {2, 5, 10, 15, 30}, NEW = {0, 30, 60, 120, 240};
	private static final List<String> FLOORS = List.of("", "M7", "M6", "M5", "M4", "M3", "M2", "M1", "F7");
	private static final String[][] ROWS = {{"time", "Time"}, {"runtime", "Run Time"}, {"runs", "Runs"}, {"splus", "S+"}, {"profit", "Profit"}, {"rtca", "RTCA"}};
	private boolean confirmTotal;

	public SettingsScreen() {
		super(Component.literal("DungeonProfit"));
	}

	private static String onOff(boolean b) {
		return b ? "§aON" : "§cOFF";
	}

	private static int next(int[] v, int cur) {
		for (int i : v) if (i > cur) return i;
		return v[0];
	}

	private void button(int x, int y, int w, String label, Consumer<Config> change) {
		addRenderableWidget(Button.builder(Component.literal(label), b -> {
			change.accept(DungeonProfit.config());
			DungeonProfit.settingsChanged();
			rebuildWidgets();
		}).bounds(x, y, w, 18).build());
	}

	@Override
	protected void init() {
		Config c = DungeonProfit.config();
		int w = Math.min(170, (width - 24) / 2), left = width / 2 - w - 4, right = width / 2 + 4, y = 26, row = 20;
		button(left, y, w, "Tracker: " + onOff(c.enabled), k -> k.enabled = !k.enabled);
		button(left, y += row, w, "Prices: §e" + (c.sellOffer ? "Sell Offer" : "Instant Sell") + (c.fees ? " after tax" : " before tax"), k -> {
			if (!k.fees) k.sellOffer = !k.sellOffer;
			k.fees = !k.fees;
		});
		button(left, y += row, w, "Per hour: §e" + (c.perHourWithDowntime ? "With downtime" : "Runs only"), k -> k.perHourWithDowntime = !k.perHourWithDowntime);
		button(left, y += row, w, "Downtime stops after: §e" + c.downtimeCapMinutes + " min", k -> k.downtimeCapMinutes = next(CAP, k.downtimeCapMinutes));
		button(left, y += row, w, "New session after: §e" + (c.newSessionMinutes == 0 ? "never" : c.newSessionMinutes + " min"), k -> k.newSessionMinutes = next(NEW, k.newSessionMinutes));
		button(left, y += row, w, "RTCA floor: §e" + (c.rtcaFloor.isEmpty() ? "Auto" : c.rtcaFloor), k -> k.rtcaFloor = FLOORS.get((FLOORS.indexOf(k.rtcaFloor) + 1) % FLOORS.size()));
		button(left, y += row, w, "Show panel: §e" + c.show.label, k -> k.show = k.show.next());
		button(left, y += row, w, "Chest profit in Croesus: " + onOff(c.chestProfit), k -> k.chestProfit = !k.chestProfit);
		int ry = 26;
		for (String[] r : ROWS) {
			button(right, ry, w, "Show " + r[1] + ": " + onOff(!c.hiddenRows.contains(r[0])), k -> {
				if (!k.hiddenRows.remove(r[0])) k.hiddenRows.add(r[0]);
			});
			ry += row;
		}
		button(right, ry, w, "Healer low HP alert: " + onOff(c.healerAlert), k -> k.healerAlert = !k.healerAlert);
		button(right, ry += row, w, "Dungeon score alert: " + onOff(c.scoreAlert), k -> k.scoreAlert = !k.scoreAlert);
		action(right, ry += row, w, "Open statistics", () -> minecraft.gui.setScreen(new StatsScreen(-1)));
		int bw = (2 * w + 8 - 12) / 4, by = Math.max(y, ry) + row + 8;
		action(left, by, bw, "Edit position", () -> minecraft.gui.setScreen(new HudEditorScreen(this)));
		action(left + bw + 4, by, bw, "Reset session", () -> {
			DungeonProfit.realTracker().resetSession();
			DungeonProfit.saveAll();
		});
		action(left + 2 * (bw + 4), by, bw, confirmTotal ? "§cClick again!" : "Reset total", () -> {
			if (confirmTotal) {
				DungeonProfit.realTracker().resetTotal();
				DungeonProfit.saveAll();
			}
			confirmTotal = !confirmTotal;
			rebuildWidgets();
		});
		action(left + 3 * (bw + 4), by, bw, "Done", this::onClose);
	}

	private void action(int x, int y, int w, String label, Runnable r) {
		addRenderableWidget(Button.builder(Component.literal(label), b -> r.run()).bounds(x, y, w, 18).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		super.extractRenderState(g, mx, my, delta);
		var p = DungeonProfit.PRICES;
		String t = "DungeonProfit " + DungeonProfitClient.modVersion() + "  –  " + (p.known() > 0 ? p.known() + " prices" : "no prices yet") + (p.lastError().isEmpty() ? "" : " (" + p.lastError() + ")");
		g.text(font, t, (width - font.width(t)) / 2, 10, 0xFFF4F4F5, true);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
