document.addEventListener('DOMContentLoaded', () => {
    const hoursInput = document.getElementById('estimatedHours');
    const workerIdInput = document.getElementById('bookingWorkerId');
    if (!hoursInput || !workerIdInput) return;

    const fmt = val => '₹' + Number(val || 0).toLocaleString('en-IN', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });

    const updateEstimate = async () => {
        const workerId = workerIdInput.value;
        const hours = Math.max(1, Math.min(12, parseInt(hoursInput.value || '1', 10)));
        try {
            const res = await fetch(`/bookings/api/estimate?workerId=${encodeURIComponent(workerId)}&hours=${hours}`);
            if (!res.ok) return;
            const data = await res.json();

            const elHours = document.getElementById('est-hours');
            const elSubtotal = document.getElementById('est-subtotal');
            const elDiscountRow = document.getElementById('est-discount-row');
            const elDiscount = document.getElementById('est-discount');
            const elTotal = document.getElementById('est-total');
            const elMinNotice = document.getElementById('est-min-notice');

            if (elHours) elHours.textContent = data.billableHours + (data.billableHours === 1 ? ' hr' : ' hrs');
            if (elSubtotal) elSubtotal.textContent = fmt(data.subtotal);
            if (elTotal) elTotal.textContent = fmt(data.totalAmount);
            if (elDiscountRow && elDiscount) {
                elDiscountRow.classList.toggle('d-none', !data.firstUserDiscountEligible);
                elDiscount.textContent = '− ' + fmt(data.discountAmount);
            }
            if (elMinNotice) {
                elMinNotice.classList.toggle('d-none', data.minimumHours <= 1);
            }
        } catch (err) {
            console.warn('Could not refresh price estimate', err);
        }
    };

    hoursInput.addEventListener('change', updateEstimate);
    hoursInput.addEventListener('input', updateEstimate);
});
