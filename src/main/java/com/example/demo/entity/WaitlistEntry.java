package com.example.demo.entity;

import jakarta.persistence.*;

import jakarta.persistence.*;

import com.lombok.*;
@Entity
@Table(name = "WaitlistEntry")
@Data
public class WaitlistEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long offeringId;
    private Long learnerId;
    private Date createdAt;
    private Long queuePostition;
    private String status;

    public WaitlistEntry() {
    }

}
