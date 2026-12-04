document.addEventListener("DOMContentLoaded", () => {
    initEditVersionModal();
    initAssetsModal();
    initConfirmForms();
    initStatsPolling();
    initVersionSearch();
});

function openModalElement(modal) {
    if (!modal) return;
    modal.style.display = "flex";
    modal.classList.add("is-open");
}

function closeModalElement(modal) {
    if (!modal) return;
    modal.classList.remove("is-open");
    modal.style.display = "none";
}

function bindClose(modal, selector) {
    if (!modal) return;
    modal.querySelectorAll(selector).forEach((el) => {
        el.addEventListener("click", () => closeModalElement(modal));
    });
    modal.addEventListener("click", (e) => {
        if (e.target === modal) closeModalElement(modal);
    });
    document.addEventListener("keydown", (e) => {
        if (e.key === "Escape" && modal.classList.contains("is-open")) closeModalElement(modal);
    });
}

function initConfirmForms() {
    document.addEventListener("submit", (event) => {
        const form = event.target.closest("form[data-confirm]");
        if (!form) return;
        const message = form.getAttribute("data-confirm");
        if (message && !window.confirm(message)) {
            event.preventDefault();
        }
    });
}

function initVersionSearch() {
    const input = document.getElementById("versionSearch");
    const table = document.getElementById("versionsTable");
    if (!input || !table) return;

    const rows = Array.from(table.querySelectorAll("tbody tr.version-row"));

    const applyFilter = () => {
        const term = input.value.trim().toLowerCase();
        rows.forEach((row) => {
            const text = row.textContent.toLowerCase();
            row.style.display = text.includes(term) ? "" : "none";
        });
    };

    input.addEventListener("input", applyFilter);
    input.addEventListener("search", applyFilter);
}

function initEditVersionModal() {
    document.addEventListener("click", (event) => {
        const btn = event.target.closest(".btn-edit-version");
        if (!btn) return;
        event.preventDefault();
        const id = btn.getAttribute("data-id");
        const modal = document.getElementById(`edit-modal-${id}`);
        if (!modal) return;
        bindClose(modal, ".btn-close-edit");
        openModalElement(modal);
    });
}

function initAssetsModal() {
    const modal = document.getElementById("assetsModal");
    const titleEl = document.getElementById("assetsModalTitle");
    const bodyEl = document.getElementById("assetsModalBody");
    const closeBtn = document.getElementById("closeAssetsModal");
    if (!modal || !bodyEl) return;

    const closeModal = () => {
        closeModalElement(modal);
        bodyEl.innerHTML = "";
    };

    document.addEventListener("click", (event) => {
        const btn = event.target.closest(".btn-open-assets");
        if (!btn) return;
        event.preventDefault();
        const versionCode = btn.getAttribute("data-version-code") || "";
        const sourceContainer = document.getElementById(`assets-data-${versionCode}`);
        if (titleEl) titleEl.textContent = `Assets de la version ${versionCode}`;
        bodyEl.innerHTML = "";

        const links = sourceContainer ? sourceContainer.querySelectorAll("a") : [];
        if (links.length === 0) {
            const empty = document.createElement("p");
            empty.className = "muted-sub";
            empty.textContent = "Aucun asset en cache pour cette version.";
            bodyEl.appendChild(empty);
        } else {
            links.forEach((a) => {
                const clone = document.createElement("a");
                clone.href = a.href;
                clone.target = "_blank";
                clone.rel = "noopener noreferrer";
                clone.className = "modal-asset-link";
                clone.textContent = a.textContent;
                bodyEl.appendChild(clone);
            });
        }
        openModalElement(modal);
    });

    if (closeBtn) closeBtn.addEventListener("click", closeModal);
    modal.addEventListener("click", (event) => {
        if (event.target === modal) closeModal();
    });
    document.addEventListener("keydown", (event) => {
        if (event.key === "Escape" && modal.classList.contains("is-open")) closeModal();
    });
}

function initStatsPolling() {
    const setText = (id, value) => {
        const el = document.getElementById(id);
        if (el) el.textContent = value;
    };

    const renderMap = (tbodyId, map) => {
        const tbody = document.getElementById(tbodyId);
        if (!tbody) return;
        tbody.innerHTML = "";
        const entries = map ? Object.entries(map) : [];
        if (entries.length === 0) {
            const tr = document.createElement("tr");
            const td = document.createElement("td");
            td.colSpan = 2;
            td.className = "empty-state";
            td.textContent = "Aucune donnée";
            tr.appendChild(td);
            tbody.appendChild(tr);
            return;
        }
        entries.forEach(([key, value]) => {
            const tr = document.createElement("tr");
            const tdKey = document.createElement("td");
            tdKey.textContent = key;
            if (tbodyId === "stats-topAssets" || tbodyId === "stats-topReferers") {
                tdKey.className = "break-all";
            }
            const tdVal = document.createElement("td");
            tdVal.className = "text-right";
            tdVal.textContent = value;
            tr.appendChild(tdKey);
            tr.appendChild(tdVal);
            tbody.appendChild(tr);
        });
    };

    const refresh = async () => {
        try {
            const res = await fetch("/admin/versions/stats", {
                headers: { "Accept": "application/json" },
                cache: "no-store"
            });
            if (!res.ok) return;
            const s = await res.json();
            setText("stat-totalRequests", s.totalRequests ?? 0);
            setText("stat-totalBytes", s.totalBytes ?? 0);
            setText("stat-activeVersionsCount", s.activeVersionsCount ?? 0);
            setText("stat-requests24h", s.requests24h ?? 0);
            setText("stat-bytes24h", (s.bytes24h ?? 0) + " o");
            setText("stat-requests7d", s.requests7d ?? 0);
            setText("stat-bytes7d", (s.bytes7d ?? 0) + " o");
            renderMap("stats-clientCounts", s.clientCounts);
            renderMap("stats-versionCounts", s.versionCounts);
            renderMap("stats-topAssets", s.topAssets);
            renderMap("stats-topReferers", s.topReferers);
        } catch (e) {
            // silencieux
        }
    };

    refresh();
    const timer = setInterval(refresh, 5000);
    document.addEventListener("visibilitychange", () => {
        if (!document.hidden) refresh();
    });
    window.addEventListener("beforeunload", () => clearInterval(timer));
}