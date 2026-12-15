# Daily Expense Monitor (Core Java + JDBC + MySQL)

A beginner-friendly full-stack web application built using **pure Core Java** (no Spring Boot, Hibernate, or JPA) to help students and individuals record, manage, and monitor their daily expenses.

---

## Online Deployment & Database Links

- **Live Website URL:** https://daily-expense-monitor-production.up.railway.app
- **GitHub Repository:** https://github.com/shreyassm2007/daily_expenses_monitor
- **Railway Project:** https://railway.com/project/628ce1c6-c74b-42e3-babb-044bf8092f68
- **Direct MySQL Database Data View (Railway Dashboard):** https://railway.com/project/628ce1c6-c74b-42e3-babb-044bf8092f68/service/2ac1a064-480d-4226-98bf-40b5f01a03e4?environmentId=9e2ff950-3129-4489-a0d0-b29fc24819eb
- **Online Database Web UI (Adminer):** https://database-viewer-production-15a9f579.up.railway.app *(log in with the Railway `MySQL` service credentials; database: `expense_monitor`)*

---

## Technology Stack

- **Frontend:** HTML5, CSS3, Vanilla JavaScript, Chart.js
- **Backend:** Core Java (JDK 21), `com.sun.net.httpserver.HttpServer`
- **Database:** MySQL 8 (`expense_monitor`) via **JDBC (`PreparedStatement`)** and `mysql-connector-j-8.3.0.jar`

---

## Core Java Concepts Implemented

1. **Classes and Objects:** `User`, `Expense`, `Budget`, `DatabaseConnection`, DAO, Service, Controller classes, and `Main`.
2. **Constructors:** Default and parameterized constructors (`super(...)` in subclasses).
3. **Encapsulation:** Private fields with public getters and setters across all model classes.
4. **Inheritance:**
   - `User`, `Expense`, and `Budget` extend the abstract `BaseEntity` class.
   - `ValidationException`, `AuthenticationException`, `ResourceNotFoundException`, and `DatabaseException` extend `ExpenseMonitorException`.
   - `AuthController`, `ExpenseController`, `BudgetController`, `DashboardController`, and `ReportController` extend `BaseController`.
5. **Polymorphism:**
   - Method overriding (`@Override getRecordType()`, `getSummary()`, `toString()`, `handleRequest()`).
   - Method overloading (`ExpenseService.searchExpenses(...)` and `ExpenseService.calculateTotal(...)`).
   - Interface polymorphism (`UserDAO userDAO = new UserDAOImpl();`, `ExpenseCalculator`).
6. **Abstraction using Interfaces & Abstract Classes:** `BaseEntity`, `CrudDAO<T>`, `UserDAO`, `ExpenseDAO`, `BudgetDAO`, `ExpenseCalculator`.
7. **Exception Handling:** Custom checked exceptions (`try-catch`, `throws`, and `try-with-resources` for JDBC connections).
8. **ArrayList and Collections:** `ArrayList<Expense>`, `List<Expense>`, `LinkedHashMap<String, Double>`, `ConcurrentHashMap<String, User>`.
9. **String Handling:** `trim()`, `toLowerCase()`, `split()`, `contains()`, and `StringBuilder` in `util/JsonUtil.java` and `dao/ExpenseDAOImpl.java`.
10. **JDBC Database Connectivity:** `database/DatabaseConnection.java` with `PreparedStatement` for every `INSERT`, `SELECT`, `UPDATE`, and `DELETE`.
11. **Packages and Methods:** Organized cleanly into `model`, `dao`, `service`, `controller`, `database`, `exception`, `util`, and `main`.

---

## Project Structure

```text
├── database/
│   └── schema.sql                  # MySQL database and tables script
├── frontend/
│   ├── css/style.css               # Stylesheet (navy sidebar, white cards, responsive)
│   ├── js/                         # Vanilla JS API calls and Chart.js logic
│   └── *.html                      # Login, Register, Dashboard, Add, All Expenses, Budget, Reports
├── lib/
│   └── mysql-connector-j-8.3.0.jar # MySQL JDBC Driver
├── src/
│   ├── model/                      # BaseEntity, User, Expense, Budget
│   ├── dao/                        # CrudDAO, UserDAO, ExpenseDAO, BudgetDAO + JDBC Impl classes
│   ├── service/                    # ExpenseCalculator, AuthService, ExpenseService, BudgetService, ReportService
│   ├── controller/                 # BaseController, AuthController, ExpenseController, BudgetController, DashboardController, ReportController, StaticFileController
│   ├── database/                   # DatabaseConnection
│   ├── exception/                  # Custom exception hierarchy
│   ├── util/                       # PasswordUtil (SHA-256 + salt), JsonUtil
│   └── main/                       # Main (starts built-in HttpServer)
└── test/
    └── CoreJavaTestSuite.java      # Pure Core Java end-to-end test suite
```

---

## Step 1: MySQL Database Setup

1. Make sure **MySQL Server** is installed and running.
2. Run [database/schema.sql](database/schema.sql) to create the `expense_monitor` database and its `users`, `expenses`, and `budgets` tables:

```bash
mysql -u root -p < database/schema.sql
```

3. **Configure your MySQL credentials securely** (never hardcode your password in Java source files):

   **Option A (Recommended): Local config file**
   Copy [config/db.properties.example](config/db.properties.example) to `config/db.properties` (gitignored) and enter your MySQL username and password:
   ```properties
   db.url=jdbc:mysql://localhost:3306/expense_monitor?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=3000
   db.user=root
   db.password=YOUR_MYSQL_PASSWORD
   ```

   **Option B: Environment variables or `-D` flags**
   ```powershell
   $env:DB_USER = "root"
   $env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
   java -cp "out;lib\*" main.Main
   ```

---

## Step 2: Compile and Run the Core Java Backend

Open a terminal in the project root folder (ensure JDK 21 `javac` and `java` are on your PATH or use `"$env:JAVA_HOME\bin\..."`).

### Windows (PowerShell)

1. Compile all Java files into `out/`:

```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
$sources = Get-ChildItem -Path src -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
javac -d out -cp "lib\*" $sources
```

2. Run the Java HTTP server (after configuring `config/db.properties` or `DB_PASSWORD`):

```powershell
java -cp "out;lib\*" main.Main
```

*(Or pass credentials via environment variable without touching any files:)*

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
java -cp "out;lib\*" main.Main
```

### Windows (Command Prompt / CMD)

```cmd
mkdir out
for /R src %f in (*.java) do @echo %f >> sources.txt
javac -d out -cp "lib\*" @sources.txt
del sources.txt
java -cp "out;lib\*" main.Main
```

### macOS / Linux

```bash
mkdir -p out
javac -d out -cp "lib/*" $(find src -name "*.java")
java -cp "out:lib/*" main.Main
```

You should see:

```text
Daily Expense Monitor (Core Java Server)
Running at: http://localhost:8080
```

---

## Step 3: Run the Frontend

Because `Main` registers `StaticFileController` for `/`, simply open your browser and go to:

```text
http://localhost:8080
```

*(Optional alternative: if you open `frontend/login.html` with VS Code Live Server on another port, `frontend/js/common.js` automatically sends API requests to `http://localhost:8080`.)*

---

## Step 4: How to Test Each Feature

1. **Register & Login:**
   - Open `http://localhost:8080` -> click **Create an account**.
   - Register a new user -> log in with your username or email and password.
   - Verify your name appears at the bottom of the dark navy sidebar.
2. **Add Expense:**
   - Click **Add Expense** in the sidebar.
   - Try entering `0` or `-10` -> confirm validation rejects zero/negative amounts.
   - Enter a valid amount (e.g. `150.00`), pick a category (`Food`, `Transport`, `Education`, `Shopping`, `Entertainment`, `Health`, or `Other`), date, payment method, and description -> click **Save Expense**.
3. **Dashboard Totals (Daily & Monthly):**
   - Click **Dashboard** in the sidebar.
   - Confirm **Today's Expenses**, **This Month's Expenses**, **Total Transactions**, and **Recent Transactions** update automatically.
4. **View, Search, Update, and Delete Expenses:**
   - Click **All Expenses** in the sidebar.
   - Search by keyword, filter by category or date range -> click **Filter**.
   - Click **Edit** on a row, change the amount or description, and click **Update Expense**.
   - Click **Delete** on a row and confirm -> verify the row is removed and Dashboard totals recalculate.
5. **Monthly Budget & Warning:**
   - Click **Budget** in the sidebar.
   - Set a monthly budget lower than your current monthly spending (e.g. `100.00`) -> confirm the **Remaining Budget** turns red and the **Budget Exceeded** warning banner appears on both Budget and Dashboard pages.
   - Update the budget above your spending -> confirm **Remaining Budget** turns green.
6. **Reports (Pie Chart & Bar Chart):**
   - Click **Reports** in the sidebar.
   - Verify **Daily**, **Weekly**, and **Monthly** totals, the category breakdown table, the **Pie Chart**, and toggle the **Bar Chart** between Daily, Weekly, and Monthly views.
7. **Persistence & Logout:**
   - Click **Logout** in the sidebar -> log back in -> confirm all saved expenses and budget data are still present from MySQL.
