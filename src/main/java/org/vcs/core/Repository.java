package org.vcs.core;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

public class Repository {
    private final Path repoPath;
    private final Path vcsPath;

    public Repository(String path) {
        this.repoPath = Paths.get(path).toAbsolutePath();
        this.vcsPath = this.repoPath.resolve(".vcs");
    }

    public void init() {
        try {
            if (isInitialized()) {
                throw new VCSException("Repository already initialized");
            }

            Files.createDirectories(vcsPath.resolve("objects"));
            Files.createDirectories(vcsPath.resolve("refs/heads"));

            Commit initialCommit = new Commit("Initial commit", "system", new HashMap<>());
            saveCommit(initialCommit);
            updateBranch("main", initialCommit.getId());
            saveHead("main");

        } catch (IOException e) {
            throw new VCSException("Init failed", e);
        }
    }

    public Commit commit(String message, String author) {
        try {
            if (!isInitialized()) {
                throw new VCSException("Repository not initialized");
            }

            Map<String, byte[]> currentFiles = scanFiles();
            if (currentFiles.isEmpty()) {
                throw new VCSException("No files to commit");
            }

            String parentId = getCurrentCommitId();
            Commit commit = new Commit(message, author, currentFiles);
            commit.setParentId(parentId);

            saveCommit(commit);
            updateBranch(getCurrentBranch(), commit.getId());

            return commit;

        } catch (IOException e) {
            throw new VCSException("Commit failed", e);
        }
    }

    public List<Commit> getHistory() {
        try {
            List<Commit> history = new ArrayList<>();
            String commitId = getCurrentCommitId();

            while (commitId != null) {
                Commit commit = loadCommit(commitId);
                if (commit == null) break;

                history.add(commit);
                commitId = commit.getParentId();
            }

            return history;

        } catch (IOException e) {
            throw new VCSException("History retrieval failed", e);
        }
    }

    public void checkout(String commitId) {
        try {
            Commit commit = loadCommit(commitId);
            if (commit == null) {
                throw new VCSException("Commit not found: " + commitId);
            }

            clearWorkingDirectory();

            for (Map.Entry<String, byte[]> entry : commit.getFiles().entrySet()) {
                Path filePath = repoPath.resolve(entry.getKey());
                Files.createDirectories(filePath.getParent());
                Files.write(filePath, entry.getValue());
            }

        } catch (IOException e) {
            throw new VCSException("Checkout failed", e);
        }
    }

    // Private methods
    private boolean isInitialized() {
        return Files.exists(vcsPath);
    }

    private Map<String, byte[]> scanFiles() throws IOException {
        if (!Files.exists(repoPath)) {
            return new HashMap<>();
        }

        Map<String, byte[]> files = new HashMap<>();
        Files.walk(repoPath)
                .filter(path -> !path.startsWith(vcsPath))
                .filter(Files::isRegularFile)
                .forEach(path -> {
                    try {
                        String relativePath = repoPath.relativize(path).toString();
                        byte[] content = Files.readAllBytes(path);
                        files.put(relativePath, content);
                    } catch (IOException e) {
                        // Skip files that can't be read
                    }
                });

        return files;
    }

    private void clearWorkingDirectory() throws IOException {
        if (!Files.exists(repoPath)) return;

        List<Path> paths = Files.walk(repoPath)
                .filter(path -> !path.equals(repoPath) && !path.startsWith(vcsPath))
                .collect(Collectors.toList());

        // Sort in reverse order to delete files before directories
        paths.sort(Comparator.reverseOrder());

        for (Path path : paths) {
            Files.deleteIfExists(path);
        }
    }

    private void saveCommit(Commit commit) throws IOException {
        Path commitFile = vcsPath.resolve("objects").resolve(commit.getId());

        StringBuilder content = new StringBuilder();
        content.append(commit.getId()).append("\n");
        content.append(commit.getParentId() != null ? commit.getParentId() : "").append("\n");
        content.append(commit.getMessage()).append("\n");
        content.append(commit.getAuthor()).append("\n");
        content.append(commit.getTimestamp().getTime()).append("\n");

        for (Map.Entry<String, byte[]> entry : commit.getFiles().entrySet()) {
            content.append(entry.getKey())
                    .append("|")
                    .append(Base64.getEncoder().encodeToString(entry.getValue()))
                    .append("\n");
        }

        Files.write(commitFile, content.toString().getBytes());
    }

    private Commit loadCommit(String commitId) throws IOException {
        Path commitFile = vcsPath.resolve("objects").resolve(commitId);
        if (!Files.exists(commitFile)) return null;

        List<String> lines = Files.readAllLines(commitFile);
        if (lines.size() < 5) return null;

        String id = lines.get(0);
        String parentId = lines.get(1).isEmpty() ? null : lines.get(1);
        String message = lines.get(2);
        String author = lines.get(3);
        Date timestamp = new Date(Long.parseLong(lines.get(4)));

        Map<String, byte[]> files = new HashMap<>();
        for (int i = 5; i < lines.size(); i++) {
            String[] parts = lines.get(i).split("\\|", 2);
            if (parts.length == 2) {
                files.put(parts[0], Base64.getDecoder().decode(parts[1]));
            }
        }

        Commit commit = new Commit(message, author, files);
        commit.setParentId(parentId);
        return commit;
    }

    private String getCurrentCommitId() throws IOException {
        Path branchFile = vcsPath.resolve("refs/heads").resolve(getCurrentBranch());
        if (!Files.exists(branchFile)) return null;
        return new String(Files.readAllBytes(branchFile)).trim();
    }

    private String getCurrentBranch() throws IOException {
        Path headFile = vcsPath.resolve("HEAD");
        if (!Files.exists(headFile)) return "main";
        return new String(Files.readAllBytes(headFile)).trim();
    }

    private void updateBranch(String branch, String commitId) throws IOException {
        Files.write(vcsPath.resolve("refs/heads").resolve(branch), commitId.getBytes());
    }

    private void saveHead(String branch) throws IOException {
        Files.write(vcsPath.resolve("HEAD"), branch.getBytes());
    }
}