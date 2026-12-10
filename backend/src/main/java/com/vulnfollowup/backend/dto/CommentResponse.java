package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.model.Comment;

import java.time.Instant;

public record CommentResponse(Long id, String autor, Instant fecha, String texto, String evidencia) {

    public static CommentResponse of(Comment c) {
        return new CommentResponse(c.getId(), c.getAuthor().getUsername(), c.getCreatedAt(),
                c.getText(), c.getEvidence());
    }
}
