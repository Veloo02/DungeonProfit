package dev.dungeonprofit.e2e;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.dungeonprofit.DungeonProfit;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * „/dungeon <Cleared %> <Zahl dahinter> <Completed Rooms> <Secrets %> <Crypts> <fertig: trap,yellow,blood oder -> <Puzzles>“ stellt einen laufenden
 * Dungeon nach: Zeile in der Sidebar, Tab-Liste mit vier Spalten und die Karte, die der Server wie auf Hypixel als Paket schickt.
 * Puzzles: „Ice Fill-,Quiz+,Three Weirdos!“ = offen, gelöst, gescheitert. Mehrere Zustände mit „ ; “ dazwischen kommen im Abstand von einer
 * Sekunde, so oft ist Hypixels Tab-Liste neu. „/dungeonmap“ legt das Karten-Item in Slot 9 oder nimmt es weg.
 * Jede Score-Meldung steht als „MELDUNG …“ im Log, samt der Zeit seit dem letzten Zustand oder der letzten Zeile im Party-Chat; läuft ihre Zahl
 * oder ihr Text weiter, steht dort „JETZT …“, am Ende „WEG“.
 */
final class Dungeon {
	/** 36 Felder: Eingang, Normal, Puzzle, Fairy, Trap, Gelb, Blood */
	private static final String[] ROOMS = {"ENNPNN", "NNFNTN", "NPNNNN", "BNNNYN", "NNNNNN", "NPNNNN"};
	private static final String LETTERS = "ENPFTYB";
	private static final int[] COLORS = {30, 63, 66, 82, 62, 74, 18};
	private static final int ID = 1024, SIZE = 16, STEP = 20, EDGE = 5, WHITE = 34;
	private static final Deque<String> NEXT = new ArrayDeque<>();
	private static String last = "";
	private static long at, set;
	private static boolean item;

	private Dungeon() {
	}

	static void register() {
		ClientCommandRegistrationCallback.EVENT.register((d, ctx) -> {
			d.register(ClientCommands.literal("dungeon").then(ClientCommands.argument("state", StringArgumentType.greedyString()).executes(x -> {
				NEXT.addAll(List.of(StringArgumentType.getString(x, "state").split(" ; ")));
				return 1;
			})));
			d.register(ClientCommands.literal("dungeonmap").executes(x -> {
				item = !item;
				server("item replace entity @a hotbar.8 with " + (item ? "filled_map[map_id=" + ID + ",custom_name=\"Magical Map\"]" : "air"));
				return 1;
			}));
		});
		ClientReceiveMessageEvents.GAME.register((text, overlay) -> {
			if (text.getString().startsWith("Party >")) set = System.currentTimeMillis();
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			long now = System.currentTimeMillis();
			var a = DungeonProfit.realTracker().score.shown(now);
			String s = a == null ? "" : a.score() + " " + a.text();
			if (a != null && a.at() != at) DungeonProfit.LOG.info("MELDUNG {} nach {} ms", s, now - set);
			else if (!s.equals(last)) DungeonProfit.LOG.info("{} nach {} ms", a == null ? "WEG" : "JETZT " + s, now - set);
			if (a != null) at = a.at();
			last = s;
			if (mc.level != null && !NEXT.isEmpty() && now >= set + 1_000) show(NEXT.removeFirst().split(" ", 7), now);
		});
	}

	private static void show(String[] s, long now) {
		set = now;
		server("scoreboard players set d s 6");
		server("scoreboard players display name d s {\"text\":\"Cleared: §c" + s[0] + "% §8§8(" + s[1] + ")\"}");
		TabMod.show(tab(s[2], s[3], s[4], s[6].split(",")));
		map(s[5]);
	}

	private static void server(String command) {
		var server = Minecraft.getInstance().getSingleplayerServer();
		server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command));
	}

	/** Vier Spalten zu je 20 Zeilen, Reihenfolge und Farben nach einem echten Mitschnitt. */
	private static List<String> tab(String rooms, String secrets, String crypts, String[] puzzles) {
		List<String> out = column(TabMod.party("Healer", "Ready"));
		out.addAll(column(List.of("       §2§lPlayer Stats", "§a§lDowned: §7NONE", " Time: §eN/A", " Revive: §cN/A", "", "§a§lTeam Deaths: §f0", " Team Damage Dealt: §c168.1k❤", " Team Healing Done: §c0❤",
				" Your Milestone: §e☠❾", "", "§a§lDiscoveries: §f0", " Secrets Found: §b41", " Crypts: §6" + crypts)));
		List<String> stats = new ArrayList<>(List.of("       §3§lDungeon Stats", "§b§lDungeon: §7Catacombs", " Opened Rooms: §536", " Completed Rooms: §d" + rooms, " Secrets Found: §e" + secrets + "%", " Time: §604m 20s", "",
				"§b§lPuzzles: §f(" + puzzles.length + ")"));
		for (String p : puzzles) {
			String mark = p.endsWith("+") ? "§a§l✔" : p.endsWith("!") ? "§c§l✖" : "§6§l✦";
			stats.add(" " + p.substring(0, p.length() - 1) + ": §7[" + mark + "§7]" + (p.endsWith("-") ? "" : " §f(§bBen§f)"));
		}
		out.addAll(column(stats));
		out.addAll(column(List.of("       §6§lAccount Info", "§e§lProfile: §aMango", " Pet Sitter: §bN/A", " Bank: §61.1M/5.8M", " Interest: §e25 Hours", "", "§e§lSkills: §aCombat 23: §331.1%", " Speed: §f223")));
		return out;
	}

	private static List<String> column(List<String> lines) {
		List<String> out = new ArrayList<>(lines);
		while (out.size() < 20) out.add("");
		return out;
	}

	/** Normale Räume und Puzzles haben immer ihren Haken, Trap, Gelb und Blood nur, wenn sie genannt sind. Zwei gleiche nebeneinander sind ein großer Raum. */
	private static void map(String done) {
		byte[] c = new byte[128 * 128];
		for (int row = 0; row < 6; row++)
			for (int col = 0; col < 6; col++) {
				char room = ROOMS[row].charAt(col);
				int x = EDGE + col * STEP, y = EDGE + row * STEP, color = COLORS[LETTERS.indexOf(room)];
				boolean wide = room == 'N' && col < 5 && row % 2 == 1 && ROOMS[row].charAt(col + 1) == 'N';
				fill(c, x, y, wide ? STEP : SIZE, SIZE, color);
				if (!wide && col < 5) fill(c, x + SIZE, y + 6, STEP - SIZE, 5, color);
				String name = switch (room) {
					case 'T' -> "trap";
					case 'Y' -> "yellow";
					case 'B' -> "blood";
					default -> "";
				};
				if (room != 'E' && done.contains(name)) for (int i = 4; i < 12; i++) fill(c, x + i, y + (i < 7 ? 5 + i : 16 - i), 2, 1, WHITE);
			}
		var server = Minecraft.getInstance().getSingleplayerServer();
		server.execute(() -> server.getPlayerList().getPlayers().getFirst().connection.send(
				new ClientboundMapItemDataPacket(new MapId(ID), (byte) 0, true, List.<MapDecoration>of(), new MapItemSavedData.MapPatch(0, 0, 128, 128, c))));
	}

	private static void fill(byte[] c, int x, int y, int w, int h, int color) {
		for (int i = y; i < y + h; i++) for (int k = x; k < x + w; k++) c[i * 128 + k] = (byte) color;
	}
}
