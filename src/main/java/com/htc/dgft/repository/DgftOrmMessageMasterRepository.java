package com.htc.dgft.repository;

import com.htc.dgft.entity.DgftOrmMessageMaster;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DgftOrmMessageMasterRepository extends JpaRepository<DgftOrmMessageMaster, String> {
    List<DgftOrmMessageMaster> findByStatus(String status);
    List<DgftOrmMessageMaster> findTop20ByStatus(String status);
    Optional<DgftOrmMessageMaster> findByUniqueTxId(String uniqueTxId);
}
