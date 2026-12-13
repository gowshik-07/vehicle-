let preselectedStart = '';
let preselectedEnd = '';

document.addEventListener('DOMContentLoaded', () => {
    DRIVEON.renderNavbar('vehicles');
    DRIVEON.renderFooter();

    const params = new URLSearchParams(window.location.search);
    if (params.get('category')) {
        document.getElementById('filterCategory').value = params.get('category');
    }
    preselectedStart = params.get('start') || '';
    preselectedEnd = params.get('end') || '';

    document.getElementById('filterMaxPrice').addEventListener('input', (e) => {
        document.getElementById('maxPriceLabel').textContent = e.target.value;
    });
    document.getElementById('applyFiltersBtn').addEventListener('click', loadVehicles);
    document.getElementById('filterSearch').addEventListener('input', debounce(loadVehicles, 300));
    document.getElementById('filterCategory').addEventListener('change', loadVehicles);
    document.getElementById('filterFuel').addEventListener('change', loadVehicles);
    document.getElementById('filterAvailability').addEventListener('change', loadVehicles);
    document.getElementById('filterRentalMode').addEventListener('change', updatePriceSliderBounds);
    document.getElementById('resetFiltersBtn').addEventListener('click', resetFilters);

    loadVehicles();
});

function updatePriceSliderBounds() {
    const mode = document.getElementById('filterRentalMode').value;
    const slider = document.getElementById('filterMaxPrice');
    if (mode === 'HOURLY') {
        slider.min = 40;
        slider.max = 500;
        slider.value = 500;
    } else {
        slider.min = 400;
        slider.max = 4000;
        slider.value = 4000;
    }
    document.getElementById('maxPriceLabel').textContent = slider.value;
    loadVehicles();
}

function resetFilters() {
    document.getElementById('filterSearch').value = '';
    document.getElementById('filterCategory').value = '';
    document.getElementById('filterRentalMode').value = 'ALL';
    document.getElementById('filterFuel').value = '';
    document.getElementById('filterBrand').value = '';
    document.getElementById('filterAvailability').value = '';
    const slider = document.getElementById('filterMaxPrice');
    slider.min = 40;
    slider.max = 4000;
    slider.value = 4000;
    document.getElementById('maxPriceLabel').textContent = '4000';
    loadVehicles();
}

async function loadVehicles() {
    const grid = document.getElementById('vehiclesGrid');
    const countText = document.getElementById('vehicleCountText');

    const query = new URLSearchParams();
    const category = document.getElementById('filterCategory').value;
    const fuelType = document.getElementById('filterFuel').value;
    const brand = document.getElementById('filterBrand').value.trim();
    const availability = document.getElementById('filterAvailability').value;
    const search = document.getElementById('filterSearch').value.trim();
    const rentalMode = document.getElementById('filterRentalMode').value;
    const maxVal = document.getElementById('filterMaxPrice').value;

    if (category) query.set('category', category);
    if (fuelType) query.set('fuelType', fuelType);
    if (brand) query.set('brand', brand);
    if (availability !== '') query.set('availability', availability);
    if (search) query.set('search', search);
    if (rentalMode === 'HOURLY') {
        query.set('maxHourly', maxVal);
    } else {
        query.set('maxPrice', maxVal);
    }

    try {
        const vehicles = await DRIVEON.api(`/api/vehicles?${query.toString()}`, { silent: true });
        countText.textContent = `Showing ${vehicles.length} vehicle${vehicles.length === 1 ? '' : 's'}`;

        if (!vehicles.length) {
            grid.innerHTML = `
                <div class="col-12">
                    <div class="empty-state">
                        <i class="bi bi-car-front fs-1 text-secondary"></i>
                        <h5 class="fw-bold mt-3">No Vehicles Match Your Filters</h5>
                        <p class="text-secondary small">Try clearing a few filters or adjusting your maximum price range.</p>
                        <button class="btn btn-navy btn-sm" onclick="resetFilters()">Reset All Filters</button>
                    </div>
                </div>`;
            return;
        }

        const bookQuerySuffix = (preselectedStart && preselectedEnd)
            ? `&start=${encodeURIComponent(preselectedStart)}&end=${encodeURIComponent(preselectedEnd)}`
            : '';

        grid.innerHTML = vehicles.map(v => {
            const extraSpec = v.seatingCapacity
                ? `${v.seatingCapacity} Seats`
                : (v.engineCapacity ? `${v.engineCapacity} cc` : `${v.rangePerCharge || 200} km Range`);
            const transLabel = v.transmission ? v.transmission : (v.batteryCapacity ? `${v.batteryCapacity} kWh` : 'Gearless/Manual');

            return `
            <div class="col-md-6 col-xl-4">
                <div class="driveon-card h-100 d-flex flex-column">
                    <div class="vehicle-card-img-wrap">
                        <img src="${DRIVEON.escapeHtml(v.imageUrl || '/images/car-creta.svg')}" alt="${DRIVEON.escapeHtml(v.fullName)}">
                        <span class="badge-category">${DRIVEON.escapeHtml(v.categoryDisplayName)}</span>
                        <span class="badge-availability ${v.availability ? 'badge-available' : 'badge-unavailable'}">
                            ${v.availability ? 'Available' : 'Unavailable'}
                        </span>
                    </div>
                    <div class="p-3 d-flex flex-column flex-grow-1">
                        <div class="d-flex justify-content-between align-items-center mb-1">
                            <span class="small fw-semibold text-info">${DRIVEON.escapeHtml(v.brand)}</span>
                            <span class="small text-secondary font-monospace">${DRIVEON.escapeHtml(v.registrationNumber)}</span>
                        </div>
                        <h5 class="fw-bold mb-2">${DRIVEON.escapeHtml(v.model)}</h5>
                        <div class="d-flex flex-wrap gap-1 mb-3">
                            <span class="spec-chip"><i class="bi bi-fuel-pump"></i> ${DRIVEON.escapeHtml(v.fuelType)}</span>
                            <span class="spec-chip"><i class="bi bi-gear"></i> ${DRIVEON.escapeHtml(transLabel)}</span>
                            <span class="spec-chip"><i class="bi bi-speedometer2"></i> ${v.mileage} ${DRIVEON.escapeHtml(v.mileageUnitLabel)}</span>
                            <span class="spec-chip"><i class="bi bi-people"></i> ${DRIVEON.escapeHtml(extraSpec)}</span>
                        </div>

                        <div class="mt-auto pt-3 border-top">
                            <div class="d-flex justify-content-between align-items-center mb-2">
                                <div>
                                    <span class="price-tag">${DRIVEON.formatCurrency(v.hourlyRate)}</span><span class="small text-secondary">/hr</span>
                                </div>
                                <div class="text-end">
                                    <span class="fw-bold text-navy">${DRIVEON.formatCurrency(v.dailyRate)}</span><span class="small text-secondary">/day</span>
                                </div>
                            </div>
                            <div class="d-flex gap-2">
                                <a href="/vehicle-details.html?id=${v.vehicleId}${bookQuerySuffix}" class="btn btn-outline-secondary btn-sm flex-fill rounded-3">
                                    View Details
                                </a>
                                <a href="/booking.html?vehicleId=${v.vehicleId}${bookQuerySuffix}"
                                   class="btn btn-cyan btn-sm flex-fill ${!v.availability ? 'disabled' : ''}">
                                    ${v.availability ? 'Book Now' : 'Booked'}
                                </a>
                            </div>
                        </div>
                    </div>
                </div>
            </div>`;
        }).join('');
    } catch (err) {
        grid.innerHTML = `<div class="col-12"><div class="alert alert-danger">${DRIVEON.escapeHtml(err.message)}</div></div>`;
    }
}

function debounce(fn, delay) {
    let timer;
    return (...args) => {
        clearTimeout(timer);
        timer = setTimeout(() => fn(...args), delay);
    };
}
