package org.vcs.core;

public class VCSException extends RuntimeException {
    public VCSException(String message) {
        super(message);
    }
    public VCSException(String message, Throwable cause) {
        super(message, cause);
    }
}
