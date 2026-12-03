package com.michaelsebero.embeddiumlegacy.extra.util;

import java.util.AbstractMap;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collector;
import java.util.stream.Collectors;

/**
 * The few post-Java-8 library conveniences the Extra code relies on.
 * <p>
 * The Extra sources were written for Java 25 on Cleanroom. This module has to compile with {@code release = 8} (Forge
 * 1.12.2 runs on Java 8), where {@code List.of}, {@code Map.entry}, {@code Stream.toList}, {@code Math.clamp} and
 * friends do not exist, and unlike {@code :common} it is not run through JVMDowngrader. Behaviour matches the JDK
 * methods that were replaced, including immutability of the returned collections.
 */
public final class Jdk {

    private Jdk() {}

    @SafeVarargs
    public static <T> List<T> listOf(T... items) {
        for (T item : items) {
            java.util.Objects.requireNonNull(item);
        }
        return Collections.unmodifiableList(Arrays.asList(items.clone()));
    }

    public static <T> List<T> copyOf(Collection<? extends T> items) {
        return Collections.unmodifiableList(new java.util.ArrayList<>(items));
    }

    public static <T> Collector<T, ?, List<T>> toList() {
        return Collectors.collectingAndThen(Collectors.toList(), Collections::unmodifiableList);
    }

    public static <K, V> Map.Entry<K, V> entry(K key, V value) {
        return new AbstractMap.SimpleImmutableEntry<>(java.util.Objects.requireNonNull(key), java.util.Objects.requireNonNull(value));
    }

    @SafeVarargs
    public static <K, V> Map<K, V> ofEntries(Map.Entry<? extends K, ? extends V>... entries) {
        Map<K, V> map = new LinkedHashMap<>();
        for (Map.Entry<? extends K, ? extends V> entry : entries) {
            if (map.put(entry.getKey(), entry.getValue()) != null) {
                throw new IllegalArgumentException("duplicate key: " + entry.getKey());
            }
        }
        return Collections.unmodifiableMap(map);
    }

    public static <T> T requireNonNullElse(T value, T fallback) {
        return value != null ? value : java.util.Objects.requireNonNull(fallback, "defaultObj");
    }

    public static int clamp(long value, int min, int max) {
        if (min > max) {
            throw new IllegalArgumentException(min + " > " + max);
        }
        return (int) Math.min(max, Math.max(value, min));
    }

    public static double clamp(double value, double min, double max) {
        if (!(min <= max)) {
            throw new IllegalArgumentException(min + " > " + max);
        }
        return Math.min(max, Math.max(value, min));
    }

    public static float clamp(float value, float min, float max) {
        if (!(min <= max)) {
            throw new IllegalArgumentException(min + " > " + max);
        }
        return Math.min(max, Math.max(value, min));
    }

    public static byte[] readAllBytes(java.io.InputStream stream) throws java.io.IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(Math.max(32, stream.available()));
        byte[] chunk = new byte[8192];
        for (int read; (read = stream.read(chunk)) != -1; ) {
            out.write(chunk, 0, read);
        }
        return out.toByteArray();
    }

    public static boolean isBlank(String string) {
        for (int i = 0; i < string.length(); i++) {
            if (!Character.isWhitespace(string.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
