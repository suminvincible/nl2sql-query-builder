package com.query_builder.execution;
import java.util.*;
import java.math.*;
public final class ResultInsights {
    private ResultInsights() {}
    public record Metric(int columnIndex, String column, int numericCount, int nullCount, String min, String max, String sum, String average) {}
    public static List<Metric> summarize(List<String> columns, List<List<Object>> rows) {
        List<Metric> metrics = new ArrayList<>();
        for (int i=0;i<columns.size();i++) {
            int count=0, missing=0; BigDecimal sum=BigDecimal.ZERO,min=null,max=null;
            for (var row:rows) {
                Object value=row.get(i); if(value==null){missing++;continue;}
                if (!(value instanceof Number)) continue;
                BigDecimal n; try {n=new BigDecimal(value.toString());} catch(NumberFormatException e){continue;}
                count++; sum=sum.add(n); min=min==null?n:min.min(n); max=max==null?n:max.max(n);
            }
            metrics.add(new Metric(i,columns.get(i),count,missing,min==null?null:min.toPlainString(),max==null?null:max.toPlainString(),count==0?null:sum.toPlainString(),count==0?null:sum.divide(BigDecimal.valueOf(count),MathContext.DECIMAL64).toPlainString()));
        }
        return metrics;
    }
}
