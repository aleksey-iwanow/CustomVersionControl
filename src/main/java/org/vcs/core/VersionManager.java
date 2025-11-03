package org.vcs.core;

import java.util.List;

public class VersionManager {
    private final Repository repository;

    public VersionManager(String repoPath) {
        this.repository = new Repository(repoPath);
    }

    public void init() {
        repository.init();
        System.out.println("Initialized empty VCS repository");
    }

    public void commit(String message, String author) {
        Commit commit = repository.commit(message, author);
        System.out.println("Committed: " + commit);
    }

    public void log() {
        List<Commit> history = repository.getHistory();
        if (history.isEmpty()) {
            System.out.println("No commits yet");
            return;
        }

        System.out.println("Commit History:");
        for (Commit commit : history) {
            System.out.println("  " + commit);
        }
    }

    public void status() {
        try {
            List<Commit> history = repository.getHistory();
            if (history.isEmpty()) {
                System.out.println("No commits yet");
            } else {
                System.out.println("Latest commit: " + history.get(0));
            }
        } catch (Exception e) {
            System.out.println("Repository not initialized");
        }
    }

    public void checkout(String commitId) {
        repository.checkout(commitId);
        System.out.println("Checked out to: " + commitId);
    }
}