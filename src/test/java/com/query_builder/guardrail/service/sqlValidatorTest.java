//package com.query_builder.guardrail.service;
//
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.params.ParameterizedTest;
//import org.junit.jupiter.params.provider.ValueSource;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//class SqlSecurityValidatorTest {
//
//    private final SqlSecurityValidator validator =
//            new SqlSecurityValidator(10000);
//
//    @ParameterizedTest
//    @ValueSource(strings = {
//
//            "SELECT * FROM customers",
//
//            "SELECT * FROM customers;",
//
//            "SELECT name FROM customers "
//                    + "WHERE city = 'Bangalore'",
//
//            "SELECT COUNT(*) FROM orders",
//
//            "SELECT c.name FROM customers c "
//                    + "JOIN orders o ON c.id = o.customer_id"
//
//    })
//    void shouldAllowValidSelectQueries(String sql) {
//
//        assertTrue(
//                validator.validate(sql).valid()
//        );
//    }
//
//    @ParameterizedTest
//    @ValueSource(strings = {
//
//            "DELETE FROM customers",
//
//            "DROP TABLE customers",
//
//            "UPDATE customers SET city = 'Delhi'",
//
//            "INSERT INTO customers(name) VALUES ('Test')",
//
//            "SELECT * FROM customers; DROP TABLE customers",
//
//            "SELECT SLEEP(100)",
//
//            "SELECT BENCHMARK(1000000, 1+1)",
//
//            "SELECT LOAD_FILE('/etc/passwd')",
//
//            "SELECT * FROM customers FOR UPDATE",
//
//            "SELECT * FROM customers INTO OUTFILE 'data.csv'",
//
//            "SELECT * FROM customers -- comment",
//
//            "SELECT FROM WHERE"
//
//    })
//    void shouldRejectInvalidQueries(String sql) {
//
//        assertFalse(
//                validator.validate(sql).valid()
//        );
//    }
//
//    @Test
//    void shouldRejectEmptyQuery() {
//
//        assertFalse(
//                validator.validate("").valid()
//        );
//    }
//
//    @Test
//    void shouldRejectNullQuery() {
//
//        assertFalse(
//                validator.validate(null).valid()
//        );
//    }
//
//    @Test
//    void shouldRejectOversizedQuery() {
//
//        assertFalse(
//                validator.validate("a".repeat(10001)).valid()
//        );
//    }
//}