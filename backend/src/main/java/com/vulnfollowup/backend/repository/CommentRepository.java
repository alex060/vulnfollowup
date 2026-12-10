package com.vulnfollowup.backend.repository;

import com.vulnfollowup.backend.model.Comment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @EntityGraph(attributePaths = "author")
    List<Comment> findByVulnerabilityIdOrderByCreatedAtAscIdAsc(String vulnerabilityId);
}
