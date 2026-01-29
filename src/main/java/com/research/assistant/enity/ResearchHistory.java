package com.research.assistant.enity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class ResearchHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Uses MySQL Auto-Increment
    private Long id;

    @Column(columnDefinition = "TEXT") // "TEXT" allows storing long articles in MySQL
    private String originalContent;

    private String operation; // "summarize" or "suggest"

    @Column(columnDefinition = "TEXT") // "TEXT" allows storing long AI responses
    private String aiResponse;

    private LocalDateTime timestamp;
}