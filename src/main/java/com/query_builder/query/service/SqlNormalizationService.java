package com.query_builder.query.service;

import java.util.Set;
import java.util.regex.Pattern;

/** Conservative presentation normalization; never removes comments or statement delimiters. */
final class SqlNormalizationService {
    // Deliberately limited to known nonreserved MySQL identifiers. Unknown names stay quoted.
    private static final Set<String> SAFE = Set.of("id", "name", "email", "city", "created_at",
            "customers", "products", "orders", "order_items", "customer_id", "product_id",
            "order_id", "order_date", "total_amount", "price", "quantity", "total_customers",
            "total_purchase_amount");
    private static final Pattern TOKEN = Pattern.compile("'(?:''|[^'])*'|`(?:``|[^`])*`|[A-Za-z_][A-Za-z0-9_$]*|\\s+|.", Pattern.DOTALL);
    static String normalize(String sql) {
        if (sql == null || sql.isBlank()) return sql;
        // Leave dialect-sensitive literals and comments untouched for the security layer.
        if (sql.contains("\\") || sql.contains("\"") || sql.contains("--") || sql.contains("#") || sql.contains("/*")) return sql;
        var matcher = TOKEN.matcher(sql);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String token = matcher.group();
            if (token.equals("'") || token.equals("`")) return sql;
            if (token.startsWith("`") && token.length() > 2) {
                String name = token.substring(1, token.length()-1);
                if (SAFE.contains(name)) token = name;
            }
            out.append(token);
        }
        return out.toString();
    }
}
