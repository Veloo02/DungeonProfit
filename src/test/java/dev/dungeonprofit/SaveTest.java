package dev.dungeonprofit;

import dev.dungeonprofit.core.SaveQueue;
import dev.dungeonprofit.core.log.ChestEntry;
import dev.dungeonprofit.core.log.RunEntry;
import dev.dungeonprofit.core.rtca.DungeonClass;
import dev.dungeonprofit.core.run.Stats;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;

class SaveTest {
	@TempDir
	Path dir;
	final List<Exception> errors = new ArrayList<>();
	final SaveQueue q = new SaveQueue((f, e) -> errors.add(e));

	@Test
	void newestContentWins() throws Exception {
		CountDownLatch hold = new CountDownLatch(1);
		q.put(dir.resolve("block.json"), () -> {
			try {
				hold.await();
			} catch (InterruptedException ignored) {
			}
			return "x";
		});
		Path f = dir.resolve("sub/a.json");
		int[] built = {0};
		for (int i = 0; i < 100; i++) {
			int n = i;
			q.put(f, () -> {
				built[0]++;
				return "ä" + n;
			});
		}
		hold.countDown();
		q.flush();
		assertEquals("ä99", Files.readString(f));
		assertEquals(1, built[0]); // die 99 überholten Stände kosten nichts
		assertTrue(errors.isEmpty());
		assertFalse(Files.exists(dir.resolve("sub/a.json.tmp")));
	}

	@Test
	void unchangedFileIsNotWritten() throws Exception {
		Path f = dir.resolve("a.json");
		q.put(f, () -> "same");
		q.flush();
		FileTime old = FileTime.fromMillis(1_000_000);
		Files.setLastModifiedTime(f, old);
		q.put(f, () -> "same");
		q.flush();
		assertEquals(old, Files.getLastModifiedTime(f));
		q.put(f, () -> "diff");
		q.flush();
		assertEquals("diff", Files.readString(f));
	}

	@Test
	void errorDoesNotStopTheQueue() throws Exception {
		q.put(dir.resolve("bad.json"), () -> {
			throw new IllegalStateException("x");
		});
		q.put(dir.resolve("good.json"), () -> "ok");
		q.flush();
		assertEquals(1, errors.size());
		assertEquals("ok", Files.readString(dir.resolve("good.json")));
	}

	/** Die Kopie fürs Speichern enthält jedes Feld, und Änderungen am Original erreichen sie nicht. */
	@Test
	void copyIsCompleteAndIndependent() throws Exception {
		Stats s = new Stats();
		// jedes Feld auf einen Wert setzen, der nicht der Standard ist: ein neues, in copy() vergessenes Feld fällt hier auf
		int n = 1;
		for (Field f : Stats.class.getDeclaredFields()) {
			if (Modifier.isStatic(f.getModifiers())) continue;
			f.setAccessible(true);
			if (f.getType() == long.class) f.setLong(s, n++);
			else if (f.getType() == int.class) f.setInt(s, n++);
			else if (f.getType() == double.class) f.setDouble(s, n++);
			else if (f.getType() == boolean.class) f.setBoolean(s, true);
			else if (f.getType() == String.class) f.set(s, "M7");
		}
		s.xp.put(DungeonClass.MAGE, 5d);
		Stats.Floor fl = new Stats.Floor();
		fl.runs = 1;
		fl.sPlus = 2;
		fl.failed = 3;
		fl.sumMs = 4;
		fl.bestMs = 5;
		s.floors.put("M7", fl);
		s.addDrop("Handle", 1, 9);
		s.unpriced.put("Foo", 2L);
		s.runLog.add(new RunEntry());
		ChestEntry e = new ChestEntry();
		n = 1;
		for (Class<?> c : List.of(ChestEntry.class, ChestEntry.Drop.class)) {
			Object o = c == ChestEntry.class ? e : new ChestEntry.Drop();
			for (Field f : c.getDeclaredFields()) {
				if (f.getType() == long.class) f.setLong(o, n++);
				else if (f.getType() == int.class) f.setInt(o, n++);
				else if (f.getType() == double.class) f.setDouble(o, n++);
				else if (f.getType() == boolean.class) f.setBoolean(o, !f.getBoolean(o));
				else if (f.getType() == String.class) f.set(o, "s" + n++);
			}
			if (o instanceof ChestEntry.Drop d) e.drops.add(d);
		}
		s.chestLog.add(e);
		var gson = new com.google.gson.Gson();
		String before = gson.toJson(s);
		Stats copy = s.copy();
		assertEquals(before, gson.toJson(copy));
		s.runMs++;
		s.floors.get("M7").runs++;
		s.drops.get("Handle").coins++;
		s.xp.clear();
		s.unpriced.clear();
		s.runLog.clear();
		e.keyCost++;
		e.drops.getFirst().amount++;
		e.drops.clear();
		assertEquals(before, gson.toJson(copy));
	}
}
