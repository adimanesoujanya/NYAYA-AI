# NYAYA AI — AI-Powered Indian Legal Assistant

> **Tagline:** Know Your Rights. Understand the Law. Access Justice.  
> **Disclaimer:** NYAYA AI provides legal information for educational awareness only and is not a substitute for advice from a qualified advocate or lawyer.

---

## Project Architecture

```
NYAYA-AI/
├── frontend/                  # HTML5, CSS3, Bootstrap 5, Font Awesome, Vanilla JS
├── nyaya-backend/             # Java 21 + Spring Boot 3.4.2 (REST APIs, JWT, BCrypt, JPA)
├── nyaya-ai-service/          # Python Flask AI Service (RAG, Google Gemini, PyMuPDF)
├── database/schema.sql        # MySQL 8.0 schema (nyaya_ai_db, 10 tables)
└── NYAYA-AI-Postman-Collection.json
```

---

## Step-by-Step Local Startup Guide

### 1. MySQL Database (`nyaya_ai_db`)
In MySQL 8.0 Command Line Client or MySQL Workbench:
```sql
SOURCE C:/Users/Admin/OneDrive/Desktop/NYAYA-AI/database/schema.sql;
```

### 2. Python Flask AI Service (Port `5000`)
```powershell
cd "C:\Users\Admin\OneDrive\Desktop\NYAYA-AI\nyaya-ai-service"
copy .env.example .env   # Optionally set GEMINI_API_KEY in .env
.\venv\Scripts\python.exe app.py
```
Verify: `http://localhost:5000/health`

### 3. Java Spring Boot Backend (Port `8080`)
```powershell
$env:MYSQL_USER="root"
$env:MYSQL_PASSWORD="YOUR_MYSQL_PASSWORD"
cd "C:\Users\Admin\OneDrive\Desktop\NYAYA-AI\nyaya-backend"
mvn spring-boot:run
```
Verify: `http://localhost:8080/api/health`

### 4. Frontend (VS Code Live Server on Port `5500`)
1. Open `C:\Users\Admin\OneDrive\Desktop\NYAYA-AI\frontend` in VS Code.
2. Right-click `index.html` → **Open with Live Server** (`http://127.0.0.1:5500` or `http://localhost:5500`).
3. Register a new citizen account (`register.html`) to receive a JWT token and interact with all modules backed by MySQL + Spring Boot + Python Flask.

---

## Testing
- **Spring Boot Suite:** `cd nyaya-backend && mvn test`
- **Python Flask Suite:** `cd nyaya-ai-service && .\venv\Scripts\python.exe -m unittest discover -s tests -v`
- **Postman:** Import `NYAYA-AI-Postman-Collection.json` into Postman.
