import React, { useEffect, useRef, useState } from "react";
import { Bell, Check, Monitor, Save } from "lucide-react";
import "../styles/Management.css";

const defaults = {
  notifications: true,
  weeklySummary: true,
  compactTables: false,
  timezone: "Asia/Kolkata",
};

function Settings() {
  const [settings, setSettings] = useState(() => {
    try {
      const stored = localStorage.getItem("opsinsight-settings");
      return stored ? { ...defaults, ...JSON.parse(stored) } : defaults;
    } catch {
      return defaults;
    }
  });
  const [saved, setSaved] = useState(false);
  const savedTimer = useRef(null);

  useEffect(() => {
    document.body.classList.toggle("compact-tables", settings.compactTables);
    return () => document.body.classList.remove("compact-tables");
  }, [settings.compactTables]);

  useEffect(() => () => window.clearTimeout(savedTimer.current), []);

  const update = (key, value) => setSettings((current) => ({ ...current, [key]: value }));

  const save = (event) => {
    event.preventDefault();
    localStorage.setItem("opsinsight-settings", JSON.stringify(settings));
    setSaved(true);
    window.clearTimeout(savedTimer.current);
    savedTimer.current = window.setTimeout(() => setSaved(false), 2200);
  };

  return (
    <div className="management-page">
      <div className="page-heading"><div><h1>Settings</h1><p>Configure your local OpsInsight workspace preferences.</p></div></div>
      <form className="settings-layout" onSubmit={save}>
        <section className="settings-card">
          <div className="settings-title"><Bell size={20} /><div><h3>Notifications</h3><p>Choose which operational updates you receive.</p></div></div>
          <label className="toggle-row"><span><strong>Task notifications</strong><small>Receive alerts for status changes and assignments.</small></span><input type="checkbox" checked={settings.notifications} onChange={(e) => update("notifications", e.target.checked)} /></label>
          <label className="toggle-row"><span><strong>Weekly summary</strong><small>Include an operational summary in your weekly report.</small></span><input type="checkbox" checked={settings.weeklySummary} onChange={(e) => update("weeklySummary", e.target.checked)} /></label>
        </section>
        <section className="settings-card">
          <div className="settings-title"><Monitor size={20} /><div><h3>Workspace display</h3><p>Personalise how management tables appear.</p></div></div>
          <label className="toggle-row"><span><strong>Compact tables</strong><small>Reduce spacing for denser operational lists.</small></span><input type="checkbox" checked={settings.compactTables} onChange={(e) => update("compactTables", e.target.checked)} /></label>
          <label className="settings-select"><span>Workspace timezone</span><select value={settings.timezone} onChange={(e) => update("timezone", e.target.value)}><option value="Asia/Kolkata">Asia/Kolkata</option><option value="UTC">UTC</option><option value="America/New_York">America/New_York</option><option value="Europe/London">Europe/London</option></select></label>
        </section>
        <div className="settings-actions"><span>{saved && <><Check size={16} /> Settings saved</>}</span><button className="primary-btn" type="submit"><Save size={16} /> Save Settings</button></div>
      </form>
    </div>
  );
}

export default Settings;
