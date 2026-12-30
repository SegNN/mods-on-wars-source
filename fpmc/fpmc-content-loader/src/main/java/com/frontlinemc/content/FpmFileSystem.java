package com.frontlinemc.content;

import java.io.IOException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.channels.ClosedChannelException;
import java.nio.channels.NonWritableChannelException;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.AccessDeniedException;
import java.nio.file.AccessMode;
import java.nio.file.CopyOption;
import java.nio.file.DirectoryStream;
import java.nio.file.FileStore;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NotDirectoryException;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.ProviderMismatchException;
import java.nio.file.ReadOnlyFileSystemException;
import java.nio.file.StandardOpenOption;
import java.nio.file.WatchService;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.FileAttributeView;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.UserPrincipalLookupService;
import java.nio.file.spi.FileSystemProvider;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Read-only {@link FileSystem} exposing a decrypted {@code .fpm} container as a
 * single regular file. The provider scheme is {@code fpm}.
 */
final class FpmFileSystem extends FileSystem {
    private final Provider provider;

    private FpmFileSystem(FpmFile file) {
        this.provider = new Provider(this, file);
    }

    static Path pathOf(FpmFile file) {
        Path syntheticPath = file.disk.resolveSibling(file.header.jarName).toAbsolutePath().normalize();
        return new FpmPath(new FpmFileSystem(file), syntheticPath);
    }

    @Override
    public FileSystemProvider provider() {
        return this.provider;
    }

    @Override
    public void close() {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean isOpen() {
        return true;
    }

    @Override
    public boolean isReadOnly() {
        return true;
    }

    @Override
    public String getSeparator() {
        return FileSystems.getDefault().getSeparator();
    }

    @Override
    public Iterable<Path> getRootDirectories() {
        return List.of();
    }

    @Override
    public Iterable<FileStore> getFileStores() {
        return List.of();
    }

    @Override
    public Set<String> supportedFileAttributeViews() {
        return Set.of("basic");
    }

    @Override
    public Path getPath(String first, String... more) {
        return FileSystems.getDefault().getPath(first, more);
    }

    @Override
    public PathMatcher getPathMatcher(String syntaxAndPattern) {
        return FileSystems.getDefault().getPathMatcher(syntaxAndPattern);
    }

    @Override
    public UserPrincipalLookupService getUserPrincipalLookupService() {
        throw new UnsupportedOperationException();
    }

    @Override
    public WatchService newWatchService() {
        throw new UnsupportedOperationException();
    }

    private static final class Provider extends FileSystemProvider {
        private final FpmFileSystem fs;
        private final FpmFile file;

        Provider(FpmFileSystem fs, FpmFile file) {
            this.fs = fs;
            this.file = file;
        }

        private void own(Path path) {
            if (path.getFileSystem() != this.fs) {
                throw new ProviderMismatchException();
            }
        }

        @Override
        public String getScheme() {
            return "fpm";
        }

        @Override
        public FileSystem newFileSystem(URI uri, Map<String, ?> env) {
            throw new UnsupportedOperationException();
        }

        @Override
        public FileSystem getFileSystem(URI uri) {
            throw new FileSystemNotFoundException();
        }

        @Override
        public Path getPath(URI uri) {
            throw new FileSystemNotFoundException();
        }

        @Override
        public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options,
                                                  FileAttribute<?>... attrs) {
            this.own(path);
            for (OpenOption option : options) {
                if (option == StandardOpenOption.READ) {
                    continue;
                }
                throw new ReadOnlyFileSystemException();
            }
            return new Channel(this.file);
        }

        @Override
        public DirectoryStream<Path> newDirectoryStream(Path path, DirectoryStream.Filter<? super Path> filter)
                throws IOException {
            throw new NotDirectoryException(path.toString());
        }

        @Override
        public void createDirectory(Path path, FileAttribute<?>... attrs) {
            throw new ReadOnlyFileSystemException();
        }

        @Override
        public void delete(Path path) {
            throw new ReadOnlyFileSystemException();
        }

        @Override
        public void copy(Path source, Path target, CopyOption... options) {
            throw new ReadOnlyFileSystemException();
        }

        @Override
        public void move(Path source, Path target, CopyOption... options) {
            throw new ReadOnlyFileSystemException();
        }

        @Override
        public boolean isSameFile(Path path, Path other) {
            return path.equals(other);
        }

        @Override
        public boolean isHidden(Path path) {
            return false;
        }

        @Override
        public FileStore getFileStore(Path path) throws IOException {
            return Files.getFileStore(this.file.disk);
        }

        @Override
        public void checkAccess(Path path, AccessMode... modes) throws IOException {
            this.own(path);
            for (AccessMode mode : modes) {
                if (mode == AccessMode.READ) {
                    continue;
                }
                throw new AccessDeniedException(path.toString());
            }
        }

        @Override
        public <V extends FileAttributeView> V getFileAttributeView(Path path, Class<V> type,
                                                                   LinkOption... options) {
            this.own(path);
            if (type != BasicFileAttributeView.class) {
                return null;
            }
            return type.cast(new BasicFileAttributeView() {
                @Override
                public String name() {
                    return "basic";
                }

                @Override
                public BasicFileAttributes readAttributes() throws IOException {
                    return Provider.this.attributes();
                }

                @Override
                public void setTimes(FileTime lastModifiedTime, FileTime lastAccessTime, FileTime createTime) {
                    throw new ReadOnlyFileSystemException();
                }
            });
        }

        @Override
        public <A extends BasicFileAttributes> A readAttributes(Path path, Class<A> type, LinkOption... options)
                throws IOException {
            this.own(path);
            if (type != BasicFileAttributes.class) {
                throw new UnsupportedOperationException(type.getName());
            }
            return type.cast(this.attributes());
        }

        @Override
        public Map<String, Object> readAttributes(Path path, String attributes, LinkOption... options)
                throws IOException {
            this.own(path);
            BasicFileAttributes basic = this.attributes();
            Map<String, Object> values = new HashMap<>();
            values.put("size", basic.size());
            values.put("lastModifiedTime", basic.lastModifiedTime());
            values.put("lastAccessTime", basic.lastAccessTime());
            values.put("creationTime", basic.creationTime());
            values.put("isRegularFile", true);
            values.put("isDirectory", false);
            values.put("isSymbolicLink", false);
            values.put("isOther", false);

            String names = attributes.startsWith("basic:") ? attributes.substring(6) : attributes;
            if (names.equals("*")) {
                return values;
            }
            Map<String, Object> result = new HashMap<>();
            for (String name : names.split(",")) {
                if (!values.containsKey(name)) {
                    throw new IllegalArgumentException(name);
                }
                result.put(name, values.get(name));
            }
            return result;
        }

        @Override
        public void setAttribute(Path path, String attribute, Object value, LinkOption... options) {
            throw new ReadOnlyFileSystemException();
        }

        private BasicFileAttributes attributes() throws IOException {
            BasicFileAttributes diskAttributes = Files.readAttributes(this.file.disk, BasicFileAttributes.class);
            return new BasicFileAttributes() {
                @Override
                public FileTime lastModifiedTime() {
                    return diskAttributes.lastModifiedTime();
                }

                @Override
                public FileTime lastAccessTime() {
                    return diskAttributes.lastAccessTime();
                }

                @Override
                public FileTime creationTime() {
                    return diskAttributes.creationTime();
                }

                @Override
                public boolean isRegularFile() {
                    return true;
                }

                @Override
                public boolean isDirectory() {
                    return false;
                }

                @Override
                public boolean isSymbolicLink() {
                    return false;
                }

                @Override
                public boolean isOther() {
                    return false;
                }

                @Override
                public long size() {
                    return Provider.this.file.header.plainSize;
                }

                @Override
                public Object fileKey() {
                    return null;
                }
            };
        }
    }

    private static final class Channel implements SeekableByteChannel {
        private final FpmFile file;
        private long position;
        private boolean open = true;

        Channel(FpmFile file) {
            this.file = file;
        }

        private void check() throws ClosedChannelException {
            if (!this.open) {
                throw new ClosedChannelException();
            }
        }

        @Override
        public synchronized int read(ByteBuffer destination) throws IOException {
            this.check();
            int read = this.file.read(this.position, destination);
            if (read > 0) {
                this.position += read;
            }
            return read;
        }

        @Override
        public synchronized long position() throws IOException {
            this.check();
            return this.position;
        }

        @Override
        public synchronized SeekableByteChannel position(long newPosition) throws IOException {
            this.check();
            if (newPosition < 0L) {
                throw new IllegalArgumentException();
            }
            this.position = newPosition;
            return this;
        }

        @Override
        public long size() throws IOException {
            this.check();
            return this.file.header.plainSize;
        }

        @Override
        public boolean isOpen() {
            return this.open;
        }

        @Override
        public synchronized void close() {
            this.open = false;
        }

        @Override
        public int write(ByteBuffer source) {
            throw new NonWritableChannelException();
        }

        @Override
        public SeekableByteChannel truncate(long size) {
            throw new NonWritableChannelException();
        }
    }
}
