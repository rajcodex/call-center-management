
const runIdInput = document.getElementById("run-id-input");
const connectButton = document.getElementById("connect-btn");
const latestRunButton = document.getElementById("latest-run-btn");

let eventSource = null;

function escapeHtml(value) {

    if (value === null || value === undefined) {
        return "-";
    }

    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

function connectDashboard() {

    const runId = runIdInput.value.trim();

    if (!runId) {
        alert("Please enter a run ID");
        return;
    }

    if (eventSource) {
        eventSource.close();
    }

    document.getElementById("current-run").textContent =
        "Current Run: " + runId;

    eventSource = new EventSource(
        `/api/stats/stream?run_id=${encodeURIComponent(runId)}`
    );

    eventSource.onopen = function () {

        updateConnectionStatus(true);
        fetchDashboard(runId);
    };

    eventSource.onerror = function () {

        updateConnectionStatus(false);
    };

    eventSource.addEventListener("stats", function () {

        fetchDashboard(runId);
    });

    fetchDashboard(runId);
}

async function fetchDashboard(runId) {

    try {

        const response = await fetch(
            `/api/dashboard?run_id=${encodeURIComponent(runId)}`
        );

        if (!response.ok) {
            console.error("Unable to fetch dashboard");
            return;
        }

        const dashboard = await response.json();

        renderDashboard(dashboard);

    } catch (error) {

        console.error("Dashboard fetch failed:", error);
    }
}

function renderDashboard(dashboard) {

    renderStats(dashboard.stats);
    renderAgents(dashboard.agents || []);
    renderWaitingCalls(dashboard.waitingCalls || []);
    renderRecentCalls(dashboard.recentCalls || []);

    document.getElementById("last-updated").textContent =
        dashboard.currentEventTime
            ? "Latest event: " + new Date(
                dashboard.currentEventTime
            ).toLocaleString()
            : "Latest event: -";
}

function renderStats(stats) {

    if (!stats) {
        return;
    }

    document.getElementById("total-calls").textContent =
        stats.total_calls ?? 0;

    document.getElementById("answered").textContent =
        stats.answered ?? 0;

    document.getElementById("abandoned").textContent =
        stats.abandoned ?? 0;

    document.getElementById("in-progress").textContent =
        stats.in_progress ?? 0;

    document.getElementById("waiting").textContent =
        stats.waiting ?? 0;

    document.getElementById("avg-wait").textContent =
        (stats.avg_wait_seconds ?? 0) + " sec";

    document.getElementById("sla").textContent =
        (stats.sla_percent ?? 0) + "%";

    const agents = stats.agents || {};

    document.getElementById("available").textContent =
        agents.available ?? 0;

    document.getElementById("on-call").textContent =
        agents.on_call ?? 0;

    document.getElementById("break").textContent =
        agents.break ?? 0;

    document.getElementById("offline").textContent =
        agents.offline ?? 0;
}

function renderAgents(agents) {

    const tbody = document.getElementById("agents-table");

    if (agents.length === 0) {
        tbody.innerHTML =
            '<tr><td colspan="3">No agents found</td></tr>';
        return;
    }

    tbody.innerHTML = agents.map(agent => `
        <tr>
            <td>${escapeHtml(agent.agentId)}</td>
            <td>${escapeHtml(agent.name)}</td>
            <td>
                <span class="agent-status">
                    ${escapeHtml(agent.status)}
                </span>
            </td>
        </tr>
    `).join("");
}

function renderWaitingCalls(calls) {

    const tbody = document.getElementById("waiting-table");

    if (calls.length === 0) {
        tbody.innerHTML =
            '<tr><td colspan="5">No waiting calls</td></tr>';
        return;
    }

    tbody.innerHTML = calls.map(call => `
        <tr>
            <td>${escapeHtml(call.callId)}</td>
            <td>${escapeHtml(call.callerNumber)}</td>
            <td>${escapeHtml(call.queueName)}</td>
            <td>${escapeHtml(call.agentId)}</td>
            <td>${escapeHtml(call.waitedSeconds)} sec</td>
        </tr>
    `).join("");
}

function renderRecentCalls(calls) {

    const tbody = document.getElementById("recent-table");

    if (calls.length === 0) {
        tbody.innerHTML =
            '<tr><td colspan="5">No recent calls</td></tr>';
        return;
    }

    tbody.innerHTML = calls.map(call => `
        <tr>
            <td>${escapeHtml(call.callId)}</td>
            <td>${escapeHtml(call.callerNumber)}</td>
            <td>${escapeHtml(call.queueName)}</td>
            <td>${escapeHtml(call.agentId)}</td>
            <td>${escapeHtml(call.outcome)}</td>
        </tr>
    `).join("");
}

function updateConnectionStatus(connected) {

    const status = document.getElementById("connection-status");

    if (connected) {

        status.textContent = "Connected";
        status.className = "status connected";

    } else {

        status.textContent = "Disconnected / Reconnecting";
        status.className = "status disconnected";
    }
}

connectButton.addEventListener("click", connectDashboard);

runIdInput.addEventListener("keydown", function (event) {

    if (event.key === "Enter") {
        connectDashboard();
    }
});

latestRunButton.addEventListener("click", async function () {

    try {

        const response = await fetch("/api/dashboard/latest-run");

        if (!response.ok) {
            alert("No simulator run found yet");
            return;
        }

        const data = await response.json();

        runIdInput.value = data.runId;

        connectDashboard();

    } catch (error) {

        console.error(error);
        alert("Unable to find latest run");
    }
});
