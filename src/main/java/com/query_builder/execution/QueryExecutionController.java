package com.query_builder.execution;
import com.query_builder.guardrail.service.SqlValidationService;
import com.query_builder.metadata.repository.TableMetadataRepository;
import com.query_builder.metadata.entity.TableMetadata;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.sql.*;
import java.util.*;
import java.util.concurrent.Semaphore;
import java.math.BigDecimal;
@RestController
@RequestMapping("/query")
public class QueryExecutionController {
    private final ExecutionRegistry registry;
    private final SqlValidationService validator;
    private final TableMetadataRepository metadata;
    private final String url,user,password,database;
    private final Semaphore slots = new Semaphore(2);
    public QueryExecutionController(ExecutionRegistry registry, SqlValidationService validator, TableMetadataRepository metadata,
      @Value("${app.guardrail.datasource.url}") String url, @Value("${app.guardrail.datasource.username}") String user,
      @Value("${app.guardrail.datasource.password}") String password, @Value("${app.metadata.database-name:querydb}") String database) {
        this.registry=registry;this.validator=validator;this.metadata=metadata;this.url=url;this.user=user;this.password=password;this.database=database;
    }
    public record Request(String executionId) {}
    public record Result(List<String> columns,List<List<Object>> rows,int rowCount,boolean truncated,boolean cellsTruncated,long durationMs,List<ResultInsights.Metric> insights) {}
    @PostMapping("/execute")
    public Result execute(@RequestBody Request request) {
        if(request.executionId()==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Execution ID required");
        var query=registry.get(request.executionId());
        if(!slots.tryAcquire()) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Execution busy. Try again.");
        try {
            List<TableMetadata> tables=new ArrayList<>();
            for(String name:query.retrievedTables()) metadata.findById("mysql:"+database+":"+name).ifPresent(tables::add);
            var validation=validator.validate(query.sql(),tables,query.selectedTables());
            if(!validation.valid()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"SQL failed execution revalidation");
            if(!"nl2sql_reader".equals(user)) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Dedicated reader account required");
            long start=System.nanoTime();
            Properties props=new Properties();props.setProperty("user",user);props.setProperty("password",password);props.setProperty("allowMultiQueries","false");props.setProperty("connectTimeout","5000");props.setProperty("socketTimeout","20000");
            try(Connection c=DriverManager.getConnection(url,props)) {
                c.setReadOnly(true); c.setAutoCommit(false);
                try(Statement config=c.createStatement()){config.execute("SET SESSION MAX_EXECUTION_TIME=10000");}
                try(Statement stmt=c.createStatement()) {
                    stmt.setQueryTimeout(10);stmt.setMaxRows(501);stmt.setFetchSize(Integer.MIN_VALUE);
                    try(ResultSet rs=stmt.executeQuery(query.sql())) {
                        var md=rs.getMetaData();int width=md.getColumnCount();
                        if(width>50) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Result exceeds 50 columns");
                        List<String> columns=new ArrayList<>();List<List<Object>> rows=new ArrayList<>();boolean truncated=false,cellsTruncated=false;
                        for(int i=1;i<=width;i++) columns.add(md.getColumnLabel(i));
                        while(rs.next()) {
                            if(rows.size()==500){truncated=true;break;}
                            List<Object> row=new ArrayList<>();
                            for(int i=1;i<=width;i++) {
                                Object v=rs.getObject(i);
                                if(v instanceof byte[]) {v="[binary omitted]";cellsTruncated=true;}
                                else if(v!=null && !(v instanceof Number) && !(v instanceof Boolean)) {String text=rs.getString(i);if(text!=null && text.length()>512){text=text.substring(0,512);cellsTruncated=true;}v=text;}
                                row.add(v);
                            }
                            rows.add(row);
                        }
                        var insights=ResultInsights.summarize(columns,rows);
                        // Preserve exact decimal and large integer values in JavaScript.
                        for(var row:rows) for(int i=0;i<row.size();i++) if(row.get(i) instanceof Number n) row.set(i,n.toString());
                        return new Result(columns,rows,rows.size(),truncated,cellsTruncated,(System.nanoTime()-start)/1_000_000,insights);
                    }
                } finally {c.rollback();}
            } catch(SQLException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Database execution failed or timed out");}
        } finally {slots.release();}
    }
}
