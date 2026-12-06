package org.glsid.prototypelab.model;

/**
 * Contract for objects that can create independent, deep copies of themselves.
 *
 * @param <T> the concrete prototype type returned by {@link #copy()}
 */
public interface Prototype<T> {

    /**
     * Creates an independent copy whose mutable state can be changed without
     * affecting this instance.
     *
     * @return a deep copy of this prototype
     */
    T copy();
}
