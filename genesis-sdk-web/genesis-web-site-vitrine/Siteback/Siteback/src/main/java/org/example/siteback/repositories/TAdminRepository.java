package org.example.siteback.repositories;

import org.example.siteback.models.TAdmin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface TAdminRepository extends JpaRepository<TAdmin, Integer>, JpaSpecificationExecutor<TAdmin> {
	java.util.Optional<TAdmin> findByEmailIgnoreCase(String email);
}
