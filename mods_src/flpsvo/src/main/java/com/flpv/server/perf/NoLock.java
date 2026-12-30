package com.flpv.server.perf;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock.ReadLock;
import java.util.concurrent.locks.ReentrantReadWriteLock.WriteLock;

public final class NoLock extends ReentrantReadWriteLock {
   public static final NoLock NONE = new NoLock();
   private final ReadLock read = new NoLock.Read(this);
   private final WriteLock write = new NoLock.Write(this);

   private NoLock() {
   }

   @Override
   public ReadLock readLock() {
      return this.read;
   }

   @Override
   public WriteLock writeLock() {
      return this.write;
   }

   private static final class Read extends ReadLock {
      Read(ReentrantReadWriteLock var1) {
         super(var1);
      }

      @Override
      public void lock() {
      }

      @Override
      public void lockInterruptibly() {
      }

      @Override
      public boolean tryLock() {
         return true;
      }

      @Override
      public boolean tryLock(long var1, TimeUnit var3) {
         return true;
      }

      @Override
      public void unlock() {
      }
   }

   private static final class Write extends WriteLock {
      Write(ReentrantReadWriteLock var1) {
         super(var1);
      }

      @Override
      public void lock() {
      }

      @Override
      public void lockInterruptibly() {
      }

      @Override
      public boolean tryLock() {
         return true;
      }

      @Override
      public boolean tryLock(long var1, TimeUnit var3) {
         return true;
      }

      @Override
      public void unlock() {
      }
   }
}
