package com.jobhunt.repo;

import com.jobhunt.model.RunStep;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RunStepRepository extends JpaRepository<RunStep, Long> {
    List<RunStep> findByRunIdOrderById(Long runId);
}
