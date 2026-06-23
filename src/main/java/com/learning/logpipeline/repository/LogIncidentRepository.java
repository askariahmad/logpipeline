package com.learning.logpipeline.repository;

import com.learning.logpipeline.domain.LogIncident;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface LogIncidentRepository extends MongoRepository<LogIncident,String> {
    Optional<LogIncident> findByStructuralFingerprintAndTicketStatus(String structuralFingerprint, String ticketStatus);
}
