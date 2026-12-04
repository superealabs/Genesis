package org.example.siteback.repositories;

import org.example.siteback.models.TLangue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface TLangueRepository extends JpaRepository<TLangue, Integer>, JpaSpecificationExecutor<TLangue> {
	java.util.Optional<TLangue> findByNomIgnoreCase(String nom);
}
