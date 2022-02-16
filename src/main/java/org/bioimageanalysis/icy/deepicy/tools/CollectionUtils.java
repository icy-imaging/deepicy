package org.bioimageanalysis.icy.deepicy.tools;

import java.util.Map.Entry;

/**
 * Utility class providing functions to handle collections and their structures.
 * 
 * @author Daniel Felipe Gonzalez Obando
 */
public class CollectionUtils
{

    /**
     * Creates a immutable pair structure based on the interface {@link Entry}.
     * 
     * @param <T>
     *        Type of the elements in the pair.
     * @param v1
     *        First element (Key).
     * @param v2
     *        Second element (Value).
     * @return The created pair entry.
     */
    public static <T> Entry<T, T> createPair(T v1, T v2)
    {
        return createEntry(v1, v2);
    }

    /**
     * Creates an immutable {@link Entry} instance. This means that the {@link Entry#setValue(Object)} method will always throw an
     * {@link IllegalArgumentException}.
     * 
     * @param <K>
     *        Type of the key element in the entry.
     * @param <V>
     *        Type of the value element in the entry.
     * @param k
     *        Key element.
     * @param v
     *        Value element.
     * @return The created entry.
     */
    public static <K, V> Entry<K, V> createEntry(K key, V value)
    {
        return new Entry<K, V>()
        {
            @Override
            public K getKey()
            {
                return key;
            }

            @Override
            public V getValue()
            {
                return value;
            }

            @Override
            public V setValue(V value)
            {
                throw new IllegalArgumentException("Immutable entry");
            }

            @Override
            public String toString()
            {
                return "(" + getKey() + ", " + getValue() + ")";
            }
        };
    }

}
