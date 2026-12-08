package com.dan.flistbox;

import javax.swing.AbstractListModel;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Standard-{@link FListModel} auf Basis von {@link AbstractListModel}.
 * Feuert korrekte {@code ListDataEvent}s, sodass die {@link FListBox} bei
 * Datenänderungen neu zeichnet.
 *
 * @param <E> Element-Typ
 * @author com.dan
 */
public class DefaultFListModel<E> extends AbstractListModel<E> implements FListModel<E> {

    private final List<E> data = new ArrayList<E>();

    public DefaultFListModel() { }

    public DefaultFListModel(Collection<? extends E> initial) {
        if (initial != null) data.addAll(initial);
    }

    @SafeVarargs
    public DefaultFListModel(E... initial) {
        if (initial != null) {
            for (E e : initial) data.add(e);
        }
    }

    // ---- ListModel ----

    @Override
    public int getSize() { return data.size(); }

    @Override
    public E getElementAt(int index) { return data.get(index); }

    // ---- FListModel ----

    @Override
    public void add(E element) {
        int i = data.size();
        data.add(element);
        fireIntervalAdded(this, i, i);
    }

    @Override
    public void add(int index, E element) {
        data.add(index, element);
        fireIntervalAdded(this, index, index);
    }

    @Override
    public void addAll(Collection<? extends E> elements) {
        if (elements == null || elements.isEmpty()) return;
        int from = data.size();
        data.addAll(elements);
        fireIntervalAdded(this, from, data.size() - 1);
    }

    @Override
    public E set(int index, E element) {
        E old = data.set(index, element);
        fireContentsChanged(this, index, index);
        return old;
    }

    @Override
    public E remove(int index) {
        E old = data.remove(index);
        fireIntervalRemoved(this, index, index);
        return old;
    }

    @Override
    public boolean remove(E element) {
        int i = data.indexOf(element);
        if (i < 0) return false;
        remove(i);
        return true;
    }

    @Override
    public void clear() {
        int n = data.size();
        if (n == 0) return;
        data.clear();
        fireIntervalRemoved(this, 0, n - 1);
    }

    @Override
    public int indexOf(E element) { return data.indexOf(element); }

    @Override
    public boolean isEmpty() { return data.isEmpty(); }
}
