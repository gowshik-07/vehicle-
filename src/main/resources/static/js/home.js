document.addEventListener('DOMContentLoaded', () => {
    DRIVEON.renderNavbar('home');
    DRIVEON.renderFooter();
    initDefaultSearchDates();
    loadFeaturedVehicles();

    document.getElementById('heroSearchForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const category = document.getElementById('heroCategory').value;
        const pDate = document.getElementById('heroPickupDate').value;
        const pTime = document.getElementById('heroPickupTime').value;
        const rDate = document.getElementById('heroReturnDate').value;
        const rTime = document.getElementById('heroReturnTime').value;

        const start = `${pDate}T${pTime}`;
        const end = `${rDate}T${rTime}`;
        if (new Date(end) <= new Date(start)) {
            DRIVEON.toast('Return date & time must be after pickup date & time.', 'warning');
            return;
        }
        const params = new URLSearchParams();
        if (category) params.set('category', category);
        params.set('start', start);
        params.set('end', end);
        window.location.href = `/vehicles.html?${params.toString()}`;
    });
});

function initDefaultSearchDates() {
    const now = new Date();
    const tomorrow = new Date(now.getTime() + 24 * 60 * 60 * 1000);
    const fmtDate = (d) => d.toISOString().split('T')[0];

    document.getElementById('heroPickupDate').value = fmtDate(now);
    document.getElementById('heroPickupDate').min = fmtDate(now);
    document.getElementById('heroPickupTime').value = '10:00';
    document.getElementById('heroReturnDate').value = fmtDate(tomorrow);
    document.getElementById('heroReturnDate').min = fmtDate(now);
    document.getElementById('heroReturnTime').value = '10:00';
}

async function loadFeaturedVehicles() {
    const grid = document.getElementById('featuredVehiclesGrid');
    try {
        const vehicles = await DRIVEON.api('/api/vehicles', { silent: true });
        if (!vehicles || vehicles.length === 0) {
            grid.innerHTML = `<div class="col-12"><div class="empty-state">No vehicles available right now.</div></div>`;
            return;
        }

        // Pick 1 representative from each category or first 4 available
        const categories = ['CAR', 'ELECTRIC_VEHICLE', 'MOTORCYCLE', 'SCOOTER'];
        const featured = [];
        for (const cat of categories) {
            const match = vehicles.find(v => v.category === cat);
            if (match) featured.push(match);
        }
        const displayList = featured.length >= 4 ? featured : vehicles.slice(0, 4);

        grid.innerHTML = displayList.map(v => `
            <div class="col-md-6 col-lg-3">
                <div class="driveon-card h-100 d-flex flex-column">
                    <div class="vehicle-card-img-wrap">
                        <img src="${DRIVEON.escapeHtml(v.imageUrl || '/images/car-creta.svg')}" alt="${DRIVEON.escapeHtml(v.fullName)}">
                        <span class="badge-category">${DRIVEON.escapeHtml(v.categoryDisplayName)}</span>
                        <span class="badge-availability ${v.availability ? 'badge-available' : 'badge-unavailable'}">
                            ${v.availability ? 'Available' : 'Booked'}
                        </span>
                    </div>
                    <div class="p-3 d-flex flex-column flex-grow-1">
                        <div class="small text-secondary fw-semibold">${DRIVEON.escapeHtml(v.brand)}</div>
                        <h5 class="fw-bold mb-2">${DRIVEON.escapeHtml(v.model)}</h5>
                        <div class="d-flex flex-wrap gap-1 mb-3">
                            <span class="spec-chip"><i class="bi bi-fuel-pump"></i> ${DRIVEON.escapeHtml(v.fuelType)}</span>
                            <span class="spec-chip"><i class="bi bi-speedometer2"></i> ${v.mileage} ${DRIVEON.escapeHtml(v.mileageUnitLabel)}</span>
                        </div>
                        <div class="mt-auto pt-2 border-top d-flex justify-content-between align-items-center">
                            <div>
                                <div class="price-tag">${DRIVEON.formatCurrency(v.hourlyRate)}<span class="fs-6 fw-normal text-secondary">/hr</span></div>
                                <div class="small text-secondary">${DRIVEON.formatCurrency(v.dailyRate)}/day</div>
                            </div>
                            <a href="/vehicle-details.html?id=${v.vehicleId}" class="btn btn-navy btn-sm">Details</a>
                        </div>
                    </div>
                </div>
            </div>
        `).join('');
    } catch (err) {
        grid.innerHTML = `<div class="col-12"><div class="alert alert-danger">${DRIVEON.escapeHtml(err.message)}</div></div>`;
    }
}
