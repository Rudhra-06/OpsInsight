
import React, { useState } from "react";

import Sidebar from "./components/Sidebar";
import Header from "./components/Header";
import Dashboard from "./pages/Dashboard";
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

          {activePage !== "Overview" && activePage !== "AI Assistant" && (
            <div className="placeholder-page">
              <h2>{activePage}</h2>
              <p>This module will be implemented next.</p>
            </div>
          )}
        </div>
      </main>
    </div>
  );
}

export default App;
