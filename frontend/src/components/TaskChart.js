
import React from "react";
import {
    PieChart,
    Pie,
    Cell,
    Tooltip,
    ResponsiveContainer,
} from "recharts";

const COLORS = ["#7487DB", "#E8B86D", "#55A88B", "#D97878", "#A0A8B8"];

function TaskChart({ tasks }) {
    const statuses = ["PENDING", "IN_PROGRESS", "COMPLETED", "DELAYED", "CANCELLED"];

    const data = statuses.map((status) => ({
        name: status.replace("_", " "),
        value: tasks.filter((task) => task.status === status).length,
    }));

    const chartData = data.filter((item) => item.value > 0);

    return (
        <div className="chart-card">
            <div className="section-heading">
                <div>
                    <h3>Task Distribution</h3>
                    <p>Breakdown by current status</p>
                </div>
            </div>

            {tasks.length === 0 ? (
                <p className="empty-message">No task data available.</p>
            ) : (
                <>
                    <ResponsiveContainer width="100%" height={240}>
                        <PieChart>
                            <Pie
                                data={chartData}
                                dataKey="value"
                                nameKey="name"
                                cx="50%"
                                cy="50%"
                                innerRadius={62}
                                outerRadius={90}
                                paddingAngle={4}
                            >
                                {chartData.map((entry, index) => (
                                    <Cell
                                        key={entry.name}
                                        fill={COLORS[index % COLORS.length]}
                                    />
                                ))}
                            </Pie>
                            <Tooltip />
                        </PieChart>
                    </ResponsiveContainer>

                    <div className="chart-legend">
                        {chartData.map((item, index) => (
                            <div className="legend-item" key={item.name}>
                                <span
                                    className="legend-dot"
                                    style={{ background: COLORS[index % COLORS.length] }}
                                />
                                <span>{item.name}</span>
                                <strong>{item.value}</strong>
                            </div>
                        ))}
                    </div>
                </>
            )}
        </div>
    );
}

export default TaskChart;
