# Retail Sales Intelligence Dashboard 📊

A data-driven Retail Sales Intelligence Dashboard built using Java, MySQL, HTML, Tailwind CSS and Chart.js.

This project analyzes retail sales data and presents business insights through interactive visualizations.

## 🚀 Features

- **Monthly Revenue Analysis:** Track monthly sales performance.
- **Customer Demographics:** Analyze revenue across customer age groups.
- **Financial Performance:** Compare gross revenue and net profit across product categories.
- **Payroll Behavior:** Explore customer purchasing patterns during different periods of the month.
- **RFM Customer Segmentation:** Group customers based on purchasing frequency and spending.

## 🛠️ Technologies Used

| Technology | Purpose |
|---|---|
| Java | Backend development |
| MySQL | Database management |
| JDBC | Java-MySQL connectivity |
| HTML | Frontend structure |
| Tailwind CSS | UI styling |
| Chart.js | Data visualization |

## 📁 Project Structure

```text
retail-sales-intelligence/
│
├── Server.java
├── index.html
├── README.md
├── .gitignore
│
├── lib/
│   └── mysql-connector-j-9.6.0.jar
│
├── database/
│   └── retail_shop_db.sql
│
└── screenshots/
```

## 📈 Analytics & SQL Operations

The dashboard provides five analytical sections:

1. Monthly Revenue Trends
2. Customer Age Demographics
3. Category Revenue and Profit Analysis
4. Payroll Period Sales Behavior
5. RFM Customer Segmentation

## ⚙️ Installation & Setup

### Requirements

- Java JDK
- MySQL Server
- MySQL Workbench
- MySQL Connector/J

### 1. Clone the repository

```bash
git clone https://github.com/MAKZ-byte/retail-sales-intelligence.git
```

### 2. Import the database

Import `database/retail_shop_db.sql` into MySQL Workbench.

Note: The current SQL export contains the database structure only. You will need compatible sample data to see analytics results.

### 3. Configure database credentials

Set your environment variables in Windows PowerShell:

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
```

### 4. Compile the Java application

```powershell
javac -cp ".;lib/mysql-connector-j-9.6.0.jar" Server.java
```

### 5. Run the application

```powershell
java -cp ".;lib/mysql-connector-j-9.6.0.jar" Server
```

### 6. Open the dashboard

Visit:

http://localhost:8080

## 🔌 API Endpoints

| Endpoint | Description |
|---|---|
| `/api/analytics/monthly-trends` | Monthly revenue |
| `/api/analytics/age-demographics` | Customer age analysis |
| `/api/analytics/payroll-behavior` | Payroll period analysis |
| `/api/analytics/category-margins` | Revenue and profit |
| `/api/analytics/rfm-segments` | Customer segmentation |

## 🔐 Security

- Database credentials are configured using environment variables.
- Never commit passwords or sensitive database information.
- Review database exports before publishing them.

## 👩‍💻 Author

**MAKZ-byte**

GitHub: https://github.com/MAKZ-byte

---

*Developed as a Retail Sales Intelligence and Business Analytics project.*
