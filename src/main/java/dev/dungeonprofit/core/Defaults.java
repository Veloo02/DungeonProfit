package dev.dungeonprofit.core;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;

/** Geladene Dateien reparieren: Felder, in denen „null“ steht, bekommen den Standardwert der Klasse, leere Einträge in Listen fallen weg. */
public final class Defaults {
	private Defaults() {
	}

	public static <T> T fill(T o) {
		if (o == null) return null;
		try {
			var make = o.getClass().getDeclaredConstructor();
			make.setAccessible(true);
			Object fresh = make.newInstance();
			for (Field f : o.getClass().getDeclaredFields()) {
				if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
				f.setAccessible(true);
				if (f.get(o) == null) f.set(o, f.get(fresh));
				elements(f.get(o));
			}
		} catch (ReflectiveOperationException e) {
			// Klasse ohne leeren Konstruktor: so lassen
		}
		return o;
	}

	/** Inhalt von Listen und Maps, auch wenn sie ineinander stecken. */
	private static void elements(Object o) {
		Collection<?> inner = o instanceof Collection<?> c ? c : o instanceof Map<?, ?> m ? m.values() : null;
		if (inner == null) return;
		inner.removeIf(Objects::isNull);
		for (Object e : inner)
			if (e.getClass().getName().startsWith("dev.dungeonprofit") && !e.getClass().isEnum()) fill(e);
			else elements(e);
	}
}
