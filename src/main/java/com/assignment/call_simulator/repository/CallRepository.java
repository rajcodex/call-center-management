package com.assignment.call_simulator.repository;


import com.assignment.call_simulator.entity.Call;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CallRepository extends JpaRepository<Call, Long> {

    Optional<Call> findByRunIdAndCallId(
            String runId,
            String callId
    );

    List<Call> findAllByRunId(String runId);
}