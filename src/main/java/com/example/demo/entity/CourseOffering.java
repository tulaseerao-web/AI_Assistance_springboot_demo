package com.example.demo.entity;

import jakarta.persistence.*;
import com.lombok.*;
@Entity
@Table(name = "course")
@Data
public class CourseOffering {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String courseName;
    private int capacity;
    private String version;

    public CourseOffering() {
    }

    public CourseOffering(String courseName, int capacity, String version) {
        this.courseName = courseName;
        this.capacity = capacity;
        this.version = version;
    }

}
