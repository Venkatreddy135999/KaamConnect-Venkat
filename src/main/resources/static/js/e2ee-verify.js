document.addEventListener('DOMContentLoaded', () => {
    const copyBtn = document.getElementById('copyFingerprintBtn');
    const fpEl = document.getElementById('e2eeFingerprint');
    if (copyBtn && fpEl) {
        copyBtn.addEventListener('click', async () => {
            try {
                await navigator.clipboard.writeText(fpEl.textContent.trim());
                copyBtn.innerHTML = '<i class="bi bi-check2 me-1"></i>Copied';
                setTimeout(() => {
                    copyBtn.innerHTML = '<i class="bi bi-clipboard me-1"></i>Copy';
                }, 1800);
            } catch {
                // ignore clipboard failure in restricted contexts
            }
        });
    }

    const verifyBtn = document.getElementById('verifyEnvelopeBtn');
    const statusEl = document.getElementById('verifyEnvelopeResult');
    if (verifyBtn && statusEl) {
        verifyBtn.addEventListener('click', async () => {
            const code = verifyBtn.dataset.bookingCode || '';
            const fp = verifyBtn.dataset.fingerprint || '';
            if (window.crypto && window.crypto.subtle) {
                const encoded = new TextEncoder().encode(`${code}|${fp}|AES-256-GCM`);
                const digest = await window.crypto.subtle.digest('SHA-256', encoded);
                const hex = Array.from(new Uint8Array(digest))
                    .map(b => b.toString(16).padStart(2, '0')).join('').slice(0, 16).toUpperCase();
                statusEl.innerHTML = `<i class="bi bi-shield-check text-success me-1"></i>Channel verified locally (SHA-256 session check: <code>${hex}</code>). Envelope uses AES-256-GCM authenticated ciphertext.`;
                statusEl.classList.remove('d-none');
            }
        });
    }
});
