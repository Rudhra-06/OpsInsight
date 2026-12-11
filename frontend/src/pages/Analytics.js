import React, { useEffect, useState } from "react";
import { AlertTriangle, CheckCircle2, ClipboardList, RefreshCw, Users } from "lucide-react";
import {
  BarChart, Bar, CartesianGrid, Legend, LineChart, Line,
  PieChart, Pie, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from "recharts";
import { getAnalytics } from "../services/api";
import "../styles/Management.css";

const COLORS = ["#7487DB", "#55A88B", "#E8B86D", "#D97878", "#9477C8"];

function Analytics() {
  const [analytics, setAnalytics] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = async () => {
    try {
      setLoading(true);
      setError("");
      const response = await getAnalytics();
      setAnalytics(response.data);
    } catch (err) {
      setError("Unable to load analytics.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  if (loading) return <div className="loading">Loading analytics...</div>;
  if (error) return <div className="error-container"><AlertTriangle size={32} /><h3>Analytics unavailable</h3><p>{error}</p><button onClick={load}>Retry</button></div>;

  return (
    <div className="management-page">
      <div className="page-heading"><div><h1>Analytics</h1><p>Live operational performance derived from your database.</p></div><button className="secondary-btn" onClick={load}><RefreshCw size={16} /> Refresh</button></div>
      <div className="analytics-kpis">
        <article><ClipboardList /><div><span>Total tasks</span><strong>{analytics.totalTasks}</strong></div></article>
        <article><CheckCircle2 /><div><span>Completion rate</span><strong>{analytics.completionRate}%</strong></div></article>
        <article><Users /><div><span>Active employees</span><strong>{analytics.activeEmployees}</strong></div></article>
        <article><AlertTriangle /><div><span>Overdue tasks</span><strong>{analytics.overdueTasks}</strong></div></article>
      </div>
      <div className="analytics-grid">
        <section className="chart-card"><div className="section-heading"><div><h3>Task Status</h3><p>Current distribution</p></div></div><ResponsiveContainer width="100%" height={260}><PieChart><Pie data={analytics.statusDistribution} dataKey="value" nameKey="name" innerRadius={55} outerRadius={90} paddingAngle={3}>{analytics.statusDistribution.map((entry, index) => <Cell key={entry.name} fill={COLORS[index % COLORS.length]} />)}</Pie><Tooltip /><Legend /></PieChart></ResponsiveContainer></section>
        <section className="chart-card"><div className="section-heading"><div><h3>Priority Distribution</h3><p>Workload by urgency</p></div></div><ResponsiveContainer width="100%" height={260}><BarChart data={analytics.priorityDistribution}><CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="name" /><YAxis allowDecimals={false} /><Tooltip /><Bar dataKey="value" fill="#7487DB" radius={[5, 5, 0, 0]} /></BarChart></ResponsiveContainer></section>
        <section className="chart-card wide-chart"><div className="section-heading"><div><h3>Department Performance</h3><p>Completion rate by department</p></div></div><ResponsiveContainer width="100%" height={300}><BarChart data={analytics.departmentPerformance} margin={{ left: -15 }}><CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="name" tick={{ fontSize: 11 }} /><YAxis domain={[0, 100]} /><Tooltip /><Bar dataKey="completionRate" name="Completion %" fill="#55A88B" radius={[5, 5, 0, 0]} /></BarChart></ResponsiveContainer></section>
        <section className="chart-card"><div className="section-heading"><div><h3>Overdue Task Trend</h3><p>Past six months</p></div></div><ResponsiveContainer width="100%" height={300}><LineChart data={analytics.overdueTrend}><CartesianGrid strokeDasharray="3 3" vertical={false} /><XAxis dataKey="month" /><YAxis allowDecimals={false} /><Tooltip /><Line type="monotone" dataKey="overdue" stroke="#D97878" strokeWidth={3} dot={{ r: 4 }} /></LineChart></ResponsiveContainer></section>
      </div>
    </div>
  );
}

export default Analytics;
