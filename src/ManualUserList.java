import java.util.AbstractList;
import java.util.Arrays;
import java.util.List;

/**
 * A manual implementation of a dynamic array that fully implements the 
 * java.util.List interface by extending java.util.AbstractList.
 *
 * By extending AbstractList, we only need to implement the core methods
 * like get(), size(), and add(), and we get methods like iterator(), 
 * contains(), indexOf(), etc., for free.
 */
public class ManualUserList extends AbstractList<UserSearchResult> {

    private static final int DEFAULT_CAPACITY = 10;
    private UserSearchResult[] elements;

    // We no longer need a separate size field because AbstractList
    // provides a protected one named 'modCount', but managing our own
    // 'size' is often clearer for learning purposes. Let's stick with our own.
    private int size = 0;

    /**
     * Constructor to initialize with a default capacity.
     */
    public ManualUserList() {
        this.elements = new UserSearchResult[DEFAULT_CAPACITY];
    }
    /**
     * Returns the element at the specified position in this list.
     * This is a required method when extending AbstractList.
     *
     * @param index index of the element to return
     * @return the element at the specified position in this list
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    @Override
    public UserSearchResult get(int index) {
        if (index >= size || index < 0) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
        }
        return elements[index];
    }

    /**
     * Returns the number of elements in this list.
     * This is a required method when extending AbstractList.
     *
     * @return the number of elements in this list
     */
    @Override
    public int size() {
        return this.size;
    }

    // -----------------------------------------------------------------------
    // SECTION 2: Overriding Methods to Make the List MODIFIABLE (Writable)
    // -----------------------------------------------------------------------
    
    /**
     * Appends the specified element to the end of this list.
     * We override this method to provide our own implementation.
     * The default one in AbstractList would throw an UnsupportedOperationException.
     * * @param user element to be appended to this list
     * @return true (as specified by Collection.add)
     */
    @Override
    public boolean add(UserSearchResult user) {
        ensureCapacity();
        elements[size] = user;
        size++;
        return true;
    }

    /**
     * Inserts the specified element at the specified position in this list.
     * Shifts the element currently at that position (if any) and any
     * subsequent elements to the right.
     *
     * We must override this to make our list fully modifiable. AbstractList's
     * version throws an exception.
     *
     * @param index index at which the specified element is to be inserted
     * @param element element to be inserted
     * @throws IndexOutOfBoundsException if the index is out of range
     */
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


    // --------------------------------------------------------------------
    // SECTION 3: Private Helper Methods
    // --------------------------------------------------------------------

    /**
     * Private helper method to grow the internal array when it's full.
     */
    private void ensureCapacity() {
        if (size == elements.length) {
            int newCapacity = elements.length * 2;
            elements = Arrays.copyOf(elements, newCapacity);
        }
    }
}
