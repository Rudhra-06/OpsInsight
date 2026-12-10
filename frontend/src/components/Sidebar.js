
import React from "react";
import {
    LayoutDashboard,
    Building2,
    Users,
    ClipboardList,
    BarChart3,
    Settings,
    Activity,
    BrainCircuit,
} from "lucide-react";
import "../styles/Sidebar.css";

const menuItems = [
    { name: "Overview", icon: LayoutDashboard },
    { name: "Departments", icon: Building2 },
    { name: "Employees", icon: Users },
    { name: "Tasks", icon: ClipboardList },
    { name: "Analytics", icon: BarChart3 },
    { name: "AI Assistant", icon: BrainCircuit },
    { name: "Settings", icon: Settings },
];

function Sidebar({ activePage, setActivePage }) {
    return (
        <aside className="sidebar">
            <div className="brand">
                <div className="brand-icon">
                    <Activity size={23} />
                </div>
                <div>
                    <h2>OpsInsight</h2>
                    <span>BUSINESS INTELLIGENCE</span>
                </div>
            </div>

            <div className="sidebar-section">WORKSPACE</div>

            <nav className="sidebar-menu">
                {menuItems.map((item) => {
                    const Icon = item.icon;

                    return (
                        <button
                            key={item.name}
                            className={`nav-item ${activePage === item.name ? "active" : ""
                                }`}
                            onClick={() => setActivePage(item.name)}
                        >
                            <Icon size={19} />
                            <span>{item.name}</span>
                        </button>
                    );
                })}
            </nav>

            <div className="sidebar-footer">
                <div className="status-dot"></div>
                <span>System Operational</span>
            </div>
        </aside>
    );
}

export default Sidebar;
