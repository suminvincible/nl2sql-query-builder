package com.query_builder.observability;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/analytics")
public class TokenUsageController {
    @GetMapping("/tokens")
    public TokenUsageTracker.Snapshot tokens() { return TokenUsageTracker.snapshot(); }
}
