package com.frontlinemc.content;

import java.io.File;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.Iterator;

/**
 * Path belonging to a {@link FpmFileSystem}. It delegates path math to the
 * synthetic disk path and only exists to bind the {@code fpm:} provider to it.
 */
final class FpmPath implements Path {
    private final FpmFileSystem fs;
    private final Path name;

    FpmPath(FpmFileSystem fs, Path name) {
        this.fs = fs;
        this.name = name;
    }

    private static Path plain(Path path) {
        return path instanceof FpmPath ? ((FpmPath) path).name : path;
    }

    @Override
    public FileSystem getFileSystem() {
        return this.fs;
    }

    @Override
    public boolean isAbsolute() {
        return true;
    }

    @Override
    public Path getRoot() {
        return this.name.getRoot();
    }

    @Override
    public Path getFileName() {
        return this.name.getFileName();
    }

    @Override
    public Path getParent() {
        return this.name.getParent();
    }

    @Override
    public int getNameCount() {
        return this.name.getNameCount();
    }

    @Override
    public Path getName(int index) {
        return this.name.getName(index);
    }

    @Override
    public Path subpath(int beginIndex, int endIndex) {
        return this.name.subpath(beginIndex, endIndex);
    }

    @Override
    public boolean startsWith(Path other) {
        return this.name.startsWith(plain(other));
    }

    @Override
    public boolean endsWith(Path other) {
        return this.name.endsWith(plain(other));
    }

    @Override
    public Path normalize() {
        return this;
    }

    @Override
    public Path resolve(Path other) {
        return other.toString().isEmpty() ? this : this.name.resolve(plain(other));
    }

    @Override
    public Path relativize(Path other) {
        return this.name.relativize(plain(other));
    }

    @Override
    public URI toUri() {
        return this.name.toUri();
    }

    @Override
    public Path toAbsolutePath() {
        return this;
    }

    @Override
    public Path toRealPath(LinkOption... options) {
        return this;
    }

    @Override
    public File toFile() {
        return this.name.toFile();
    }

    @Override
    public WatchKey register(WatchService watcher, WatchEvent.Kind<?>[] events, WatchEvent.Modifier... modifiers) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Iterator<Path> iterator() {
        return this.name.iterator();
    }

    @Override
    public int compareTo(Path other) {
        return this.name.compareTo(plain(other));
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof FpmPath)) {
            return false;
        }
        return ((FpmPath) obj).fs == this.fs;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this.fs);
    }

    @Override
    public String toString() {
        return this.name.toString();
    }
}
