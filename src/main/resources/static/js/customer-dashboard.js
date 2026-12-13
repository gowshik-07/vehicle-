let customerBookings = [];
let customerPayments = [];
let dashPayModal = null;

document.addEventListener('DOMContentLoaded', async () => {
    DRIVEON.renderNavbar('bookings');
    if (!DRIVEON.isLoggedIn()) {
        window.location.href = '/login.html?redirect=/customer-dashboard.html';
        return;
    }
    if (DRIVEON.isAdmin()) {
        window.location.href = '/admin-dashboard.html';
        return;
    }

    dashPayModal = new bootstrap.Modal(document.getElementById('dashPayModal'));
    document.getElementById('profileUpdateForm').addEventListener('submit', handleProfileSave);
    document.getElementById('dashPayForm').addEventListener('submit', handleDashPayment);

    await loadDashboardData();
});

async function loadDashboardData() {
    try {
        const [profile, bookings, payments] = await Promise.all([
            DRIVEON.api('/api/profile'),
            DRIVEON.api('/api/bookings/my'),
            DRIVEON.api('/api/payments/my')
        ]);

        customerBookings = bookings;
        customerPayments = payments;

        document.getElementById('sidebarCustomerName').textContent = profile.name;
        document.getElementById('profName').value = profile.name || '';
        document.getElementById('profEmail').value = profile.email || '';
        document.getElementById('profPhone').value = profile.phone || '';
        document.getElementById('profLicense').value = profile.drivingLicense || '';
        document.getElementById('profAddress').value = profile.address || '';

        const upcoming = bookings.filter(b => b.bookingStatus === 'PENDING' || b.bookingStatus === 'CONFIRMED').length;
        const active = bookings.filter(b => b.bookingStatus === 'ACTIVE').length;
        const completed = bookings.filter(b => b.bookingStatus === 'COMPLETED').length;
        const totalPaid = payments
            .filter(p => p.paymentStatus === 'PAID')
            .reduce((sum, p) => sum + Number(p.amount), 0);

        document.getElementById('kpiUpcoming').textContent = upcoming;
        document.getElementById('kpiActive').textContent = active;
        document.getElementById('kpiCompleted').textContent = completed;
        document.getElementById('kpiTotalSpent').textContent = DRIVEON.formatCurrency(totalPaid);

        renderCustomerBookings();
        renderCustomerPayments();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

function switchCustomerTab(tabName, btn) {
    document.querySelectorAll('.customer-tab').forEach(el => el.classList.add('d-none'));
    document.getElementById(`tab-${tabName}`).classList.remove('d-none');
    document.querySelectorAll('.sidebar-nav-btn').forEach(b => b.classList.remove('active'));
    if (btn) btn.classList.add('active');
}

function renderCustomerBookings() {
    const filter = document.getElementById('custBookingFilter').value;
    let list = customerBookings;
    if (filter === 'UPCOMING') {
        list = list.filter(b => b.bookingStatus === 'PENDING' || b.bookingStatus === 'CONFIRMED');
    } else if (filter !== 'ALL') {
        list = list.filter(b => b.bookingStatus === filter);
    }

    const container = document.getElementById('customerBookingsList');
    if (!list.length) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="bi bi-calendar2-x fs-1 text-secondary"></i>
                <h5 class="fw-bold mt-2">No Bookings Found</h5>
                <p class="small text-secondary">Ready to hit the road? Explore our fleet and book your first ride.</p>
                <a href="/vehicles.html" class="btn btn-cyan btn-sm">Explore Vehicles</a>
            </div>`;
        return;
    }

    container.innerHTML = list.map(b => {
        const canCancel = b.bookingStatus === 'PENDING' || b.bookingStatus === 'CONFIRMED';
        const canPay = b.bookingStatus !== 'CANCELLED' && b.paymentStatus !== 'PAID';

        return `
        <div class="driveon-card p-3">
            <div class="row align-items-center g-3">
                <div class="col-md-2">
                    <img src="${DRIVEON.escapeHtml(b.vehicleImageUrl || '/images/car-creta.svg')}" class="w-100 rounded-3" style="height: 85px; object-fit: cover;">
                </div>
                <div class="col-md-6">
                    <div class="d-flex flex-wrap gap-2 align-items-center mb-1">
                        <span class="font-monospace fw-bold text-primary small">${DRIVEON.escapeHtml(b.bookingCode)}</span>
                        <span class="status-pill status-${b.bookingStatus}">${b.bookingStatus}</span>
                        <span class="status-pill status-${b.paymentStatus}">Pay: ${b.paymentStatus}</span>
                    </div>
                    <h6 class="fw-bold mb-1">${DRIVEON.escapeHtml(b.vehicleName)}</h6>
                    <div class="small text-secondary">
                        <i class="bi bi-clock me-1"></i>${DRIVEON.formatDateTime(b.startDateTime)} &rarr; ${DRIVEON.formatDateTime(b.endDateTime)}
                        (${b.durationUnits} ${b.rentalType === 'HOURLY' ? 'hr' : 'day'})
                    </div>
                    ${b.returnOdometer ? `<div class="small text-success mt-1"><i class="bi bi-speedometer2 me-1"></i>Distance Driven: ${(b.returnOdometer - (b.pickupOdometer || 0)).toFixed(1)} km</div>` : ''}
                </div>
                <div class="col-md-4 text-md-end">
                    <div class="fs-5 fw-bold text-navy mb-2">${DRIVEON.formatCurrency(b.totalAmount)}</div>
                    <div class="d-flex flex-wrap gap-2 justify-content-md-end">
                        ${canPay ? `<button class="btn btn-cyan btn-sm" onclick="openDashPay(${b.bookingId}, ${b.totalAmount})">Pay Now</button>` : ''}
                        <button class="btn btn-outline-secondary btn-sm" onclick="downloadBookingReceipt(${b.bookingId})">
                            <i class="bi bi-download"></i> Receipt
                        </button>
                        ${canCancel ? `<button class="btn btn-outline-danger btn-sm" onclick="cancelMyBooking(${b.bookingId}, '${DRIVEON.escapeHtml(b.bookingCode)}')">Cancel</button>` : ''}
                    </div>
                </div>
            </div>
        </div>`;
    }).join('');
}

function renderCustomerPayments() {
    const tbody = document.getElementById('customerPaymentsBody');
    if (!customerPayments.length) {
        tbody.innerHTML = `<tr><td colspan="7" class="text-center py-4 text-secondary">No payment transactions recorded yet.</td></tr>`;
        return;
    }
    tbody.innerHTML = customerPayments.map(p => `
        <tr>
            <td class="font-monospace small fw-bold">${DRIVEON.escapeHtml(p.transactionId)}</td>
            <td class="small">${DRIVEON.escapeHtml(p.bookingCode)}</td>
            <td class="small">${DRIVEON.escapeHtml(p.vehicleName)}</td>
            <td class="small">${p.paymentMethod}</td>
            <td class="fw-bold">${DRIVEON.formatCurrency(p.amount)}</td>
            <td><span class="status-pill status-${p.paymentStatus}">${p.paymentStatus}</span></td>
            <td class="small text-secondary">${DRIVEON.formatDateTime(p.paidAt)}</td>
        </tr>`).join('');
}

async function cancelMyBooking(bookingId, code) {
    const confirmed = await DRIVEON.confirmDialog(
        'Cancel Booking',
        `Are you sure you want to cancel booking ${code}? Any paid amount will be marked refunded and the vehicle will be released.`,
        'Yes, Cancel Booking',
        'btn-danger'
    );
    if (!confirmed) return;

    try {
        await DRIVEON.api(`/api/bookings/${bookingId}/cancel`, { method: 'PUT' });
        DRIVEON.toast(`Booking ${code} cancelled and vehicle released.`, 'success');
        await loadDashboardData();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

function openDashPay(bookingId, amount) {
    document.getElementById('dashPayBookingId').value = bookingId;
    document.getElementById('dashPayAmount').textContent = DRIVEON.formatCurrency(amount);
    dashPayModal.show();
}

async function handleDashPayment(e) {
    e.preventDefault();
    const bookingId = Number(document.getElementById('dashPayBookingId').value);
    const paymentMethod = document.getElementById('dashPayMethod').value;
    const paymentReference = document.getElementById('dashPayRef').value.trim();

    try {
        const res = await DRIVEON.api('/api/payments', {
            method: 'POST',
            body: JSON.stringify({ bookingId, paymentMethod, paymentReference, simulateFailure: false })
        });
        dashPayModal.hide();
        DRIVEON.toast(`Payment confirmed! TXN: ${res.transactionId}`, 'success');
        await loadDashboardData();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

async function handleProfileSave(e) {
    e.preventDefault();
    const payload = {
        name: document.getElementById('profName').value.trim(),
        phone: document.getElementById('profPhone').value.trim(),
        drivingLicense: document.getElementById('profLicense').value.trim(),
        address: document.getElementById('profAddress').value.trim()
    };

    try {
        const updated = await DRIVEON.api('/api/profile', {
            method: 'PUT',
            body: JSON.stringify(payload)
        });
        DRIVEON.saveAuth(updated);
        DRIVEON.renderNavbar('bookings');
        document.getElementById('sidebarCustomerName').textContent = updated.name;
        DRIVEON.toast('Profile updated successfully.', 'success');
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

function downloadBookingReceipt(bookingId) {
    const b = customerBookings.find(item => item.bookingId === bookingId);
    if (!b) return;
    const lines = [
        '============================================',
        '           DRIVEON BOOKING RECEIPT          ',
        '============================================',
        `Booking Code   : ${b.bookingCode}`,
        `Status         : ${b.bookingStatus}`,
        `Payment Status : ${b.paymentStatus}`,
        `Customer       : ${b.customerName} (${b.customerEmail})`,
        `Vehicle        : ${b.vehicleName} (${b.registrationNumber})`,
        `Pickup         : ${DRIVEON.formatDateTime(b.startDateTime)}`,
        `Return         : ${DRIVEON.formatDateTime(b.endDateTime)}`,
        `Rental Type    : ${b.rentalType} (${b.durationUnits} units)`,
        `Base Amount    : ${DRIVEON.formatCurrency(b.baseRentalAmount)}`,
        `Additional Fee : ${DRIVEON.formatCurrency(b.additionalCharges)}`,
        `Discount       : -${DRIVEON.formatCurrency(b.discountAmount)}`,
        `Deposit        : ${DRIVEON.formatCurrency(b.securityDeposit)}`,
        `Final Amount   : ${DRIVEON.formatCurrency(b.totalAmount)}`,
        '============================================'
    ].join('\n');

    const blob = new Blob([lines], { type: 'text/plain' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = `DRIVEON-Receipt-${b.bookingCode}.txt`;
    a.click();
}
