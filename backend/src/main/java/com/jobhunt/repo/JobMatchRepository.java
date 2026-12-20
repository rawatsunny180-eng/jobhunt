package com.jobhunt.repo;

import com.jobhunt.model.JobMatch;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface JobMatchRepository extends JpaRepository<JobMatch, Long> {
    Optional<JobMatch> findByUserIdAndJobId(Long userId, Long jobId);
    Optional<JobMatch> findByIdAndUserId(Long id, Long userId);

    // "join fetch" loads each match together with its job in one query.
    @Query("select m from JobMatch m join fetch m.job where m.userId = :userId and m.hidden = false order by m.score desc, m.id desc")
    List<JobMatch> findVisible(Long userId);

    // Jobs this user already has (or dismissed), so the agent doesn't spend calls on them again.
    @Query("select m.job.id from JobMatch m where m.userId = :userId")
    List<Long> findJobIds(Long userId);
}
