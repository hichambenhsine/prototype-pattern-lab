package org.glsid.prototypelab.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Audit information associated with a VM template baseline or clone.
 */
public final class AuditMetadata implements Prototype<AuditMetadata> {

    private final String owner;
    private String changeTicket;
    private final Instant createdAt;
    private Instant lastModifiedAt;
    private final List<String> revisionNotes;

    public AuditMetadata(String owner, String changeTicket, Instant createdAt,
                         Instant lastModifiedAt, Collection<String> revisionNotes) {
        this.owner = ModelValidation.requireText(owner, "owner");
        this.changeTicket = ModelValidation.requireText(changeTicket, "changeTicket");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.lastModifiedAt = Objects.requireNonNull(lastModifiedAt, "lastModifiedAt must not be null");
        if (lastModifiedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("lastModifiedAt must not precede createdAt");
        }
        Objects.requireNonNull(revisionNotes, "revisionNotes must not be null");
        this.revisionNotes = new ArrayList<>(revisionNotes.size());
        for (String note : revisionNotes) {
            this.revisionNotes.add(ModelValidation.requireText(note, "revision note"));
        }
    }

    @Override
    public AuditMetadata copy() {
        return new AuditMetadata(owner, changeTicket, createdAt, lastModifiedAt, revisionNotes);
    }

    public String getOwner() {
        return owner;
    }

    public String getChangeTicket() {
        return changeTicket;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastModifiedAt() {
        return lastModifiedAt;
    }

    public List<String> getRevisionNotes() {
        return Collections.unmodifiableList(revisionNotes);
    }

    public void assignChangeTicket(String changeTicket) {
        this.changeTicket = ModelValidation.requireText(changeTicket, "changeTicket");
    }

    public void recordRevision(String note, Instant timestamp) {
        String validNote = ModelValidation.requireText(note, "note");
        Instant validTimestamp = Objects.requireNonNull(timestamp, "timestamp must not be null");
        if (validTimestamp.isBefore(lastModifiedAt)) {
            throw new IllegalArgumentException("revision timestamp must not precede the last modification");
        }
        revisionNotes.add(validNote);
        lastModifiedAt = validTimestamp;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AuditMetadata metadata)) {
            return false;
        }
        return owner.equals(metadata.owner)
                && changeTicket.equals(metadata.changeTicket)
                && createdAt.equals(metadata.createdAt)
                && lastModifiedAt.equals(metadata.lastModifiedAt)
                && revisionNotes.equals(metadata.revisionNotes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(owner, changeTicket, createdAt, lastModifiedAt, revisionNotes);
    }

    @Override
    public String toString() {
        return "AuditMetadata{owner='%s', changeTicket='%s', createdAt=%s, lastModifiedAt=%s, revisionNotes=%s}"
                .formatted(owner, changeTicket, createdAt, lastModifiedAt, revisionNotes);
    }
}
