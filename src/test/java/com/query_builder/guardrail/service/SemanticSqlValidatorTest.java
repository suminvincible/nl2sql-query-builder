package com.query_builder.guardrail.service;
import com.query_builder.guardrail.dto.SemanticValidationResult;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class SemanticSqlValidatorTest {
    @Test void acceptsConsistentApproval() {
        assertTrue(SemanticSqlValidator.normalize(new SemanticValidationResult(true,true,true,List.of(),List.of(),"Matches")).valid());
    }
    @Test void rejectsContradictoryApproval() {
        assertFalse(SemanticSqlValidator.normalize(new SemanticValidationResult(true,true,true,List.of("Wrong date"),List.of(),"Mismatch")).valid());
    }
    @Test void rejectsUnsatisfiedIntentWithFallbackReason() {
        var r=SemanticSqlValidator.normalize(new SemanticValidationResult(true,false,true,List.of(),List.of(),"Missing filter"));
        assertFalse(r.valid()); assertEquals(List.of("Missing filter"),r.errors());
    }
    @Test void rejectsMissingResponse() {
        assertThrows(IllegalStateException.class,()->SemanticSqlValidator.normalize(null));
    }
    @Test void rejectsBlankError() {
        assertThrows(IllegalStateException.class,()->SemanticSqlValidator.normalize(new SemanticValidationResult(false,false,true,List.of(" "),List.of(),"Mismatch")));
    }
}
