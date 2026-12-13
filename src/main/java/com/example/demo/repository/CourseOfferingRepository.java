package com.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface CourseOfferingRepository extends JpaRepository<CourseOffering, Long> {
	
	
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""SELECT c FROM CourseOffering c WHERE c.id = :id""")
	Optional<CourseOffering> findByIdForUpdate(@Param("id") Long id);
}
