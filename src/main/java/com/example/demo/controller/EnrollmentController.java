package com.example.demo.controller;

import com.example.demo.entity.Entrollment;
import com.example.demo.service.EnrollmentService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/course")
public class EnrollmentController {

    private final EnrollmentService service;

    public EnrollmentService(EmployeeService service) {
        this.service = service;
    }

    @PostMapping("/entroll/{offeringId}/{learnerId}")
    public ResponseEntity<EnrollmentResult> create(@PathVariable Long offeringId,@PathVariable Long learnerId) {
    	EnrollmentResult saved = service.enroll(offeringId,learnerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

   
    @DeleteMapping("/drop/{offeringId}/{learnerId}")
    public ResponseEntity<Void> delete(@PathVariable Long offeringId,@PathVariable Long learnerId) {
        service.drop(offeringId,learnerId);
        return ResponseEntity.noContent().build();
    }

}
