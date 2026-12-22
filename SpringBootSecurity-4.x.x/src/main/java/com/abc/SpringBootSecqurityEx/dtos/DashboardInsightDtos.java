package com.abc.SpringBootSecqurityEx.dtos;
import java.time.Instant;
import java.util.List;
public final class DashboardInsightDtos {
 private DashboardInsightDtos() {}
 public record Fact(String label,String value,String unit) {}
 public record Insight(String id,String severity,String title,List<Fact> facts,String suggestedQuestion,String text,String phrasedBy) {}
 public record Insights(Instant generatedAt,List<Insight> insights) {}
 public record ExplainRequest(String insightId,String question) {}
 public record Explanation(String answer,List<Fact> facts,String answeredBy,Instant generatedAt) {}
}
