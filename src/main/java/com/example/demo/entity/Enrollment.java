package com.example.demo.entity;

import jakarta.persistence.*;

import com.lombok.*;
@Entity
@Table(name = "Entrollment")
@Data
public class Entrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long offeringId;
    private Long learnerId;
    private Date enrolledAt;

    public Employee() {
    }

}
