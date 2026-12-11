
import React, { useState } from "react";

import Sidebar from "./components/Sidebar";
import Header from "./components/Header";
import Dashboard from "./pages/Dashboard";
import Departments from "./pages/Departments";
import Employees from "./pages/Employees";
import Tasks from "./pages/Tasks";
import Analytics from "./pages/Analytics";
import Settings from "./pages/Settings";
import KnowledgeAssistant from "./pages/KnowledgeAssistant";

import "./App.css";

function App() {
  const [activePage, setActivePage] = useState("Overview");

  return (
    <div className="app-layout">
      <Sidebar
        activePage={activePage}
        setActivePage={setActivePage}
      />

      <main className="main-content">
        <Header activePage={activePage} />

        <div className="page-container">
          {activePage === "Overview" && <Dashboard />}

          {activePage === "AI Assistant" && <KnowledgeAssistant />}

          {activePage === "Departments" && <Departments />}
          {activePage === "Employees" && <Employees />}
          {activePage === "Tasks" && <Tasks />}
          {activePage === "Analytics" && <Analytics />}
          {activePage === "Settings" && <Settings />}
        </div>
      </main>
    </div>
  );
}

export default App;
