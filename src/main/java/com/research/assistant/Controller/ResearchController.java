package com.research.assistant.Controller;


import com.research.assistant.enity.ResearchHistory;
import com.research.assistant.enity.ResearchRequest;
import com.research.assistant.Service.ResearchService;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/research")
@CrossOrigin(origins = "*")
@AllArgsConstructor
public class ResearchController {

    private final ResearchService researchService;

    @PostMapping("/process")
    public ResponseEntity<String> processContent(@RequestBody ResearchRequest request)
    {
        String result =researchService.processContent(request);

        return ResponseEntity.ok(result);
    }


    // ✅ NEW: GET endpoint to fetch history
    @GetMapping("/history")
    public ResponseEntity<List<ResearchHistory>> getHistory() {
        List<ResearchHistory> history = researchService.getResearchHistory();
        return ResponseEntity.ok(history);
    }
}
