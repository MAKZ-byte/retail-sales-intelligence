# Retail Sales Intelligence Dashboard

A Java + MySQL + HTML dashboard for exploring retail sales data.

## Features

The dashboard requests data from five Java API endpoints and displays:
- Monthly revenue trends
- Revenue by customer age segment
- Gross revenue compared with net profit by category
- Sales grouped into salary/payroll periods
- Customer segments using an RFM-style grouping

## Technology

- Java (`com.sun.net.httpserver` and JDBC)
- MySQL
- HTML and Tailwind CSS
- Chart.js

## Project structure

```text
retail-sales-intelligence/
├── Server.java
├── index.html
├── lib/
│   └── mysql-connector-j-9.6.0.jar
├── database/
│   └── (put your exported retail_shop_db.sql file here)
├── screenshots/
└── README.md
```

## Important database setup

This repository does not yet contain the database export. Export your local
`retail_shop_db` database from MySQL Workbench and save it as:

`database/retail_shop_db.sql`

Before sharing the SQL file publicly, check it for personal or confidential data.

## Run locally (Windows PowerShell)

1. Install a JDK and MySQL.
2. Create/import the `retail_shop_db` database in MySQL.
3. Open PowerShell in this project folder.
4. Set your MySQL password for this terminal session:

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = "YOUR_LOCAL_MYSQL_PASSWORD"
```

5. Compile the Java server:

```powershell
javac -cp ".;lib/mysql-connector-j-9.6.0.jar" Server.java
```

6. Start the server:

```powershell
java -cp ".;lib/mysql-connector-j-9.6.0.jar" Server
```

7. Open `http://localhost:8080` in your browser.

Keep the terminal window running while using the dashboard.

## API endpoints

| Endpoint | Purpose |
|---|---|
| `/api/analytics/monthly-trends` | Monthly revenue |
| `/api/analytics/age-demographics` | Revenue by age segment |
| `/api/analytics/category-margins` | Revenue and net profit by category |
| `/api/analytics/payroll-behavior` | Sales by payroll period |
| `/api/analytics/rfm-segments` | Customer segment counts |

## Security

- Database credentials are read from environment variables.
- Never commit passwords, private data, or local configuration files.
- The dashboard uses local API endpoints; it is not a hosted public website.

## Project status

The Java backend and HTML dashboard source are included. The database export
and screenshots still need to be added. Test the application locally after
importing the database before describing it as fully deployable.
