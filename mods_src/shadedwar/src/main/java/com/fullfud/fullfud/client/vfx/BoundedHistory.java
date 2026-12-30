package com.fullfud.fullfud.client.vfx;

import java.util.AbstractList;
import java.util.Arrays;
import java.util.Objects;
import java.util.RandomAccess;

public final class BoundedHistory<T> extends AbstractList<T> implements RandomAccess {
   private final Object[] elements;
   private int head;
   private int size;

   public BoundedHistory(int capacity) {
      if (capacity <= 0) {
         throw new IllegalArgumentException("capacity must be positive");
      } else {
         this.elements = new Object[capacity];
      }
   }

   @Override
   public T get(int index) {
      Objects.checkIndex(index, this.size);
      return (T)this.elements[(this.head + index) % this.elements.length];
   }

   @Override
   public int size() {
      return this.size;
   }

   @Override
   public boolean add(T value) {
      if (this.size == this.elements.length) {
         this.elements[this.head] = value;
         this.head = (this.head + 1) % this.elements.length;
      } else {
         this.elements[(this.head + this.size) % this.elements.length] = value;
         this.size++;
      }

      this.modCount++;
      return true;
   }

   public void discardFirst(int count) {
      if (count >= 0 && count <= this.size) {
         for (int i = 0; i < count; i++) {
            this.elements[this.head] = null;
            this.head = (this.head + 1) % this.elements.length;
         }

         this.size -= count;
         if (count > 0) {
            this.modCount++;
         }
      } else {
         throw new IndexOutOfBoundsException(count);
      }
   }

   @Override
   public void clear() {
      Arrays.fill(this.elements, null);
      this.head = 0;
      this.size = 0;
      this.modCount++;
   }
}
