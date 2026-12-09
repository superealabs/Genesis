package org.example.siteback.repositories;

import java.util.Optional;

import org.example.siteback.models.TParametrageDuree;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TParametrageDureeRepository extends JpaRepository<TParametrageDuree, Integer> {
	Optional<TParametrageDuree> findByCode(String code);
}
