package com.query_builder.query.service;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SqlNormalizationServiceTest {
 @Test void knownIdentifiers() { assertEquals("SELECT id, name FROM customers WHERE city = 'Bangalore'", SqlNormalizationService.normalize("SELECT `id`, `name` FROM `customers` WHERE `city` = 'Bangalore'")); }
 @Test void literalPreserved() { assertEquals("SELECT name FROM customers WHERE name = '`id`'", SqlNormalizationService.normalize("SELECT `name` FROM customers WHERE name = '`id`'")); }
 @Test void reservedAndUnknownPreserved() { assertEquals("SELECT `select`, `custom field`, `unknown` FROM customers", SqlNormalizationService.normalize("SELECT `select`, `custom field`, `unknown` FROM customers")); }
 @Test void commentsNotSanitized() { String sql = "SELECT `id` FROM customers -- comment"; assertEquals(sql, SqlNormalizationService.normalize(sql)); }
 @Test void countPreserved() { assertEquals("SELECT COUNT(*) FROM querydb.customers", SqlNormalizationService.normalize("SELECT COUNT(*) FROM querydb.customers")); }
}
