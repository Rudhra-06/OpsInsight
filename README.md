# OpsInsight 📊🤖
### Intelligent Business Operations & AI-Powered Knowledge Assistant

OpsInsight is a full-stack business operations intelligence platform designed to help organizations monitor operational performance, manage resources, track tasks, and make informed decisions.

It combines a centralized operations management system with a **Gemini-powered Retrieval-Augmented Generation (RAG) assistant**, enabling users to upload business documents, ask questions, and receive context-aware answers grounded in their own knowledge base.

---

## 🚀 Key Features

### 1. Business Operations Dashboard
- Centralized overview of business operations.
- Monitor important operational metrics.
- Track organizational performance and activity.

### 2. Department Management
- Manage organizational departments.
- Maintain department-level information.
- Organize business operations across teams.

### 3. Employee Management
- Maintain employee records.
- Manage employee information and organizational assignments.
- Access employee-related operational data.

### 4. Operational Task Management
- Create and manage operational tasks.
- Track task progress and status.
- Organize day-to-day business activities.

### 5. AI-Powered Knowledge Assistant
An intelligent document-based assistant powered by Google's Gemini API.

**Capabilities:**
- Upload PDF documents directly through the application.
- Extract text from PDFs using PDF.js.
- Split extracted content into smaller chunks.
- Retrieve relevant information using BM25-based retrieval.
- Generate context-aware answers using Gemini.
- Provide answers grounded in uploaded documents.
- Maintain conversation history locally.

**Local-First RAG Architecture:**

Unlike conventional database-heavy RAG implementations, OpsInsight processes and stores its knowledge base directly in the browser.

- PDF documents are stored in IndexedDB.
- Extracted text and document chunks remain in the browser.
- BM25 retrieval happens locally.
- Chat history is stored locally.
- Only the user's question and relevant retrieved context are sent to the Spring Boot backend.
- The backend communicates with Gemini and returns the generated answer.

This approach avoids unnecessary document uploads to external services and eliminates the need for a dedicated vector database for this implementation.

---

## 🏗️ System Architecture

```text
                         OPSINSIGHT
                             |
             +---------------+---------------+
             |                               |
      BUSINESS MODULES                KNOWLEDGE ASSISTANT
             |                               |
     +-------+-------+               +-------+--------+
     |       |       |               |                |
 Dashboard Departments Employees   PDF Upload     Chat Interface
             |       |               |                |
          Tasks                      PDF.js         IndexedDB
             |                       |                |
             |                  Text Extraction       |
             |                       |                |
             |                  Text Chunking         |
             |                       |                |
             |                  BM25 Retrieval         |
             |                       |                |
             |                Relevant Context         |
             |                       |                |
             |                 Spring Boot API         |
             |                       |                |
             |                  Gemini API             |
             |                       |                |
             |                 AI Response             |
             |                       |                |
             +-----------------------+----------------+
                             |
                       APPLICATION UI
```

### Technology Architecture

| Layer | Technologies |
|---|---|
| Frontend | React, JavaScript, CSS |
| Backend | Java, Spring Boot |
| Database | MySQL |
| AI Integration | Google Gemini API |
| RAG | BM25 Retrieval |
| Document Processing | PDF.js |
| Browser Storage | IndexedDB |
| API Communication | REST APIs |
| Build Tools | Maven, npm |

---

## 🛠️ Technology Stack

**Frontend**
- React.js
- JavaScript
- HTML5
- CSS3

**Backend**
- Java 17
- Spring Boot
- Spring Web
- Spring Data JPA
- RESTful APIs

**Database**
- MySQL

**Artificial Intelligence**
- Google Gemini API
- Retrieval-Augmented Generation (RAG)
- BM25-based Information Retrieval
- Context-grounded AI responses

**Document Processing & Storage**
- PDF.js
- IndexedDB

**Development Tools**
- Git
- GitHub
- Maven
- npm
- VS Code

---

## ⚙️ Installation & Setup

### Prerequisites

Ensure the following are installed:

- Java 17 or later
- Node.js and npm
- MySQL
- Git
- Google Gemini API key

### 1. Clone the Repository

```bash
git clone https://github.com/Rudhra-06/OpsInsight.git
cd OpsInsight
```

### 2. Configure MySQL

Create the database:

```sql
CREATE DATABASE opsinsight;
```

Configure your database credentials using environment variables.

### 3. Configure Environment Variables

Set the following environment variables before starting the backend:

| Variable | Description |
|---|---|
| `DB_USERNAME` | MySQL username |
| `DB_PASSWORD` | MySQL password |
| `GEMINI_API_KEY` | Google Gemini API key |
| `AI_CHAT_MODEL` | Gemini model identifier configured for the application |

**Windows PowerShell:**

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:GEMINI_API_KEY="your_gemini_api_key"
$env:AI_CHAT_MODEL="your_configured_gemini_model"
```

Replace the example values with your own credentials.

Never commit API keys, passwords, or other secrets to GitHub.

### 4. Start the Backend

From the project root:

```powershell
.\mvnw.cmd spring-boot:run
```

Backend runs at:

```text
http://localhost:8080
```

### 5. Start the Frontend

Open another terminal:

```bash
cd frontend
npm install
npm start
```

The React application will start at:

```text
http://localhost:3000
```

---

## 🔐 Security & Data Handling

OpsInsight follows a local-first approach for its document-based knowledge assistant.

- Uploaded PDFs are stored in browser IndexedDB.
- Document chunks and chat history remain browser-side.
- Only relevant retrieved context is transmitted to the backend for AI generation.
- Gemini API credentials are configured through environment variables.
- Database credentials are not hardcoded into application configuration.

**Note:** The Gemini API receives the question and retrieved document context to generate responses. Avoid uploading confidential or sensitive documents unless their use with the configured AI service is authorized.

---

## 🧪 Testing

Backend:

```bash
.\mvnw.cmd test
```

Frontend:

```bash
cd frontend
npm test -- --watchAll=false
```

Frontend production build:

```bash
npm run build
```

---

## 🎯 Project Objectives

OpsInsight aims to bridge the gap between traditional business operations management and AI-assisted organizational knowledge discovery.

Its primary objectives are:

1. Centralize business operations and organizational information.
2. Improve visibility into operational activities.
3. Simplify department, employee, and task management.
4. Enable natural-language querying of business documents.
5. Reduce unnecessary server-side document storage through local-first processing.
6. Deliver context-aware AI responses using Retrieval-Augmented Generation.

---

## 🔮 Future Enhancements

- Advanced operational analytics and visual reporting.
- Role-based access control.
- More sophisticated document retrieval and ranking.
- Support for additional document formats.
- Document-level source citations and traceability.
- Expanded AI-powered operational insights.
- Advanced reporting and export capabilities.

---

## 👩‍💻 Developer

**Rudhrashini Murugan**

B.Tech – Computer Science and Business Systems

GitHub: [@Rudhra-06](https://github.com/Rudhra-06)

**Project Repository:** [OpsInsight](https://github.com/Rudhra-06/OpsInsight)

---

*OpsInsight: Turning operational data into actionable intelligence, one insight at a time.*
