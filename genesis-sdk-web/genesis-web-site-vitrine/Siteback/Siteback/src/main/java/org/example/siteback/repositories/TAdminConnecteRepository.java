package org.example.siteback.repositories;

import org.example.siteback.models.TAdminConnecte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface TAdminConnecteRepository extends JpaRepository<TAdminConnecte, Integer>, JpaSpecificationExecutor<TAdminConnecte> {
	java.util.Optional<TAdminConnecte> findByTokenConfirmation(String tokenConfirmation);
	java.util.Optional<TAdminConnecte> findByTokenSession(String tokenSession);
}
