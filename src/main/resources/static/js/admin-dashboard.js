let adminVehicles = [];
let adminBookings = [];
let adminCustomers = [];
let vehicleModal, returnModal, maintenanceModal, infoModal;
let uploadTargetVehicleId = null;
let charts = {};

document.addEventListener('DOMContentLoaded', async () => {
    DRIVEON.renderNavbar();
    if (!DRIVEON.isLoggedIn() || !DRIVEON.isAdmin()) {
        DRIVEON.toast('Administrator privileges required.', 'error');
        window.location.href = '/login.html?redirect=/admin-dashboard.html';
        return;
    }

    const user = DRIVEON.getUser();
    document.getElementById('adminNameLabel').textContent = user.name;

    vehicleModal = new bootstrap.Modal(document.getElementById('vehicleFormModal'));
    returnModal = new bootstrap.Modal(document.getElementById('returnRentalModal'));
    maintenanceModal = new bootstrap.Modal(document.getElementById('maintenanceModal'));
    infoModal = new bootstrap.Modal(document.getElementById('infoDetailModal'));

    document.getElementById('vehicleForm').addEventListener('submit', handleSaveVehicle);
    document.getElementById('returnRentalForm').addEventListener('submit', handleCompleteReturn);
    document.getElementById('maintenanceForm').addEventListener('submit', handleSaveMaintenance);
    document.getElementById('vehicleImageUploadInput').addEventListener('change', handleImageUploadSelected);

    await loadAdminAll();
});

function switchAdminTab(tab, btn) {
    document.querySelectorAll('.admin-tab').forEach(el => el.classList.add('d-none'));
    document.getElementById(`admin-tab-${tab}`).classList.remove('d-none');
    document.querySelectorAll('.sidebar-nav-btn').forEach(b => b.classList.remove('active'));
    if (btn) btn.classList.add('active');
}

async function loadAdminAll() {
    await Promise.all([
        loadDashboardOverview(),
        loadAdminVehicles(),
        loadAdminBookings(),
        loadAdminCustomers(),
        loadAdminPricing(),
        loadAdminReports()
    ]);
}

async function loadDashboardOverview() {
    try {
        const stats = await DRIVEON.api('/api/admin/dashboard');
        document.getElementById('kpiTotalVehicles').textContent = stats.totalVehicles;
        document.getElementById('kpiAvailableVehicles').textContent = stats.availableVehicles;
        document.getElementById('kpiRentedVehicles').textContent = stats.rentedVehicles;
        document.getElementById('kpiTotalCustomers').textContent = stats.totalCustomers;
        document.getElementById('kpiTotalBookings').textContent = stats.totalBookings;
        document.getElementById('kpiActiveRentals').textContent = stats.activeRentals;
        document.getElementById('kpiTotalRevenue').textContent = DRIVEON.formatCurrency(stats.totalRevenue);

        renderCharts(stats);
    } catch (err) {
        DRIVEON.toast('Dashboard load failed: ' + err.message, 'error');
    }
}

function renderCharts(stats) {
    Object.values(charts).forEach(c => c && c.destroy());

    // 1. Monthly Revenue
    const revLabels = stats.monthlyRevenue.length ? stats.monthlyRevenue.map(r => r.month) : ['Current'];
    const revVals = stats.monthlyRevenue.length ? stats.monthlyRevenue.map(r => r.revenue) : [0];
    charts.revenue = new Chart(document.getElementById('monthlyRevenueChart'), {
        type: 'bar',
        data: {
            labels: revLabels,
            datasets: [{ label: 'Revenue (₹)', data: revVals, backgroundColor: '#00d4ff', borderRadius: 8 }]
        },
        options: { responsive: true, plugins: { legend: { display: false } } }
    });

    // 2. Category Distribution
    const catLabels = Object.keys(stats.categoryDistribution || {});
    const catVals = Object.values(stats.categoryDistribution || {});
    charts.category = new Chart(document.getElementById('categoryChart'), {
        type: 'doughnut',
        data: {
            labels: catLabels,
            datasets: [{ data: catVals, backgroundColor: ['#0a1128', '#00d4ff', '#3b82f6', '#10b981'] }]
        },
        options: { responsive: true }
    });

    // 3. Booking Status
    const stLabels = Object.keys(stats.bookingStatusCounts || {});
    const stVals = Object.values(stats.bookingStatusCounts || {});
    charts.booking = new Chart(document.getElementById('bookingStatsChart'), {
        type: 'bar',
        data: {
            labels: stLabels,
            datasets: [{ label: 'Bookings', data: stVals, backgroundColor: ['#f59e0b', '#3b82f6', '#06b6d4', '#10b981', '#ef4444'], borderRadius: 8 }]
        },
        options: { responsive: true, plugins: { legend: { display: false } } }
    });

    // 4. Vehicle Utilization
    const util = (stats.vehicleUtilization || []).slice(0, 8);
    charts.util = new Chart(document.getElementById('utilizationChart'), {
        type: 'bar',
        data: {
            labels: util.map(u => u.name),
            datasets: [{ label: 'Trips', data: util.map(u => u.bookingsCount), backgroundColor: '#1b2a4e', borderRadius: 6 }]
        },
        options: { indexAxis: 'y', responsive: true, plugins: { legend: { display: false } } }
    });
}

// --- Vehicle Management ---

async function loadAdminVehicles() {
    adminVehicles = await DRIVEON.api('/api/admin/vehicles', { silent: true });
    renderAdminVehicles();
    renderAdminFleet();
}

function renderAdminVehicles() {
    const q = (document.getElementById('adminVehicleSearch').value || '').toLowerCase();
    const list = adminVehicles.filter(v =>
        v.fullName.toLowerCase().includes(q) || v.registrationNumber.toLowerCase().includes(q));

    document.getElementById('adminVehiclesBody').innerHTML = list.map(v => `
        <tr>
            <td>
                <div class="d-flex align-items-center gap-2">
                    <img src="${DRIVEON.escapeHtml(v.imageUrl || '/images/car-creta.svg')}" style="width:48px;height:34px;object-fit:cover;" class="rounded-2">
                    <div>
                        <div class="fw-bold">${DRIVEON.escapeHtml(v.fullName)}</div>
                        <div class="text-secondary">${DRIVEON.escapeHtml(v.specificationSummary)}</div>
                    </div>
                </div>
            </td>
            <td>${DRIVEON.escapeHtml(v.categoryDisplayName)}</td>
            <td class="font-monospace fw-semibold">${DRIVEON.escapeHtml(v.registrationNumber)}</td>
            <td>${v.fuelType} • ${v.mileage} ${v.mileageUnitLabel}</td>
            <td>${DRIVEON.formatCurrency(v.hourlyRate)} / ${DRIVEON.formatCurrency(v.dailyRate)}</td>
            <td>
                <span class="status-pill ${v.availability ? 'status-COMPLETED' : 'status-CANCELLED'}">
                    ${v.availability ? 'Available' : 'Unavailable'}
                </span>
            </td>
            <td>
                <div class="d-flex gap-1 flex-wrap">
                    <button class="btn btn-outline-primary btn-sm" onclick="openVehicleModal(${v.vehicleId})">Edit</button>
                    <button class="btn btn-outline-secondary btn-sm" onclick="triggerImageUpload(${v.vehicleId})" title="Upload Image"><i class="bi bi-image"></i></button>
                    <button class="btn btn-outline-danger btn-sm" onclick="deleteVehicle(${v.vehicleId}, '${DRIVEON.escapeHtml(v.fullName)}')">Del</button>
                </div>
            </td>
        </tr>`).join('');
}

function toggleSubtypeInputs() {
    const cat = document.getElementById('vfCategory').value;
    document.querySelectorAll('.subtype-car').forEach(el => el.classList.toggle('d-none', cat !== 'CAR'));
    document.querySelectorAll('.subtype-two').forEach(el => el.classList.toggle('d-none', cat !== 'SCOOTER' && cat !== 'MOTORCYCLE'));
    document.querySelectorAll('.subtype-ev').forEach(el => el.classList.toggle('d-none', cat !== 'ELECTRIC_VEHICLE'));
}

function openVehicleModal(vehicleId = null) {
    document.getElementById('vehicleForm').reset();
    document.getElementById('vfId').value = vehicleId || '';
    document.getElementById('vfCategory').disabled = Boolean(vehicleId);

    if (vehicleId) {
        const v = adminVehicles.find(x => x.vehicleId === vehicleId);
        if (!v) return;
        document.getElementById('vehicleModalTitle').textContent = `Edit ${v.fullName}`;
        document.getElementById('vfCategory').value = v.category;
        document.getElementById('vfBrand').value = v.brand;
        document.getElementById('vfModel').value = v.model;
        document.getElementById('vfReg').value = v.registrationNumber;
        document.getElementById('vfFuel').value = v.fuelType;
        document.getElementById('vfMileage').value = v.mileage;
        document.getElementById('vfHourly').value = v.hourlyRate;
        document.getElementById('vfDaily').value = v.dailyRate;
        document.getElementById('vfDeposit').value = v.securityDeposit;
        document.getElementById('vfAvailable').value = String(v.availability);
        document.getElementById('vfOdo').value = v.currentOdometer;
        document.getElementById('vfImageUrl').value = v.imageUrl || '';
        document.getElementById('vfDesc').value = v.description || '';
        if (v.seatingCapacity) document.getElementById('vfSeats').value = v.seatingCapacity;
        if (v.transmission) document.getElementById('vfTransmission').value = v.transmission;
        if (v.engineCapacity) document.getElementById('vfEngineCc').value = v.engineCapacity;
        if (v.batteryCapacity) document.getElementById('vfBattery').value = v.batteryCapacity;
        if (v.rangePerCharge) document.getElementById('vfRange').value = v.rangePerCharge;
    } else {
        document.getElementById('vehicleModalTitle').textContent = 'Add New Vehicle';
    }
    toggleSubtypeInputs();
    vehicleModal.show();
}

async function handleSaveVehicle(e) {
    e.preventDefault();
    const id = document.getElementById('vfId').value;
    const payload = {
        category: document.getElementById('vfCategory').value,
        brand: document.getElementById('vfBrand').value.trim(),
        model: document.getElementById('vfModel').value.trim(),
        registrationNumber: document.getElementById('vfReg').value.trim(),
        fuelType: document.getElementById('vfFuel').value,
        mileage: Number(document.getElementById('vfMileage').value),
        hourlyRate: Number(document.getElementById('vfHourly').value),
        dailyRate: Number(document.getElementById('vfDaily').value),
        securityDeposit: Number(document.getElementById('vfDeposit').value),
        availability: document.getElementById('vfAvailable').value === 'true',
        currentOdometer: Number(document.getElementById('vfOdo').value),
        imageUrl: document.getElementById('vfImageUrl').value.trim(),
        description: document.getElementById('vfDesc').value.trim(),
        seatingCapacity: Number(document.getElementById('vfSeats').value),
        transmission: document.getElementById('vfTransmission').value,
        engineCapacity: Number(document.getElementById('vfEngineCc').value),
        batteryCapacity: Number(document.getElementById('vfBattery').value),
        rangePerCharge: Number(document.getElementById('vfRange').value)
    };

    try {
        if (id) {
            await DRIVEON.api(`/api/admin/vehicles/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            DRIVEON.toast('Vehicle updated successfully.', 'success');
        } else {
            await DRIVEON.api('/api/admin/vehicles', { method: 'POST', body: JSON.stringify(payload) });
            DRIVEON.toast('New vehicle added to fleet.', 'success');
        }
        vehicleModal.hide();
        await loadAdminAll();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

async function deleteVehicle(id, name) {
    const ok = await DRIVEON.confirmDialog('Delete Vehicle', `Delete ${name}? Vehicles with booking history cannot be deleted.`);
    if (!ok) return;
    try {
        await DRIVEON.api(`/api/admin/vehicles/${id}`, { method: 'DELETE' });
        DRIVEON.toast('Vehicle removed.', 'success');
        await loadAdminAll();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

function triggerImageUpload(vehicleId) {
    uploadTargetVehicleId = vehicleId;
    document.getElementById('vehicleImageUploadInput').click();
}

async function handleImageUploadSelected(e) {
    const file = e.target.files[0];
    if (!file || !uploadTargetVehicleId) return;
    const formData = new FormData();
    formData.append('file', file);
    try {
        await DRIVEON.api(`/api/admin/vehicles/${uploadTargetVehicleId}/image`, {
            method: 'POST',
            body: formData
        });
        DRIVEON.toast('Vehicle image uploaded successfully.', 'success');
        await loadAdminVehicles();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    } finally {
        e.target.value = '';
    }
}

// --- Booking Management ---

async function loadAdminBookings() {
    const status = document.getElementById('adminBookingStatusFilter').value;
    const search = document.getElementById('adminBookingSearch').value.trim();
    const q = new URLSearchParams();
    if (status) q.set('status', status);
    if (search) q.set('search', search);

    adminBookings = await DRIVEON.api(`/api/admin/bookings?${q.toString()}`, { silent: true });
    document.getElementById('adminBookingsBody').innerHTML = adminBookings.map(b => `
        <tr>
            <td class="font-monospace fw-bold">${DRIVEON.escapeHtml(b.bookingCode)}</td>
            <td>
                <div class="fw-semibold">${DRIVEON.escapeHtml(b.customerName)}</div>
                <div class="text-secondary">${DRIVEON.escapeHtml(b.customerPhone)}</div>
            </td>
            <td>${DRIVEON.escapeHtml(b.vehicleName)}</td>
            <td>
                <div>${DRIVEON.formatDateTime(b.startDateTime)}</div>
                <div class="text-secondary">${DRIVEON.formatDateTime(b.endDateTime)}</div>
            </td>
            <td class="fw-bold">${DRIVEON.formatCurrency(b.totalAmount)}</td>
            <td>
                <span class="status-pill status-${b.bookingStatus}">${b.bookingStatus}</span>
                <div class="mt-1"><span class="status-pill status-${b.paymentStatus}">${b.paymentStatus}</span></div>
            </td>
            <td>
                <div class="d-flex gap-1 flex-wrap">
                    ${b.bookingStatus === 'PENDING' ? `<button class="btn btn-primary btn-sm" onclick="adminBookingAction(${b.bookingId}, 'confirm')">Confirm</button>` : ''}
                    ${(b.bookingStatus === 'CONFIRMED' || b.bookingStatus === 'PENDING') ? `<button class="btn btn-info btn-sm text-dark" onclick="adminBookingAction(${b.bookingId}, 'start')">Start</button>` : ''}
                    ${(b.bookingStatus === 'ACTIVE' || b.bookingStatus === 'CONFIRMED') ? `<button class="btn btn-success btn-sm" onclick="openReturnModal(${b.bookingId})">Complete</button>` : ''}
                    ${(b.bookingStatus === 'PENDING' || b.bookingStatus === 'CONFIRMED') ? `<button class="btn btn-outline-danger btn-sm" onclick="adminBookingAction(${b.bookingId}, 'cancel')">Cancel</button>` : ''}
                </div>
            </td>
        </tr>`).join('') || `<tr><td colspan="7" class="text-center py-4 text-secondary">No bookings found.</td></tr>`;
}

async function adminBookingAction(bookingId, action) {
    try {
        await DRIVEON.api(`/api/admin/bookings/${bookingId}/${action}`, { method: 'PUT' });
        DRIVEON.toast(`Booking ${action}ed successfully.`, 'success');
        await loadAdminAll();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

function openReturnModal(bookingId) {
    const b = adminBookings.find(x => x.bookingId === bookingId);
    if (!b) return;
    const pickupOdo = b.pickupOdometer || 0;
    document.getElementById('rrBookingId').value = bookingId;
    document.getElementById('rrInfo').textContent = `${b.bookingCode} • ${b.vehicleName} (${b.customerName})`;
    document.getElementById('rrPickupOdo').value = pickupOdo;
    document.getElementById('rrReturnOdo').value = pickupOdo + 50;
    document.getElementById('rrReturnOdo').min = pickupOdo;
    document.getElementById('rrRemarks').value = '';
    returnModal.show();
}

async function handleCompleteReturn(e) {
    e.preventDefault();
    const bookingId = document.getElementById('rrBookingId').value;
    const returnOdometer = Number(document.getElementById('rrReturnOdo').value);
    const remarks = document.getElementById('rrRemarks').value.trim();

    try {
        await DRIVEON.api(`/api/admin/rentals/${bookingId}/return`, {
            method: 'POST',
            body: JSON.stringify({ returnOdometer, remarks })
        });
        returnModal.hide();
        DRIVEON.toast('Rental completed, odometer & distance updated!', 'success');
        await loadAdminAll();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

// --- Fleet & Mileage Tracking ---

function renderAdminFleet() {
    document.getElementById('adminFleetBody').innerHTML = adminVehicles.map(v => `
        <tr>
            <td>
                <div class="fw-bold">${DRIVEON.escapeHtml(v.fullName)}</div>
                <div class="font-monospace text-secondary">${DRIVEON.escapeHtml(v.registrationNumber)}</div>
            </td>
            <td>${v.previousOdometer} km</td>
            <td class="fw-bold">${v.currentOdometer} km</td>
            <td>${v.totalDistanceTravelled} km</td>
            <td>${v.nextServiceDue} km ${v.needsServicing ? '<span class="badge bg-danger ms-1">Due</span>' : ''}</td>
            <td><span class="status-pill status-${v.maintenanceStatus}">${v.maintenanceStatus}</span></td>
            <td>
                <div class="d-flex gap-1 flex-wrap">
                    <button class="btn btn-outline-primary btn-sm" onclick="viewMileageDetails(${v.vehicleId})">Logs</button>
                    <button class="btn btn-outline-warning btn-sm" onclick="openMaintenanceModal(${v.vehicleId})">Service</button>
                    ${v.maintenanceStatus !== 'UNDER_MAINTENANCE'
                        ? `<button class="btn btn-outline-danger btn-sm" onclick="setMaintenanceStatus(${v.vehicleId}, 'UNDER_MAINTENANCE')">Mark Maint.</button>`
                        : `<button class="btn btn-outline-success btn-sm" onclick="setMaintenanceStatus(${v.vehicleId}, 'OPERATIONAL')">Activate</button>`}
                </div>
            </td>
        </tr>`).join('');
}

async function setMaintenanceStatus(vehicleId, status) {
    try {
        await DRIVEON.api(`/api/admin/vehicles/${vehicleId}/maintenance-status`, {
            method: 'PUT',
            body: JSON.stringify({ maintenanceStatus: status })
        });
        DRIVEON.toast(`Maintenance status updated to ${status}.`, 'success');
        await loadAdminAll();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

function openMaintenanceModal(vehicleId) {
    const v = adminVehicles.find(x => x.vehicleId === vehicleId);
    if (!v) return;
    document.getElementById('mfVehicleId').value = vehicleId;
    document.getElementById('mfDate').value = new Date().toISOString().split('T')[0];
    document.getElementById('mfCost').value = 2500;
    document.getElementById('mfOdo').value = v.currentOdometer;
    document.getElementById('mfNextDue').value = v.currentOdometer + 5000;
    document.getElementById('mfDesc').value = '';
    maintenanceModal.show();
}

async function handleSaveMaintenance(e) {
    e.preventDefault();
    const id = document.getElementById('mfVehicleId').value;
    const payload = {
        serviceDate: document.getElementById('mfDate').value,
        serviceCost: Number(document.getElementById('mfCost').value),
        odometerAtService: Number(document.getElementById('mfOdo').value),
        nextServiceDueOdometer: Number(document.getElementById('mfNextDue').value),
        description: document.getElementById('mfDesc').value.trim(),
        status: 'COMPLETED'
    };
    try {
        await DRIVEON.api(`/api/admin/vehicles/${id}/maintenance`, {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        maintenanceModal.hide();
        DRIVEON.toast('Servicing record saved & vehicle marked OPERATIONAL.', 'success');
        await loadAdminAll();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

async function viewMileageDetails(vehicleId) {
    try {
        const data = await DRIVEON.api(`/api/admin/vehicles/${vehicleId}/mileage`);
        document.getElementById('infoDetailTitle').textContent = `Mileage & Service Logs — ${data.vehicleName}`;
        document.getElementById('infoDetailBody').innerHTML = `
            <div class="row g-2 mb-3 small">
                <div class="col-4"><strong>Current Odo:</strong> ${data.currentOdometer} km</div>
                <div class="col-4"><strong>Total Driven:</strong> ${data.totalDistanceTravelled} km</div>
                <div class="col-4"><strong>Efficiency:</strong> ${data.fuelEfficiency}</div>
            </div>
            <h6 class="fw-bold small">Completed Trip Mileage</h6>
            <div class="mb-3">
                ${data.tripHistory.length ? data.tripHistory.map(t => `
                    <div class="p-2 border rounded-3 mb-1 small d-flex justify-content-between">
                        <span><strong>${t.bookingCode}</strong> (${DRIVEON.escapeHtml(t.customerName)})</span>
                        <span>${t.pickupOdometer} &rarr; ${t.returnOdometer} km (<strong>+${t.distanceTravelled} km</strong>)</span>
                    </div>`).join('') : '<p class="text-secondary small">No trip logs yet.</p>'}
            </div>
            <h6 class="fw-bold small">Maintenance History</h6>
            <div>
                ${data.maintenanceRecords.length ? data.maintenanceRecords.map(m => `
                    <div class="p-2 border rounded-3 mb-1 small d-flex justify-content-between">
                        <span><strong>${m.serviceDate}</strong>: ${DRIVEON.escapeHtml(m.description)}</span>
                        <strong>${DRIVEON.formatCurrency(m.serviceCost)}</strong>
                    </div>`).join('') : '<p class="text-secondary small">No maintenance records yet.</p>'}
            </div>`;
        infoModal.show();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

// --- Customer Management ---

async function loadAdminCustomers() {
    const q = document.getElementById('adminCustomerSearch').value.trim();
    const url = q ? `/api/admin/customers?search=${encodeURIComponent(q)}` : '/api/admin/customers';
    adminCustomers = await DRIVEON.api(url, { silent: true });

    document.getElementById('adminCustomersBody').innerHTML = adminCustomers.map(c => `
        <tr>
            <td>#${c.userId}</td>
            <td class="fw-bold">${DRIVEON.escapeHtml(c.name)}</td>
            <td>
                <div>${DRIVEON.escapeHtml(c.email)}</div>
                <div class="text-secondary">${DRIVEON.escapeHtml(c.phone)}</div>
            </td>
            <td class="font-monospace">${DRIVEON.escapeHtml(c.drivingLicense)}</td>
            <td><span class="badge bg-secondary">${c.totalBookings}</span></td>
            <td>
                <span class="status-pill ${c.active ? 'status-COMPLETED' : 'status-CANCELLED'}">
                    ${c.active ? 'Active' : 'Deactivated'}
                </span>
            </td>
            <td>
                <div class="d-flex gap-1">
                    <button class="btn btn-outline-primary btn-sm" onclick="viewCustomerBookings(${c.userId}, '${DRIVEON.escapeHtml(c.name)}')">History</button>
                    <button class="btn btn-sm ${c.active ? 'btn-outline-danger' : 'btn-outline-success'}"
                            onclick="toggleCustomerActive(${c.userId}, ${!c.active})">
                        ${c.active ? 'Deactivate' : 'Activate'}
                    </button>
                </div>
            </td>
        </tr>`).join('') || `<tr><td colspan="7" class="text-center py-4 text-secondary">No customers found.</td></tr>`;
}

async function toggleCustomerActive(customerId, active) {
    try {
        await DRIVEON.api(`/api/admin/customers/${customerId}/status`, {
            method: 'PUT',
            body: JSON.stringify({ active })
        });
        DRIVEON.toast(`Customer account ${active ? 'activated' : 'deactivated'}.`, 'success');
        await loadAdminCustomers();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

async function viewCustomerBookings(customerId, name) {
    try {
        const list = await DRIVEON.api(`/api/admin/customers/${customerId}/bookings`);
        document.getElementById('infoDetailTitle').textContent = `Booking History — ${name}`;
        document.getElementById('infoDetailBody').innerHTML = list.length ? list.map(b => `
            <div class="p-2 border rounded-3 mb-2 small d-flex justify-content-between align-items-center">
                <div>
                    <strong class="font-monospace">${b.bookingCode}</strong> • ${DRIVEON.escapeHtml(b.vehicleName)}<br>
                    <span class="text-secondary">${DRIVEON.formatDateTime(b.startDateTime)} &rarr; ${DRIVEON.formatDateTime(b.endDateTime)}</span>
                </div>
                <div class="text-end">
                    <div class="fw-bold">${DRIVEON.formatCurrency(b.totalAmount)}</div>
                    <span class="status-pill status-${b.bookingStatus}">${b.bookingStatus}</span>
                </div>
            </div>`).join('') : '<p class="text-secondary">No bookings for this customer.</p>';
        infoModal.show();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

// --- Pricing Management ---

async function loadAdminPricing() {
    const list = await DRIVEON.api('/api/pricing', { silent: true });
    document.getElementById('adminPricingCards').innerHTML = list.map(p => `
        <div class="col-md-6">
            <div class="driveon-card p-4">
                <h5 class="fw-bold mb-3">${p.category.replace('_', ' ')}</h5>
                <form onsubmit="saveCategoryPricing(event, '${p.category}')">
                    <div class="row g-2">
                        <div class="col-6">
                            <label class="form-label small">Hourly Rate (₹)</label>
                            <input type="number" id="pr-hr-${p.category}" class="form-control form-control-sm" value="${p.hourlyRate}" required>
                        </div>
                        <div class="col-6">
                            <label class="form-label small">Daily Rate (₹)</label>
                            <input type="number" id="pr-day-${p.category}" class="form-control form-control-sm" value="${p.dailyRate}" required>
                        </div>
                        <div class="col-6">
                            <label class="form-label small">Security Deposit (₹)</label>
                            <input type="number" id="pr-dep-${p.category}" class="form-control form-control-sm" value="${p.securityDeposit}" required>
                        </div>
                        <div class="col-6">
                            <label class="form-label small">Discount (%)</label>
                            <input type="number" step="0.1" id="pr-disc-${p.category}" class="form-control form-control-sm" value="${p.discountPercent}">
                        </div>
                        <div class="col-6">
                            <label class="form-label small">Additional Fee (₹)</label>
                            <input type="number" id="pr-fee-${p.category}" class="form-control form-control-sm" value="${p.additionalFee}">
                        </div>
                        <div class="col-6">
                            <label class="form-label small">Late Fee / Hr (₹)</label>
                            <input type="number" id="pr-late-${p.category}" class="form-control form-control-sm" value="${p.lateFeePerHour}">
                        </div>
                    </div>
                    <button type="submit" class="btn btn-cyan btn-sm mt-3">Update &amp; Sync Fleet</button>
                </form>
            </div>
        </div>`).join('');
}

async function saveCategoryPricing(e, category) {
    e.preventDefault();
    const payload = {
        hourlyRate: Number(document.getElementById(`pr-hr-${category}`).value),
        dailyRate: Number(document.getElementById(`pr-day-${category}`).value),
        securityDeposit: Number(document.getElementById(`pr-dep-${category}`).value),
        discountPercent: Number(document.getElementById(`pr-disc-${category}`).value),
        additionalFee: Number(document.getElementById(`pr-fee-${category}`).value),
        lateFeePerHour: Number(document.getElementById(`pr-late-${category}`).value),
        applyToExistingVehicles: true
    };
    try {
        await DRIVEON.api(`/api/admin/pricing/${category}`, {
            method: 'PUT',
            body: JSON.stringify(payload)
        });
        DRIVEON.toast(`Updated ${category} pricing and synced fleet tariffs.`, 'success');
        await loadAdminVehicles();
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}

// --- Reports ---

async function loadAdminReports() {
    const rep = await DRIVEON.api('/api/admin/reports', { silent: true });
    document.getElementById('adminReportsContainer').innerHTML = `
        <div class="col-md-6">
            <div class="driveon-card p-3">
                <h6 class="fw-bold mb-2">Category-wise Rental Report</h6>
                <table class="table table-sm small mb-0">
                    <thead><tr><th>Category</th><th>Bookings</th><th>Revenue</th></tr></thead>
                    <tbody>
                        ${rep.categoryReport.map(r => `<tr><td>${r.category}</td><td>${r.bookingsCount}</td><td>${DRIVEON.formatCurrency(r.revenue)}</td></tr>`).join('')}
                    </tbody>
                </table>
            </div>
        </div>
        <div class="col-md-6">
            <div class="driveon-card p-3">
                <h6 class="fw-bold mb-2">Monthly Rental Report</h6>
                <table class="table table-sm small mb-0">
                    <thead><tr><th>Month</th><th>Bookings</th><th>Revenue</th></tr></thead>
                    <tbody>
                        ${rep.monthlyReport.map(r => `<tr><td>${r.month}</td><td>${r.totalBookings}</td><td>${DRIVEON.formatCurrency(r.revenue)}</td></tr>`).join('')}
                    </tbody>
                </table>
            </div>
        </div>
        <div class="col-12">
            <div class="driveon-card p-3 table-responsive">
                <h6 class="fw-bold mb-2">Customer Booking Report</h6>
                <table class="table table-sm small mb-0">
                    <thead><tr><th>Customer</th><th>Email</th><th>Total Bookings</th><th>Total Paid</th></tr></thead>
                    <tbody>
                        ${rep.customerBookingReport.map(c => `<tr><td>${DRIVEON.escapeHtml(c.name)}</td><td>${DRIVEON.escapeHtml(c.email)}</td><td>${c.totalBookings}</td><td>${DRIVEON.formatCurrency(c.totalSpent)}</td></tr>`).join('')}
                    </tbody>
                </table>
            </div>
        </div>`;
}

async function downloadCsv(type) {
    try {
        const res = await fetch(`/api/admin/reports/csv?type=${type}`, {
            headers: { 'Authorization': `Bearer ${DRIVEON.getToken()}` }
        });
        if (!res.ok) throw new Error('Failed to export CSV');
        const blob = await res.blob();
        const a = document.createElement('a');
        a.href = URL.createObjectURL(blob);
        a.download = `driveon-${type}-report.csv`;
        a.click();
        DRIVEON.toast(`Downloaded ${type} CSV report.`, 'success');
    } catch (err) {
        DRIVEON.toast(err.message, 'error');
    }
}
