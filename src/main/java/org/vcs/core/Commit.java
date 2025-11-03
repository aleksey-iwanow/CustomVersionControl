package org.vcs.core;

import java.util.*;

public class Commit {
    private final String id;
    private final String message;
    private final Date timestamp;
    private final String author;
    private final Map<String, byte[]> files;
    private String parentId;

    public Commit(String message, String author, Map<String, byte[]> files) {
        this.id = generateId();
        this.message = message;
        this.author = author;
        this.files = new HashMap<>(files);
        this.timestamp = new Date();
    }

    private String generateId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    // Getters
    public String getId() { return id; }
    public String getMessage() { return message; }
    public String getAuthor() { return author; }
    public Date getTimestamp() { return timestamp; }
    public Map<String, byte[]> getFiles() { return Collections.unmodifiableMap(files); }
    public String getParentId() { return parentId; }
    public void setParentId(String parentId) { this.parentId = parentId; }

    @Override
    public String toString() {
        return String.format("%s: %s by %s", id.substring(0, 8), message, author);
    }
}