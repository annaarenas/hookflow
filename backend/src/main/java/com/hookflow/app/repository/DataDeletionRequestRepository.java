package com.hookflow.app.repository;

import com.hookflow.app.model.DataDeletionRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DataDeletionRequestRepository extends JpaRepository<DataDeletionRequest, Long> {

    Optional<DataDeletionRequest> findByConfirmationCode(String confirmationCode);
}
