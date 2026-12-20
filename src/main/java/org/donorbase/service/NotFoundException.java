package org.donorbase.service;

/**
 * Thrown when a record asked for by id does not exist. Rendered as a friendly 404 page
 * with a way back, never as a stack trace.
 */
public class NotFoundException extends RuntimeException {

    private final String backHref;
    private final String backLabel;

    public NotFoundException(String message, String backHref, String backLabel) {
        super(message);
        this.backHref = backHref;
        this.backLabel = backLabel;
    }

    public String getBackHref() {
        return backHref;
    }

    public String getBackLabel() {
        return backLabel;
    }
}
