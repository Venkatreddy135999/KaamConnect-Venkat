document.addEventListener('DOMContentLoaded', () => {
    // Auto-show Bootstrap toasts rendered from Spring flash attributes
    document.querySelectorAll('.toast.kc-auto-toast').forEach(el => {
        if (window.bootstrap && bootstrap.Toast) {
            new bootstrap.Toast(el, { delay: 4800 }).show();
        }
    });

    // Dynamic role-based onboarding toggle on registration form
    const roleRadios = document.querySelectorAll('input[name="role"]');
    const workerFields = document.getElementById('worker-onboarding-fields');
    if (roleRadios.length && workerFields) {
        const syncWorkerFields = () => {
            const selected = document.querySelector('input[name="role"]:checked');
            const isWorker = selected && selected.value === 'WORKER';
            workerFields.classList.toggle('d-none', !isWorker);
        };
        roleRadios.forEach(r => r.addEventListener('change', syncWorkerFields));
        syncWorkerFields();
    }

    // Confirm action buttons (reject/cancel/delete)
    document.querySelectorAll('[data-confirm]').forEach(form => {
        form.addEventListener('submit', event => {
            const msg = form.getAttribute('data-confirm') || 'Are you sure?';
            if (!window.confirm(msg)) {
                event.preventDefault();
            }
        });
    });

    // Fill demo credentials on login page when user clicks a pill
    document.querySelectorAll('[data-demo-email]').forEach(btn => {
        btn.addEventListener('click', () => {
            const emailInput = document.getElementById('loginEmail');
            const passInput = document.getElementById('loginPassword');
            if (emailInput && passInput) {
                emailInput.value = btn.dataset.demoEmail;
                passInput.value = btn.dataset.demoPassword;
                emailInput.focus();
            }
        });
    });
});
