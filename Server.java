import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.sql.*;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;

public class Server {
    // Read database settings from environment variables (never commit passwords).
    private static final String DB_URL =
        System.getenv().getOrDefault("DB_URL", "jdbc:mysql://localhost:3306/retail_shop_db");
    private static final String DB_USER =
        System.getenv().getOrDefault("DB_USER", "root");
    private static final String DB_PASSWORD =
        System.getenv("DB_PASSWORD");
    private static final int PORT = 8080;

    public static void main(String[] args) throws Exception {
        if (DB_PASSWORD == null || DB_PASSWORD.isBlank()) {
            throw new IllegalStateException(
                "Set the DB_PASSWORD environment variable before starting the server."
            );
        }

        // Load MySQL JDBC Driver
        Class.forName("com.mysql.cj.jdbc.Driver");

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        
        // Serve Frontend Interface
        server.createContext("/", new StaticFileHandler());
        
        // API Endpoints executing your custom SQL queries
        server.createContext("/api/analytics/monthly-trends", new QueryHandler(
            "SELECT MONTHNAME(sale_date) AS Month_Name, SUM(total_sale) AS Total_Sales " +
            "FROM retail_sales GROUP BY Month_Name, MONTH(sale_date) ORDER BY MONTH(sale_date)"
        ));

        server.createContext("/api/analytics/age-demographics", new QueryHandler(
            "SELECT CASE " +
            "  WHEN age IS NULL OR age = 0 THEN 'Unknown' " +
            "  WHEN CAST(age AS UNSIGNED) < 25 THEN 'Youth (<25)' " +
            "  WHEN CAST(age AS UNSIGNED) BETWEEN 25 AND 50 THEN 'Adult (25-50)' " +
            "  ELSE 'Senior (50+)' " +
            "END AS Age_Segment, SUM(total_sale) AS Total_Revenue " +
            "FROM retail_sales GROUP BY Age_Segment"
        ));

        server.createContext("/api/analytics/payroll-behavior", new QueryHandler(
            "SELECT CASE " +
            "  WHEN DAY(sale_date) BETWEEN 1 AND 7 THEN 'Salary Week (1st-7th)' " +
            "  WHEN DAY(sale_date) BETWEEN 25 AND 31 THEN 'Month-End Crunch (25th-31st)' " +
            "  ELSE 'Mid-Month Stable (8th-24th)' " +
            "END AS Payroll_Period, SUM(total_sale) AS Total_Sales " +
            "FROM retail_sales GROUP BY Payroll_Period"
        ));

        server.createContext("/api/analytics/category-margins", new QueryHandler(
            "SELECT category, SUM(total_sale) AS Total_Revenue, " +
            "SUM(total_sale) - SUM(cogs) AS Net_Profit " +
            "FROM retail_sales GROUP BY category"
        ));

        server.createContext("/api/analytics/rfm-segments", new QueryHandler(
            "SELECT Customer_Segment, COUNT(*) AS Segment_Count FROM (" +
            "  SELECT CASE " +
            "    WHEN COUNT(transactions_id) > 1 AND SUM(total_sale) >= 1000 THEN 'VIP Core Buyer' " +
            "    WHEN COUNT(transactions_id) = 1 AND SUM(total_sale) >= 1000 THEN 'High-Spender (One-Time)' " +
            "    WHEN COUNT(transactions_id) > 1 AND SUM(total_sale) < 1000 THEN 'Frequent Budget Shopper' " +
            "    ELSE 'Standard Buyer' " +
            "  END AS Customer_Segment " +
            "  FROM retail_sales GROUP BY customer_id" +
            ") AS rfm_table GROUP BY Customer_Segment"
        ));

        server.setExecutor(null);
        server.start();
        System.out.println("🚀 GUI Server running at: http://localhost:" + PORT);
    }

    // Generic handler to execute MySQL queries and return JSON array strings
    static class QueryHandler implements HttpHandler {
        private final String sql;
        public QueryHandler(String sql) { this.sql = sql; }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Refresh-Control", "no-cache");
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                
                String jsonResponse = resultSetToJson(rs);
                byte[] responseBytes = jsonResponse.getBytes();
                exchange.sendResponseHeaders(200, responseBytes.length);
                OutputStream os = exchange.getResponseBody();
                os.write(responseBytes);
                os.close();
            } catch (Exception e) {
                String error = "{\"error\": \"" + e.getMessage() + "\"}";
                exchange.sendResponseHeaders(500, error.getBytes().length);
                exchange.getResponseBody().write(error.getBytes());
                exchange.getResponseBody().close();
            }
        }
    }

    // Standard static file server logic for rendering index.html
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            File file = new File("index.html");
            if (file.exists()) {
                byte[] bytes = Files.readAllBytes(file.toPath());
                exchange.getResponseHeaders().set("Content-Type", "text/html");
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
            } else {
                String error = "<h1>index.html file not found in directory!</h1>";
                exchange.sendResponseHeaders(404, error.length());
                exchange.getResponseBody().write(error.getBytes());
            }
            exchange.getResponseBody().close();
        }
    }

    private static String resultSetToJson(ResultSet rs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int colCount = meta.getColumnCount();
        List<String> rows = new ArrayList<>();
        
        while (rs.next()) {
            StringBuilder row = new StringBuilder("{");
            for (int i = 1; i <= colCount; i++) {
                String colName = meta.getColumnLabel(i);
                Object value = rs.getObject(i);
                row.append("\"").append(colName).append("\":");
                if (value instanceof Number) {
                    row.append(value);
                } else {
                    row.append("\"").append(value != null ? value.toString().replace("\"", "\\\"") : "").append("\"");
                }
                if (i < colCount) row.append(",");
            }
            row.append("}");
            rows.add(row.toString());
        }
        return "[" + String.join(",", rows) + "]";
    }
}