package org.example.siteback.repositories;

import org.example.siteback.models.TStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface TStatusRepository extends JpaRepository<TStatus, Integer>, JpaSpecificationExecutor<TStatus> {
	java.util.Optional<TStatus> findByNom(String nom);
}
