document.addEventListener("DOMContentLoaded", () => {
    initEditVersionModal();
    initAssetsModal();
    initConfirmForms();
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