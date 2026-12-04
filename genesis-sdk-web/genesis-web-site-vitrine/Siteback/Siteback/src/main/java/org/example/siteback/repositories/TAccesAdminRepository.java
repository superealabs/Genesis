package org.example.siteback.repositories;

import org.example.siteback.models.TAccesAdmin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface TAccesAdminRepository extends JpaRepository<TAccesAdmin, Integer>, JpaSpecificationExecutor<TAccesAdmin> {

}
