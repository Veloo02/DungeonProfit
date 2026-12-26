package dev.dungeonprofit.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.dungeonprofit.DungeonProfit;
import dev.dungeonprofit.DungeonProfitClient;
import dev.dungeonprofit.Messages;
import dev.dungeonprofit.core.chest.ChestParser;
import dev.dungeonprofit.core.rtca.ClassXp;
import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.text.Fmt;
import dev.dungeonprofit.gui.SettingsScreen;
import dev.dungeonprofit.gui.StatsScreen;
import dev.dungeonprofit.mc.DumpWriter;
import dev.dungeonprofit.mc.Simulation;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

/** /dungeonprofit und /dgp. Alles lokal, nichts geht an den Server. ({@code /dp} bleibt frei: FishMod nutzt ähnliche Kürzel.) */
public final class DungeonProfitCommand {
	private DungeonProfitCommand() {
	}

	private static int run(Runnable r) {
		try {
			r.run();
		} catch (Exception e) {
			DungeonProfit.LOG.warn("Befehl fehlgeschlagen", e);
			Messages.info("Error: " + e.getMessage());
		}
		return 1;
	}

	public static void register(CommandDispatcher<FabricClientCommandSource> d) {
		for (String name : new String[]{"dungeonprofit", "dgp"}) {
			var classes = literal("class");
			for (DungeonClass c : DungeonClass.values())
				classes.then(literal(c.label.toLowerCase(java.util.Locale.ROOT)).then(argument("level", DoubleArgumentType.doubleArg(0, 200)).executes(x -> run(() -> {
					double level = DoubleArgumentType.getDouble(x, "level");
					DungeonProfit.realTracker().classes.set(c, ClassXp.xpAt(level), true);
					DungeonProfit.saveAll();
					Messages.info(c.label + " set to level " + level + ".");
				}))));
			var stats = literal("stats").executes(x -> run(() -> DungeonProfitClient.open(new StatsScreen(-1))));
			for (int i = 0; i < StatsScreen.TABS.size(); i++) {
				int tab = i;
				stats.then(literal(StatsScreen.TABS.get(i).toLowerCase(java.util.Locale.ROOT)).executes(x -> run(() -> DungeonProfitClient.open(new StatsScreen(tab)))));
			}
			d.register(literal(name).executes(x -> run(() -> DungeonProfitClient.open(new SettingsScreen())))
					.then(classes)
					.then(stats)
					.then(literal("drops").executes(x -> run(() -> DungeonProfitClient.open(new StatsScreen(StatsScreen.DROPS)))))
					.then(literal("runs").then(argument("floor", StringArgumentType.word()).then(argument("total", IntegerArgumentType.integer(0)).executes(x -> run(() -> {
						String floor = StringArgumentType.getString(x, "floor").toUpperCase(java.util.Locale.ROOT);
						int total = IntegerArgumentType.getInteger(x, "total");
						if (!floor.matches("[FM][1-7]")) throw new IllegalArgumentException("use: runs M7 1234");
						DungeonProfit.realTracker().onCompletions(floor, total);
						DungeonProfit.saveAll();
						Messages.info("Your last " + floor + " run is number " + Fmt.grouped(total) + ".");
					})))))
					.then(literal("reset").then(literal("session").executes(x -> run(() -> {
						DungeonProfit.realTracker().resetSession();
						DungeonProfit.saveAll();
						Messages.info("Session reset.");
					}))).then(literal("total").executes(x -> run(() -> {
						DungeonProfit.realTracker().resetTotal();
						DungeonProfit.saveAll();
						Messages.info("Total reset.");
					}))))
					.then(literal("dump").executes(x -> run(() -> {
						var f = DumpWriter.write(Minecraft.getInstance());
						Messages.info(f == null ? "Dump failed (see log)" : "Dump saved: config/dungeonprofit/dumps/" + f.getFileName());
					})))
					.then(literal("pb").then(argument("floor", StringArgumentType.word()).then(argument("time", StringArgumentType.greedyString()).executes(x -> run(() -> {
						String floor = StringArgumentType.getString(x, "floor").toUpperCase(java.util.Locale.ROOT);
						String[] p = StringArgumentType.getString(x, "time").strip().split(":");
						if (!floor.matches("[FM][1-7]") || p.length != 2) throw new IllegalArgumentException("use: pb M7 3:58");
						DungeonProfit.realTracker().records.set(floor, (Long.parseLong(p[0]) * 60 + Long.parseLong(p[1])) * 1000);
						DungeonProfit.saveAll();
						Messages.info("PB saved.");
					})))))
					.then(literal("price").then(argument("item", StringArgumentType.greedyString()).executes(x -> run(() -> {
						String key = ChestParser.reward(StringArgumentType.getString(x, "item")).key();
						double v = DungeonProfit.realTracker().valuer.income(key);
						Messages.info(key + " → " + DungeonProfit.PRICES.resolveId(key) + ": " + (Double.isNaN(v) ? "no price" : Fmt.shortNumber(v)));
					}))))
					.then(literal("sim").executes(x -> run(() -> Simulation.start(false)))
							.then(literal("derpy").executes(x -> run(() -> Simulation.start(true))))
							.then(literal("stop").executes(x -> run(Simulation::stop)))));
		}
	}
}
