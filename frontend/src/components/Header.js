
import React from "react";
import { Search, Bell, ChevronDown } from "lucide-react";
import "../styles/Components.css";

function Header({ activePage }) {
    return (
        <header className="top-header">
            <div>
                <h2>{activePage}</h2>
                <p>Monitor and manage your business operations</p>
            </div>

            <div className="header-actions">
                <div className="search-box">
                    <Search size={17} />
                    <input placeholder="Search anything..." />
                </div>

                <button className="notification-btn">
                    <Bell size={19} />
                    <span className="notification-dot"></span>
                </button>

                <div className="profile">
                    <div className="avatar">A</div>
                    <div className="profile-info">
                        <strong>Admin User</strong>
                        <span>Administrator</span>
                    </div>
                    <ChevronDown size={16} />
                </div>
            </div>
        </header>
    );
}

export default Header;
