let allVehicles = [];
let createdBooking = null;
let latestPayment = null;

document.addEventListener('DOMContentLoaded', async () => {
    DRIVEON.renderNavbar('bookings');
    DRIVEON.renderFooter();

    if (!DRIVEON.isLoggedIn() || DRIVEON.isAdmin()) {
        document.getElementById('bookingAuthAlert').classList.remove('d-none');
    }

    initDefaultDateTimes();
    await loadVehiclesForSelect();

    ['bookingVehicleSelect', 'pickupDateTime', 'returnDateTime', 'typeHourly', 'typeDaily'].forEach(id => {
        document.getElementById(id).addEventListener('change', calculateLivePrice);
    });

    document.getElementById('bookingForm').addEventListener('submit', handleCreateBooking);
    document.getElementById('paymentMethodSelect').addEventListener('change', updatePaymentLabel);
    document.getElementById('paymentForm').addEventListener('submit', handlePaymentSubmit);
});

function initDefaultDateTimes() {
    const params = new URLSearchParams(window.location.search);
    const startParam = params.get('start');
    const endParam = params.get('end');

    const now = new Date();
    const start = startParam ? new Date(startParam) : new Date(now.getTime() + 15 * 60000);
    const end = endParam ? new Date(endParam) : new Date(start.getTime() + 4 * 3600000);

    document.getElementById('pickupDateTime').value = toLocalInputString(start);
    document.getElementById('returnDateTime').value = toLocalInputString(end);
}

function toLocalInputString(d) {
    const pad = (n) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

async function loadVehiclesForSelect() {
    const select = document.getElementById('bookingVehicleSelect');
    try {
        allVehicles = await DRIVEON.api('/api/vehicles', { silent: true });
        const available = allVehicles.filter(v => v.availability);
        const list = available.length ? available : allVehicles;

        select.innerHTML = list.map(v => `
            <option value="${v.vehicleId}" ${!v.availability ? 'disabled' : ''}>
                ${DRIVEON.escapeHtml(v.fullName)} (${DRIVEON.escapeHtml(v.categoryDisplayName)}) - ${DRIVEON.formatCurrency(v.hourlyRate)}/hr | ${DRIVEON.formatCurrency(v.dailyRate)}/day ${!v.availability ? '[Booked]' : ''}
            </option>`).join('');

        const params = new URLSearchParams(window.location.search);
        const reqId = params.get('vehicleId');
        if (reqId && list.some(v => String(v.vehicleId) === String(reqId))) {
            select.value = reqId;
        }
        calculateLivePrice();
    } catch (err) {
        DRIVEON.toast('Failed to load vehicles: ' + err.message, 'error');
    }
}

async function calculateLivePrice() {
    const vehicleId = document.getElementById('bookingVehicleSelect').value;
    const rentalType = document.querySelector('input[name="rentalType"]:checked').value;
    const startDateTime = document.getElementById('pickupDateTime').value;
    const endDateTime = document.getElementById('returnDateTime').value;

    const v = allVehicles.find(item => String(item.vehicleId) === String(vehicleId));
    if (v) {
        document.getElementById('selectedVehicleMini').innerHTML = `
            <img src="${DRIVEON.escapeHtml(v.imageUrl || '/images/car-creta.svg')}" class="rounded-3" style="width:82px;height:56px;object-fit:cover;">
            <div>
                <div class="fw-bold">${DRIVEON.escapeHtml(v.fullName)}</div>
                <div class="small text-secondary">${DRIVEON.escapeHtml(v.specificationSummary)}</div>
            </div>`;
    }

    if (!vehicleId || !startDateTime || !endDateTime) return;
    if (new Date(endDateTime) <= new Date(startDateTime)) {
        document.getElementById('pbTotal').textContent = 'Invalid Dates';
        return;
    }

    try {
        const pb = await DRIVEON.api('/api/pricing/calculate', {
            method: 'POST',
            silent: true,
            body: JSON.stringify({ vehicleId: Number(vehicleId), rentalType, startDateTime, endDateTime })
        });
        document.getElementById('pbMode').textContent = pb.rentalType;
        document.getElementById('pbDuration').textContent = `${pb.durationUnits} ${pb.rentalType === 'HOURLY' ? 'Hour(s)' : 'Day(s)'}`;
        document.getElementById('pbRate').textContent = DRIVEON.formatCurrency(pb.unitRate);
        document.getElementById('pbBase').textContent = DRIVEON.formatCurrency(pb.baseRentalAmount);
        document.getElementById('pbAdditional').textContent = DRIVEON.formatCurrency(pb.additionalCharges);
        document.getElementById('pbDiscount').textContent = '-' + DRIVEON.formatCurrency(pb.discountAmount);
        document.getElementById('pbDeposit').textContent = DRIVEON.formatCurrency(pb.securityDeposit);
        document.getElementById('pbTotal').textContent = DRIVEON.formatCurrency(pb.finalPayableAmount);
    } catch (err) {
        document.getElementById('pbTotal').textContent = '-';
    }
}

async function handleCreateBooking(e) {
    e.preventDefault();
    const errBox = document.getElementById('bookingFormError');
    errBox.classList.add('d-none');

    if (!DRIVEON.isLoggedIn()) {
        DRIVEON.toast('Please sign in as a customer to create a booking.', 'warning');
        window.location.href = `/login.html?redirect=${encodeURIComponent(window.location.pathname + window.location.search)}`;
        return;
    }
    if (DRIVEON.isAdmin()) {
        errBox.textContent = 'Administrators cannot create customer bookings from this form. Please log in with a Customer account.';
        errBox.classList.remove('d-none');
        return;
    }

    const vehicleId = Number(document.getElementById('bookingVehicleSelect').value);
    const rentalType = document.querySelector('input[name="rentalType"]:checked').value;
    const startDateTime = document.getElementById('pickupDateTime').value;
    const endDateTime = document.getElementById('returnDateTime').value;
    const notes = document.getElementById('bookingNotes').value.trim();

    if (new Date(endDateTime) <= new Date(startDateTime)) {
        errBox.textContent = 'Return date/time must be after pickup date/time.';
        errBox.classList.remove('d-none');
        return;
    }

    try {
        createdBooking = await DRIVEON.api('/api/bookings', {
            method: 'POST',
            body: JSON.stringify({ vehicleId, rentalType, startDateTime, endDateTime, notes })
        });
        DRIVEON.toast(`Booking ${createdBooking.bookingCode} created! Complete payment to confirm.`, 'success');

        document.getElementById('bookingBuilderSection').classList.add('d-none');
        document.getElementById('paymentSection').classList.remove('d-none');
        document.getElementById('stepPill1').className = 'step-pill completed';
        document.getElementById('stepPill2').className = 'step-pill completed';
        document.getElementById('stepPill3').className = 'step-pill active';

        document.getElementById('payBookingCode').textContent = createdBooking.bookingCode;
        document.getElementById('payAmountDisplay').textContent = DRIVEON.formatCurrency(createdBooking.totalAmount);
    } catch (err) {
        errBox.textContent = err.message;
        errBox.classList.remove('d-none');
        DRIVEON.toast(err.message, 'error');
    }
}

function updatePaymentLabel() {
    const method = document.getElementById('paymentMethodSelect').value;
    const label = document.getElementById('payRefLabel');
    const input = document.getElementById('paymentReferenceInput');
    if (method === 'UPI') {
        label.textContent = 'Simulated UPI Handle';
        input.value = 'demo@driveonupi';
    } else if (method === 'CASH') {
        label.textContent = 'Pickup Counter Note';
        input.value = 'COUNTER-PAY-DEMO';
    } else {
        label.textContent = 'Simulated Card Label (Do NOT enter real card numbers)';
        input.value = 'SIM-CARD-DEMO-4242';
    }
}

async function handlePaymentSubmit(e) {
    e.preventDefault();
    if (!createdBooking) return;

    const paymentMethod = document.getElementById('paymentMethodSelect').value;
    const paymentReference = document.getElementById('paymentReferenceInput').value.trim();
    const simulateFailure = document.getElementById('simulateFailureCheck').checked;

    try {
        latestPayment = await DRIVEON.api('/api/payments', {
            method: 'POST',
            body: JSON.stringify({
                bookingId: createdBooking.bookingId,
                paymentMethod,
                paymentReference,
                simulateFailure
            })
        });

        if (latestPayment.paymentStatus === 'FAILED') {
            DRIVEON.toast(`Simulated payment FAILED (${latestPayment.transactionId}). You can retry.`, 'error');
            return;
        }

        DRIVEON.toast(`Payment successful! Transaction ID: ${latestPayment.transactionId}`, 'success');
        showReceipt(createdBooking, latestPayment);
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

function showReceipt(b, p) {
    document.getElementById('paymentSection').classList.add('d-none');
    document.getElementById('receiptSection').classList.remove('d-none');
    document.getElementById('stepPill3').className = 'step-pill completed';
    document.getElementById('stepPill4').className = 'step-pill active';

    document.getElementById('receiptContent').innerHTML = `
        <div class="row g-3 small">
            <div class="col-6"><span class="text-secondary">Booking ID:</span><br><strong class="font-monospace fs-6">${DRIVEON.escapeHtml(b.bookingCode)}</strong></div>
            <div class="col-6 text-end"><span class="text-secondary">Transaction ID:</span><br><strong class="font-monospace fs-6">${DRIVEON.escapeHtml(p.transactionId)}</strong></div>
            <div class="col-6"><span class="text-secondary">Customer:</span><br><strong>${DRIVEON.escapeHtml(b.customerName)}</strong></div>
            <div class="col-6 text-end"><span class="text-secondary">Vehicle:</span><br><strong>${DRIVEON.escapeHtml(b.vehicleName)}</strong></div>
            <div class="col-6"><span class="text-secondary">Pickup:</span><br><strong>${DRIVEON.formatDateTime(b.startDateTime)}</strong></div>
            <div class="col-6 text-end"><span class="text-secondary">Return:</span><br><strong>${DRIVEON.formatDateTime(b.endDateTime)}</strong></div>
            <div class="col-6"><span class="text-secondary">Rental Mode:</span><br><strong>${b.rentalType} (${b.durationUnits} units)</strong></div>
            <div class="col-6 text-end"><span class="text-secondary">Payment Method:</span><br><strong>${p.paymentMethod} (${p.paymentStatus})</strong></div>
            <div class="col-12"><hr class="my-1"></div>
            <div class="col-6">Base Rental:</div><div class="col-6 text-end">${DRIVEON.formatCurrency(b.baseRentalAmount)}</div>
            <div class="col-6">Additional Fee:</div><div class="col-6 text-end">${DRIVEON.formatCurrency(b.additionalCharges)}</div>
            <div class="col-6 text-success">Discount:</div><div class="col-6 text-end text-success">-${DRIVEON.formatCurrency(b.discountAmount)}</div>
            <div class="col-6 text-primary">Refundable Security Deposit:</div><div class="col-6 text-end text-primary">${DRIVEON.formatCurrency(b.securityDeposit)}</div>
            <div class="col-6 fs-5 fw-bold">Total Paid:</div><div class="col-6 text-end fs-5 fw-bold text-navy">${DRIVEON.formatCurrency(b.totalAmount)}</div>
        </div>`;
}

function downloadReceiptFile() {
    if (!createdBooking || !latestPayment) return;
    const text = [
        '============================================',
        '       DRIVEON BOOKING & PAYMENT RECEIPT    ',
        '============================================',
        `Booking Code   : ${createdBooking.bookingCode}`,
        `Transaction ID : ${latestPayment.transactionId}`,
        `Customer       : ${createdBooking.customerName}`,
        `Vehicle        : ${createdBooking.vehicleName}`,
        `Pickup         : ${DRIVEON.formatDateTime(createdBooking.startDateTime)}`,
        `Return         : ${DRIVEON.formatDateTime(createdBooking.endDateTime)}`,
        `Rental Type    : ${createdBooking.rentalType} (${createdBooking.durationUnits} units)`,
        `Base Charge    : ${DRIVEON.formatCurrency(createdBooking.baseRentalAmount)}`,
        `Additional Fee : ${DRIVEON.formatCurrency(createdBooking.additionalCharges)}`,
        `Discount       : -${DRIVEON.formatCurrency(createdBooking.discountAmount)}`,
        `Deposit        : ${DRIVEON.formatCurrency(createdBooking.securityDeposit)} (Refundable)`,
        `Total Paid     : ${DRIVEON.formatCurrency(createdBooking.totalAmount)}`,
        `Payment Method : ${latestPayment.paymentMethod} (${latestPayment.paymentStatus})`,
        '============================================'
    ].join('\n');

    const blob = new Blob([text], { type: 'text/plain' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = `DRIVEON-Receipt-${createdBooking.bookingCode}.txt`;
    a.click();
}
