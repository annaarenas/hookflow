package com.hookflow.app.repository;

import com.hookflow.app.model.ConnectedInstagramAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ConnectedInstagramAccountRepository extends JpaRepository<ConnectedInstagramAccount, Long> {

    Optional<ConnectedInstagramAccount> findByInstagramUserId(String instagramUserId);
}
