package com.example.demo.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

//import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface WaitlistRepository extends JpaRepository<WaitlistEntry, Long> {
	
	
	//@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""SELECT c FROM WaitlistEntry c WHERE c.offeringId = :offeringId"
			+ " and c.learnerId=learnerId and c.status=status """)
	Optional<WaitlistEntry> existsByOfferingIdAndLearnerIdAndStatus(@Param("offeringId") Long offeringId
			,@Param("learnerId") Long learnerId,,@Param("status") String status);
}
