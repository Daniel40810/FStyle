package com.dan.flistbox;

import javax.swing.ListModel;
import java.util.Collection;

/**
 * Daten-Vertrag der {@link FListBox}. Erweitert {@link ListModel} um eine
 * bequeme, veränderbare API; das {@code F}-Präfix vermeidet eine Kollision mit
 * {@code javax.swing.*}-Typen (analog zur {@code FTreeModel}-Regel des Skills).
 *
 * <p>{@link DefaultFListModel} ist die Standard-Implementierung.</p>
 *
 * @param <E> Element-Typ
 * @author com.dan
 */
public interface FListModel<E> extends ListModel<E> {

    void add(E element);

    void add(int index, E element);

    void addAll(Collection<? extends E> elements);

    E set(int index, E element);

    E remove(int index);

    boolean remove(E element);

    void clear();

    int indexOf(E element);

    boolean isEmpty();
}
