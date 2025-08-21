package DataModelPackage;

import java.util.AbstractList;
import java.util.Arrays;

public class ManualUserList<P> extends AbstractList<UserSearchResult> {

    private static final int DEFAULT_CAPACITY = 10;
    private UserSearchResult[] elements;
    private int size = 0;

    public ManualUserList() {
        this.elements = new UserSearchResult[DEFAULT_CAPACITY];
    }

    @Override
    public UserSearchResult get(int index) {
        if (index >= size || index < 0) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
        }
        return elements[index];
    }

    @Override
    public int size() {
        return this.size;
    }

    @Override
    public boolean add(UserSearchResult user) {
        ensureCapacity();
        elements[size] = user;
        size++;
        return true;
    }

    @Override
    public void add(int index, UserSearchResult element) {
        if (index > size || index < 0) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
        }
        ensureCapacity();
        // Shift elements to the right
        // System.arraycopy(source, srcPos, dest, destPos, length);
        int numToMove = size - index;
        if (numToMove > 0) {
            System.arraycopy(elements, index, elements, index + 1, numToMove);
        }
        elements[index] = element;
        size++;
    }

    private void ensureCapacity() {
        if (size == elements.length) {
            int newCapacity = elements.length * 2;
            elements = Arrays.copyOf(elements, newCapacity);
        }
    }
}

