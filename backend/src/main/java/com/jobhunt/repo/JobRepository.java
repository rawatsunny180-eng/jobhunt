package com.jobhunt.repo;

import com.jobhunt.model.Job;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobRepository extends JpaRepository<Job, Long> {
    Optional<Job> findBySourceAndExternalId(String source, String externalId);
}
