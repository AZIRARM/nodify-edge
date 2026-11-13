function openCreateModal() {
    document.getElementById('createModal').classList.remove('hidden');
}

function closeCreateModal() {
    document.getElementById('createModal').classList.add('hidden');
}

function openDuplicateModal(versionCode) {
    const modal = document.getElementById('duplicateModal');
    if (!modal) return;
    document.getElementById('duplicateCode').value = versionCode;
    modal.classList.remove('hidden');
}

function closeDuplicateModal() {
    document.getElementById('duplicateModal').classList.add('hidden');
}