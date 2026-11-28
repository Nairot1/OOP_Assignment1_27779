package com.auca.interfaces;

/** Anything that has a unique id, a human readable name and an active flag. */
public interface Identifiable {
    String getId();

    String getDisplayName();

    boolean isActive();
}
