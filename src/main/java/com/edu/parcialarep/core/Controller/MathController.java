package com.edu.parcialarep.core.Controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.edu.parcialarep.core.model.Responses.MathResponse;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;


@RestController
@RequestMapping("/api/math")
public class MathController {

    @GetMapping("/sum")
    public ResponseEntity<?> sumTwoNumbers(
        @RequestParam Long firstNum,
        @RequestParam Long secondNum) 
    {
        Long result = firstNum + secondNum;
        return ResponseEntity.ok(new MathResponse(result));
    }

    @GetMapping("/multiplyy")
    public ResponseEntity<?> multuplyTwoNumbers(
        @RequestParam Long firstNum,
        @RequestParam Long secondNum) 
    {
        Long result = firstNum * secondNum;
        return ResponseEntity.ok(new MathResponse(result));
    }

    @GetMapping("/health")
    public ResponseEntity<?> checkHealth() {
        return ResponseEntity.ok(Map.of("status", "up"));
    }
    
}
