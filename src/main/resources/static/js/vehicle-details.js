let currentVehicleId = null;

document.addEventListener('DOMContentLoaded', () => {
    DRIVEON.renderNavbar('vehicles');
    DRIVEON.renderFooter();

    const params = new URLSearchParams(window.location.search);
    currentVehicleId = params.get('id');
    if (!currentVehicleId) {
        document.getElementById('detailsContainer').innerHTML =
            `<div class="alert alert-warning">No vehicle selected. <a href="/vehicles.html">Browse fleet</a>.</div>`;
        return;
    }
    loadVehicleDetails(currentVehicleId, params.get('start') || '', params.get('end') || '');
});

async function loadVehicleDetails(id, startParam, endParam) {
    const container = document.getElementById('detailsContainer');
    try {
        const [v, slots, reviews] = await Promise.all([
            DRIVEON.api(`/api/vehicles/${id}`),
            DRIVEON.api(`/api/vehicles/${id}/slots`, { silent: true }),
            DRIVEON.api(`/api/vehicles/${id}/reviews`, { silent: true })
        ]);

        const gallery = (v.galleryImages && v.galleryImages.length) ? v.galleryImages : [v.imageUrl || '/images/car-creta.svg'];
        const bookQuery = (startParam && endParam)
            ? `&start=${encodeURIComponent(startParam)}&end=${encodeURIComponent(endParam)}`
            : '';

        const slotsHtml = slots.length
            ? slots.map(s => `
                <div class="d-flex justify-content-between align-items-center p-2 rounded-3 bg-light mb-2 small">
                    <span><i class="bi bi-calendar-x text-danger me-2"></i>${DRIVEON.formatDateTime(s.startDateTime)} &rarr; ${DRIVEON.formatDateTime(s.endDateTime)}</span>
                    <span class="status-pill status-${s.bookingStatus}">${s.bookingStatus}</span>
                </div>`).join('')
            : `<div class="p-3 rounded-3 bg-success-subtle text-success small fw-semibold">
                   <i class="bi bi-calendar-check me-2"></i>No upcoming conflicts — wide open for booking!
               </div>`;

        const reviewsHtml = reviews.length
            ? reviews.map(r => `
                <div class="p-3 rounded-3 border mb-2 bg-white">
                    <div class="d-flex justify-content-between">
                        <span class="fw-bold small">${DRIVEON.escapeHtml(r.customerName)}</span>
                        <span class="text-warning small">${'★'.repeat(r.rating)}${'☆'.repeat(5 - r.rating)}</span>
                    </div>
                    <p class="small text-secondary mb-0 mt-1">${DRIVEON.escapeHtml(r.comment)}</p>
                </div>`).join('')
            : `<p class="text-secondary small">No customer reviews yet. Be the first to review after your trip!</p>`;

        container.innerHTML = `
        <nav aria-label="breadcrumb" class="mb-3">
            <ol class="breadcrumb small">
                <li class="breadcrumb-item"><a href="/index.html">Home</a></li>
                <li class="breadcrumb-item"><a href="/vehicles.html">Vehicles</a></li>
                <li class="breadcrumb-item active">${DRIVEON.escapeHtml(v.fullName)}</li>
            </ol>
        </nav>

        <div class="row g-4">
            <!-- Gallery & Overview -->
            <div class="col-lg-7">
                <div class="driveon-card p-3 mb-4">
                    <div class="rounded-4 overflow-hidden bg-dark mb-3" style="height: 360px;">
                        <img id="mainGalleryImg" src="${DRIVEON.escapeHtml(gallery[0])}" class="w-100 h-100 object-fit-cover" alt="${DRIVEON.escapeHtml(v.fullName)}">
                    </div>
                    <div class="d-flex gap-2 flex-wrap">
                        ${gallery.map((img, idx) => `
                            <img src="${DRIVEON.escapeHtml(img)}" class="rounded-3 border ${idx === 0 ? 'border-info border-2' : ''}"
                                 style="width: 90px; height: 60px; object-fit: cover; cursor: pointer;"
                                 onclick="switchGalleryImage(this, '${DRIVEON.escapeHtml(img)}')">
                        `).join('')}
                    </div>
                </div>

                <div class="driveon-card p-4 mb-4">
                    <h5 class="fw-bold mb-3">Specifications &amp; Telemetry</h5>
                    <div class="row g-3">
                        <div class="col-6 col-md-4"><div class="small text-secondary">Category</div><div class="fw-bold">${DRIVEON.escapeHtml(v.categoryDisplayName)}</div></div>
                        <div class="col-6 col-md-4"><div class="small text-secondary">Fuel Type</div><div class="fw-bold">${DRIVEON.escapeHtml(v.fuelType)}</div></div>
                        <div class="col-6 col-md-4"><div class="small text-secondary">Efficiency</div><div class="fw-bold">${v.mileage} ${DRIVEON.escapeHtml(v.mileageUnitLabel)}</div></div>
                        <div class="col-6 col-md-4"><div class="small text-secondary">Reg. Number</div><div class="fw-bold font-monospace">${DRIVEON.escapeHtml(v.registrationNumber)}</div></div>
                        <div class="col-6 col-md-4"><div class="small text-secondary">Odometer</div><div class="fw-bold">${v.currentOdometer} km</div></div>
                        <div class="col-6 col-md-4"><div class="small text-secondary">Color / Year</div><div class="fw-bold">${DRIVEON.escapeHtml(v.color || 'Standard')} (${v.yearOfManufacture || 2025})</div></div>
                        ${v.seatingCapacity ? `<div class="col-6 col-md-4"><div class="small text-secondary">Seating</div><div class="fw-bold">${v.seatingCapacity} Passengers</div></div>` : ''}
                        ${v.transmission ? `<div class="col-6 col-md-4"><div class="small text-secondary">Transmission</div><div class="fw-bold">${DRIVEON.escapeHtml(v.transmission)}</div></div>` : ''}
                        ${v.engineCapacity ? `<div class="col-6 col-md-4"><div class="small text-secondary">Engine</div><div class="fw-bold">${v.engineCapacity} cc</div></div>` : ''}
                        ${v.batteryCapacity ? `<div class="col-6 col-md-4"><div class="small text-secondary">Battery</div><div class="fw-bold">${v.batteryCapacity} kWh</div></div>` : ''}
                        ${v.rangePerCharge ? `<div class="col-6 col-md-4"><div class="small text-secondary">Range / Charge</div><div class="fw-bold">${v.rangePerCharge} km</div></div>` : ''}
                    </div>
                    <hr>
                    <p class="text-secondary small mb-0">${DRIVEON.escapeHtml(v.description || 'Well-maintained fleet vehicle inspected prior to every handover.')}</p>
                </div>

                <!-- Reviews -->
                <div class="driveon-card p-4">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <h5 class="fw-bold mb-0">Customer Reviews (${v.reviewCount || 0})</h5>
                        <span class="badge bg-warning text-dark">★ ${v.averageRating || 4.8}</span>
                    </div>
                    <div id="reviewsList">${reviewsHtml}</div>
                    ${DRIVEON.isLoggedIn() && !DRIVEON.isAdmin() ? `
                    <form id="reviewForm" class="mt-3 pt-3 border-top">
                        <h6 class="fw-bold small">Leave a Review</h6>
                        <div class="row g-2">
                            <div class="col-md-3">
                                <select id="reviewRating" class="form-select form-select-sm rounded-3">
                                    <option value="5">5 ★ Excellent</option>
                                    <option value="4">4 ★ Great</option>
                                    <option value="3">3 ★ Good</option>
                                    <option value="2">2 ★ Fair</option>
                                    <option value="1">1 ★ Poor</option>
                                </select>
                            </div>
                            <div class="col-md-7">
                                <input type="text" id="reviewComment" class="form-control form-control-sm rounded-3" placeholder="Share your ride experience..." required>
                            </div>
                            <div class="col-md-2">
                                <button type="submit" class="btn btn-navy btn-sm w-100">Post</button>
                            </div>
                        </div>
                    </form>` : ''}
                </div>
            </div>

            <!-- Tariffs, Calendar & Booking CTA -->
            <div class="col-lg-5">
                <div class="driveon-card p-4 sticky-lg-top" style="top: 86px;">
                    <div class="d-flex justify-content-between align-items-start mb-2">
                        <div>
                            <span class="badge bg-info text-dark mb-1">${DRIVEON.escapeHtml(v.categoryDisplayName)}</span>
                            <h3 class="fw-bold mb-0">${DRIVEON.escapeHtml(v.fullName)}</h3>
                        </div>
                        <span class="status-pill ${v.availability ? 'status-COMPLETED' : 'status-CANCELLED'}">
                            ${v.availability ? 'Available' : 'Unavailable'}
                        </span>
                    </div>
                    <p class="small text-secondary mb-3">${DRIVEON.escapeHtml(v.specificationSummary)}</p>

                    <div class="row g-2 mb-3">
                        <div class="col-6">
                            <div class="p-3 rounded-4 bg-light text-center">
                                <div class="small text-secondary">Hourly Tariff</div>
                                <div class="fs-4 fw-bold text-navy">${DRIVEON.formatCurrency(v.hourlyRate)}</div>
                            </div>
                        </div>
                        <div class="col-6">
                            <div class="p-3 rounded-4 bg-light text-center">
                                <div class="small text-secondary">Daily Tariff</div>
                                <div class="fs-4 fw-bold text-navy">${DRIVEON.formatCurrency(v.dailyRate)}</div>
                            </div>
                        </div>
                    </div>

                    <div class="p-3 rounded-3 border mb-3 d-flex justify-content-between align-items-center">
                        <span class="small fw-semibold">Refundable Security Deposit</span>
                        <span class="fw-bold text-primary">${DRIVEON.formatCurrency(v.securityDeposit)}</span>
                    </div>

                    <h6 class="fw-bold small text-uppercase text-secondary mb-2">Availability Calendar (Booked Slots)</h6>
                    <div class="mb-3">${slotsHtml}</div>

                    <h6 class="fw-bold small text-uppercase text-secondary mb-2">Rental Conditions</h6>
                    <ul class="small text-secondary ps-3 mb-4">
                        <li>Valid original Driving Licence required at vehicle pickup.</li>
                        <li>Security deposit is 100% refundable upon safe, on-time return.</li>
                        <li>Return odometer reading is verified at handover.</li>
                        <li>Helmets provided for all Scooters &amp; Motorcycles.</li>
                    </ul>

                    <a href="/booking.html?vehicleId=${v.vehicleId}${bookQuery}"
                       class="btn btn-cyan btn-lg w-100 ${!v.availability ? 'disabled' : ''}">
                        <i class="bi bi-calendar2-check me-2"></i>
                        ${v.availability ? 'Proceed to Book Vehicle' : 'Currently Unavailable'}
                    </a>
                </div>
            </div>
        </div>`;

        const reviewForm = document.getElementById('reviewForm');
        if (reviewForm) {
            reviewForm.addEventListener('submit', async (e) => {
                e.preventDefault();
                const rating = parseInt(document.getElementById('reviewRating').value, 10);
                const comment = document.getElementById('reviewComment').value.trim();
                if (!comment) return;
                try {
                    await DRIVEON.api(`/api/vehicles/${id}/reviews`, {
                        method: 'POST',
                        body: JSON.stringify({ rating, comment })
                    });
                    DRIVEON.toast('Thank you! Your review has been posted.', 'success');
                    loadVehicleDetails(id, startParam, endParam);
                } catch (err) {
                    DRIVEON.toast(err.message, 'error');
                }
            });
        }
    } catch (err) {
        container.innerHTML = `<div class="alert alert-danger">${DRIVEON.escapeHtml(err.message)}</div>`;
    }
}

function switchGalleryImage(el, src) {
    document.getElementById('mainGalleryImg').src = src;
    el.parentElement.querySelectorAll('img').forEach(i => i.classList.remove('border-info', 'border-2'));
    el.classList.add('border-info', 'border-2');
}
