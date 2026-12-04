package org.example.siteback.repositories;

import org.example.siteback.models.TTraceModifAdmin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface TTraceModifAdminRepository extends JpaRepository<TTraceModifAdmin, Integer>, JpaSpecificationExecutor<TTraceModifAdmin> {

}
