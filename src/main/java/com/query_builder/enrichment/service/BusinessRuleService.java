package com.query_builder.enrichment.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
@Service
public class BusinessRuleService {
    private final int recentDays;
    public BusinessRuleService(@Value("${app.enrichment.recent-days:30}") int recentDays) {
        if(recentDays<1 || recentDays>365) throw new IllegalArgumentException("recent-days must be 1..365");
        this.recentDays=recentDays;
    }
    public String temporalRules() {
        return "Recently or recent means last " + recentDays + " days unless explicitly specified. Past week means rolling 7 days; past month means rolling 30 days. Last week means previous Monday-to-Sunday calendar week. Last month means previous calendar month; this month means current calendar month. Today and yesterday refer to database calendar dates. Explicit durations override defaults. Explain assumed durations. Do not apply a date filter unless requested.";
    }
    public int recentDays() { return recentDays; }
}
