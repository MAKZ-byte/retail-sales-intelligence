
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.net.InetSocketAddress;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class Server {

    // Database configuration
    private static final String DB_URL =
        System.getenv().getOrDefault(
            "DB_URL",
            "jdbc:mysql://localhost:3306/retail_shop_db"
        );

    private static final String DB_USER =
        System.getenv().getOrDefault("DB_USER", "root");

    private static final String DB_PASSWORD =
        System.getenv("DB_PASSWORD");

    private static final int PORT = 8080;

    public static void main(String[] args) throws Exception {

        if (DB_PASSWORD == null || DB_PASSWORD.isBlank()) {
            throw new IllegalStateException(
                "Please set the DB_PASSWORD environment variable."
            );
        }

        Class.forName("com.mysql.cj.jdbc.Driver");

        HttpServer server = HttpServer.create(
            new InetSocketAddress(PORT), 0
        );

        // Frontend
        server.createContext("/", new StaticFileHandler());

        // 1. Monthly Sales Trends
        server.createContext(
            "/api/analytics/monthly-trends",
            new QueryHandler(
                "SELECT MONTHNAME(sale_date) AS Month_Name, " +
                "SUM(total_sale) AS Total_Sales " +
                "FROM retail_sales " +
                "GROUP BY Month_Name, MONTH(sale_date) " +
                "ORDER BY MONTH(sale_date)"
            )
        );

        // 2. Customer Age Demographics
        server.createContext(
            "/api/analytics/age-demographics",
            new QueryHandler(
                "SELECT CASE " +
                "WHEN age IS NULL OR age = 0 THEN 'Unknown' " +
                "WHEN CAST(age AS UNSIGNED) < 25 THEN 'Youth (<25)' " +
                "WHEN CAST(age AS UNSIGNED) BETWEEN 25 AND 50 " +
                "THEN 'Adult (25-50)' " +
                "ELSE 'Senior (50+)' " +
                "END AS Age_Segment, " +
                "SUM(total_sale) AS Total_Revenue " +
                "FROM retail_sales GROUP BY Age_Segment"
            )
        );

        // 3. Payroll Period Sales Behavior
        server.createContext(
            "/api/analytics/payroll-behavior",
            new QueryHandler(
                "SELECT CASE " +
                "WHEN DAY(sale_date) BETWEEN 1 AND 7 " +
                "THEN 'Salary Week (1st-7th)' " +
                "WHEN DAY(sale_date) BETWEEN 25 AND 31 " +
                "THEN 'Month-End Crunch (25th-31st)' " +
                "ELSE 'Mid-Month Stable (8th-24th)' " +
                "END AS Payroll_Period, " +
                "SUM(total_sale) AS Total_Sales " +
                "FROM retail_sales GROUP BY Payroll_Period"
            )
        );

        // 4. Category Profit Margins
        server.createContext(
            "/api/analytics/category-margins",
            new QueryHandler(
                "SELECT category, " +
                "SUM(total_sale) AS Total_Revenue, " +
                "SUM(total_sale) - SUM(cogs) AS Net_Profit " +
                "FROM retail_sales GROUP BY category"
            )
        );

        // 5. RFM Customer Segmentation
        server.createContext(
            "/api/analytics/rfm-segments",
            new QueryHandler(
                "SELECT Customer_Segment, " +
                "COUNT(*) AS Segment_Count FROM (" +
                "SELECT CASE " +
                "WHEN COUNT(transactions_id) > 1 " +
                "AND SUM(total_sale) >= 1000 " +
                "THEN 'VIP Core Buyer' " +
                "WHEN COUNT(transactions_id) = 1 " +
                "AND SUM(total_sale) >= 1000 " +
                "THEN 'High-Spender (One-Time)' " +
                "WHEN COUNT(transactions_id) > 1 " +
                "AND SUM(total_sale) < 1000 " +
                "THEN 'Frequent Budget Shopper' " +
                "ELSE 'Standard Buyer' " +
                "END AS Customer_Segment " +
                "FROM retail_sales GROUP BY customer_id" +
                ") AS rfm_table GROUP BY Customer_Segment"
            )
        );

        server.setExecutor(null);
        server.start();

        System.out.println(
            "Retail Dashboard running at http://localhost:" + PORT
        );
    }

    // Generic SQL Query Handler
    static class QueryHandler implements HttpHandler {

        private final String sql;

        public QueryHandler(String sql) {
            this.sql = sql;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {

            addCorsHeaders(exchange);

            if ("OPTIONS".equalsIgnoreCase(
                exchange.getRequestMethod()
            )) {
                sendResponse(exchange, 204, "");
                return;
            }

            if (!"GET".equalsIgnoreCase(
                exchange.getRequestMethod()
            )) {
                sendResponse(
                    exchange, 405,
                    "{\"error\":\"Method not allowed\"}"
                );
                return;
            }

            try (
                Connection conn = DriverManager.getConnection(
                    DB_URL, DB_USER, DB_PASSWORD
                );
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)
            ) {

                String json = resultSetToJson(rs);
                sendResponse(exchange, 200, json);

            } catch (Exception e) {

                System.err.println(
                    "Database API error: " + e.getMessage()
                );

                sendResponse(
                    exchange,
                    500,
                    "{\"error\":\"Database request failed\"}"
                );
            }
        }
    }

    // Static Frontend Handler
    static class StaticFileHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange)
                throws IOException {

            if (!"GET".equalsIgnoreCase(
                exchange.getRequestMethod()
            )) {
                sendResponse(exchange, 405, "Method not allowed");
                return;
            }

            File file = new File("index.html");

            if (file.exists() && file.isFile()) {

                byte[] bytes = Files.readAllBytes(file.toPath());

                exchange.getResponseHeaders().set(
                    "Content-Type", "text/html; charset=UTF-8"
                );

                exchange.sendResponseHeaders(200, bytes.length);

                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }

            } else {
                sendResponse(
                    exchange,
                    404,
                    "<h1>index.html not found!</h1>"
                );
            }
        }
    }

    // Add CORS and response headers
    private static void addCorsHeaders(HttpExchange exchange) {

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Origin", "*"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Methods", "GET, OPTIONS"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Headers", "Content-Type"
        );

        exchange.getResponseHeaders().set(
            "Cache-Control", "no-cache"
        );

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );
    }

    // Send HTTP response
    private static void sendResponse(
        HttpExchange exchange,
        int status,
        String response
    ) throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    // Convert SQL ResultSet into JSON
    private static String resultSetToJson(ResultSet rs)
            throws SQLException {

        ResultSetMetaData meta = rs.getMetaData();

        int colCount = meta.getColumnCount();

        List<String> rows = new ArrayList<>();

        while (rs.next()) {

            StringBuilder row = new StringBuilder("{");

            for (int i = 1; i <= colCount; i++) {

                String colName = meta.getColumnLabel(i);
                Object value = rs.getObject(i);

                row.append("\"")
                   .append(jsonEscape(colName))
                   .append("\":");

                if (value == null) {
                    row.append("null");

                } else if (
                    value instanceof Number ||
                    value instanceof Boolean
                ) {
                    row.append(value);

                } else {
                    row.append("\"")
                       .append(jsonEscape(value.toString()))
                       .append("\"");
                }

                if (i < colCount) {
                    row.append(",");
                }
            }

            row.append("}");
            rows.add(row.toString());
        }

        return "[" + String.join(",", rows) + "]";
    }

    // Escape special JSON characters
    private static String jsonEscape(String value) {

        StringBuilder escaped = new StringBuilder();

        for (char c : value.toCharArray()) {

            switch (c) {
                case '"':
                    escaped.append("\\\"");
                    break;

                case '\\':
                    escaped.append("\\\\");
                    break;

                case '\n':
                    escaped.append("\\n");
                    break;

                case '\r':
                    escaped.append("\\r");
                    break;

                case '\t':
                    escaped.append("\\t");
                    break;

                default:
                    if (c < 0x20) {
                        escaped.append(
                            String.format("\\u%04x", (int) c)
                        );
                    } else {
                        escaped.append(c);
                    }
            }
        }

        return escaped.toString();
    }
}
