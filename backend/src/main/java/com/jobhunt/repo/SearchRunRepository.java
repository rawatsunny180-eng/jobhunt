package com.jobhunt.repo;

import com.jobhunt.model.RunStatus;
import com.jobhunt.model.SearchRun;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data writes the SQL from the method name.
public interface SearchRunRepository extends JpaRepository<SearchRun, Long> {
    Optional<SearchRun> findByIdAndUserId(Long id, Long userId);
    Optional<SearchRun> findFirstByUserIdOrderByIdDesc(Long userId);
    boolean existsByUserIdAndStatus(Long userId, RunStatus status);
    List<SearchRun> findByStatus(RunStatus status);
}
