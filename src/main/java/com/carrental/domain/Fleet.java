package com.carrental.domain;


import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** How many cars of each type exist. Immutable; every type must be listed. */
public final class Fleet {

    private final Map<CarType, Integer> sizes;

    public Fleet(Map<CarType, Integer> sizes) {
        Objects.requireNonNull(sizes, "sizes");
        EnumMap<CarType, Integer> copy = new EnumMap<>(CarType.class);
        for (CarType type : CarType.values()) {
            Integer size = sizes.get(type);
            if (size == null) {
                throw new IllegalArgumentException("Missing fleet size for " + type);
            }
            if (size < 0) {
                throw new IllegalArgumentException("Fleet size must be >= 0 for " + type + ", was " + size);
            }
            copy.put(type, size);
        }
        this.sizes = copy;
    }

    public int sizeOf(CarType type) {
        return sizes.get(Objects.requireNonNull(type, "type"));
    }
}
