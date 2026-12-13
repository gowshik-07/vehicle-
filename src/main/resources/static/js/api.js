// Shared DRIVEON API, Auth, UI Utilities, Toasts & Confirmation Dialogs
const DRIVEON = (() => {
    const TOKEN_KEY = 'driveon_token';
    const USER_KEY = 'driveon_user';

    function getToken() {
        return localStorage.getItem(TOKEN_KEY);
    }

    function getUser() {
        try {
            const raw = localStorage.getItem(USER_KEY);
            return raw ? JSON.parse(raw) : null;
        } catch {
            return null;
        }
    }

    function saveAuth(authData) {
        if (authData.token) {
            localStorage.setItem(TOKEN_KEY, authData.token);
        }
        const userToStore = { ...authData };
        delete userToStore.token;
        localStorage.setItem(USER_KEY, JSON.stringify(userToStore));
    }

    function logout(redirectUrl = '/login.html') {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(USER_KEY);
        window.location.href = redirectUrl;
    }

    function isLoggedIn() {
        return Boolean(getToken() && getUser());
    }

    function isAdmin() {
        const u = getUser();
        return Boolean(u && u.role === 'ADMIN');
    }

    function showLoading(show = true) {
        let el = document.getElementById('driveonLoader');
        if (!el) {
            el = document.createElement('div');
            el.id = 'driveonLoader';
            el.className = 'loading-overlay';
            el.innerHTML = `
                <div class="text-center text-white">
                    <div class="spinner-border text-info" style="width: 3rem; height: 3rem;" role="status"></div>
                    <div class="mt-2 fw-semibold">Processing...</div>
                </div>`;
            document.body.appendChild(el);
        }
        el.classList.toggle('show', show);
    }

    function toast(message, type = 'info') {
        let container = document.getElementById('driveonToastContainer');
        if (!container) {
            container = document.createElement('div');
            container.id = 'driveonToastContainer';
            container.className = 'driveon-toast-container';
            document.body.appendChild(container);
        }
        const iconMap = {
            success: 'bi-check-circle-fill text-success',
            error: 'bi-exclamation-triangle-fill text-danger',
            warning: 'bi-exclamation-circle-fill text-warning',
            info: 'bi-info-circle-fill text-info'
        };
        const toastEl = document.createElement('div');
        toastEl.className = `driveon-toast toast-${type}`;
        toastEl.innerHTML = `
            <i class="bi ${iconMap[type] || iconMap.info} fs-5"></i>
            <div class="flex-grow-1 small">${escapeHtml(message)}</div>
            <button type="button" class="btn-close btn-close-white btn-sm" aria-label="Close"></button>`;
        toastEl.querySelector('button').onclick = () => toastEl.remove();
        container.appendChild(toastEl);
        setTimeout(() => toastEl.remove(), 4500);
    }

    function confirmDialog(title, message, confirmLabel = 'Confirm', confirmClass = 'btn-danger') {
        return new Promise((resolve) => {
            let modalEl = document.getElementById('driveonConfirmModal');
            if (!modalEl) {
                modalEl = document.createElement('div');
                modalEl.id = 'driveonConfirmModal';
                modalEl.className = 'modal fade';
                modalEl.tabIndex = -1;
                modalEl.innerHTML = `
                    <div class="modal-dialog modal-dialog-centered">
                        <div class="modal-content border-0 shadow-lg rounded-4">
                            <div class="modal-header border-0 pb-0">
                                <h5 class="modal-title fw-bold" id="confirmModalTitle"></h5>
                                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                            </div>
                            <div class="modal-body text-secondary" id="confirmModalMsg"></div>
                            <div class="modal-footer border-0 pt-0">
                                <button type="button" class="btn btn-light rounded-3" data-bs-dismiss="modal" id="confirmModalCancel">Cancel</button>
                                <button type="button" class="btn rounded-3" id="confirmModalOk">Confirm</button>
                            </div>
                        </div>
                    </div>`;
                document.body.appendChild(modalEl);
            }
            document.getElementById('confirmModalTitle').textContent = title;
            document.getElementById('confirmModalMsg').textContent = message;
            const okBtn = document.getElementById('confirmModalOk');
            okBtn.textContent = confirmLabel;
            okBtn.className = `btn rounded-3 ${confirmClass}`;

            const modal = new bootstrap.Modal(modalEl);
            let decided = false;

            okBtn.onclick = () => {
                decided = true;
                modal.hide();
                resolve(true);
            };
            modalEl.addEventListener('hidden.bs.modal', () => {
                if (!decided) resolve(false);
            }, { once: true });
            modal.show();
        });
    }

    async function api(url, options = {}) {
        const headers = { ...(options.headers || {}) };
        if (!(options.body instanceof FormData) && !headers['Content-Type']) {
            headers['Content-Type'] = 'application/json';
        }
        const token = getToken();
        if (token) {
            headers['Authorization'] = `Bearer ${token}`;
        }

        const showSpinner = options.silent !== true;
        if (showSpinner) showLoading(true);
        try {
            const response = await fetch(url, { ...options, headers });
            if (response.status === 401 && !url.includes('/api/auth/login')) {
                localStorage.removeItem(TOKEN_KEY);
                localStorage.removeItem(USER_KEY);
                throw new Error('Session expired or unauthorized. Please log in again.');
            }
            const contentType = response.headers.get('content-type') || '';
            const payload = contentType.includes('application/json')
                ? await response.json()
                : await response.text();

            if (!response.ok) {
                const msg = (payload && payload.message) ? payload.message : `Request failed (${response.status})`;
                throw new Error(msg);
            }
            return payload;
        } finally {
            if (showSpinner) showLoading(false);
        }
    }

    function formatCurrency(val) {
        const num = Number(val || 0);
        return '₹' + num.toLocaleString('en-IN', { minimumFractionDigits: 0, maximumFractionDigits: 2 });
    }

    function formatDateTime(dtStr) {
        if (!dtStr) return '-';
        const d = new Date(dtStr);
        if (isNaN(d.getTime())) return dtStr;
        return d.toLocaleString('en-IN', {
            day: '2-digit', month: 'short', year: 'numeric',
            hour: '2-digit', minute: '2-digit'
        });
    }

    function escapeHtml(str) {
        if (str === null || str === undefined) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function renderNavbar(activePage = '') {
        const navTarget = document.getElementById('navbarContainer');
        if (!navTarget) return;

        const user = getUser();
        const bookingsLink = user && user.role === 'ADMIN' ? '/admin-dashboard.html' : '/customer-dashboard.html';
        const authHtml = user ? `
            <div class="d-flex align-items-center gap-2">
                <a href="${user.role === 'ADMIN' ? '/admin-dashboard.html' : '/customer-dashboard.html'}" class="btn btn-outline-cyan btn-sm">
                    <i class="bi bi-person-circle me-1"></i>${escapeHtml(user.name)}
                </a>
                <button type="button" class="btn btn-sm btn-outline-light rounded-3" onclick="DRIVEON.logout()">
                    <i class="bi bi-box-arrow-right"></i> Logout
                </button>
            </div>` : `
            <div class="d-flex align-items-center gap-2">
                <a href="/login.html" class="btn btn-outline-cyan btn-sm">Login</a>
                <a href="/register.html" class="btn btn-cyan btn-sm">Register</a>
            </div>`;

        navTarget.innerHTML = `
        <nav class="navbar navbar-expand-lg driveon-navbar sticky-top">
            <div class="container">
                <a class="navbar-brand-logo" href="/index.html">
                    <span class="brand-badge"><i class="bi bi-lightning-charge-fill"></i></span>
                    <span>DRIVE<span style="color: var(--cyan-400);">ON</span></span>
                </a>
                <button class="navbar-toggler border-0 text-white" type="button" data-bs-toggle="collapse" data-bs-target="#driveonNav">
                    <i class="bi bi-list fs-2"></i>
                </button>
                <div class="collapse navbar-collapse" id="driveonNav">
                    <ul class="navbar-nav mx-auto mb-2 mb-lg-0 gap-lg-1">
                        <li class="nav-item"><a class="nav-link ${activePage === 'home' ? 'active' : ''}" href="/index.html">Home</a></li>
                        <li class="nav-item"><a class="nav-link ${activePage === 'vehicles' ? 'active' : ''}" href="/vehicles.html">Explore Vehicles</a></li>
                        <li class="nav-item"><a class="nav-link ${activePage === 'bookings' ? 'active' : ''}" href="${bookingsLink}">My Bookings</a></li>
                        <li class="nav-item"><a class="nav-link" href="/index.html#about">About</a></li>
                        <li class="nav-item"><a class="nav-link" href="/index.html#contact">Contact</a></li>
                    </ul>
                    ${authHtml}
                </div>
            </div>
        </nav>`;
    }

    function renderFooter() {
        const footerTarget = document.getElementById('footerContainer');
        if (!footerTarget) return;
        footerTarget.innerHTML = `
        <footer class="driveon-footer" id="contact">
            <div class="container">
                <div class="row g-4">
                    <div class="col-lg-4">
                        <div class="navbar-brand-logo mb-3">
                            <span class="brand-badge"><i class="bi bi-lightning-charge-fill"></i></span>
                            <span>DRIVE<span style="color: var(--cyan-400);">ON</span></span>
                        </div>
                        <p class="small">Next-generation Vehicle Rental &amp; Fleet Management platform offering transparent hourly and daily mobility across Cars, Scooters, Motorcycles, and Electric Vehicles.</p>
                        <div class="d-flex gap-3 mt-3 fs-5">
                            <a href="#contact" aria-label="Instagram"><i class="bi bi-instagram"></i></a>
                            <a href="#contact" aria-label="LinkedIn"><i class="bi bi-linkedin"></i></a>
                            <a href="#contact" aria-label="Twitter"><i class="bi bi-twitter-x"></i></a>
                            <a href="#contact" aria-label="YouTube"><i class="bi bi-youtube"></i></a>
                        </div>
                    </div>
                    <div class="col-lg-2 col-md-4">
                        <h6 class="text-white fw-bold mb-3">Quick Links</h6>
                        <ul class="list-unstyled small d-grid gap-2">
                            <li><a href="/index.html">Home</a></li>
                            <li><a href="/vehicles.html">Explore Vehicles</a></li>
                            <li><a href="/booking.html">Book a Ride</a></li>
                            <li><a href="/customer-dashboard.html">Customer Portal</a></li>
                            <li><a href="/admin-dashboard.html">Admin Console</a></li>
                        </ul>
                    </div>
                    <div class="col-lg-3 col-md-4">
                        <h6 class="text-white fw-bold mb-3">Vehicle Categories</h6>
                        <ul class="list-unstyled small d-grid gap-2">
                            <li><a href="/vehicles.html?category=CAR">Cars &amp; SUVs (₹250/hr)</a></li>
                            <li><a href="/vehicles.html?category=SCOOTER">City Scooters (₹40/hr)</a></li>
                            <li><a href="/vehicles.html?category=MOTORCYCLE">Motorcycles (₹80/hr)</a></li>
                            <li><a href="/vehicles.html?category=ELECTRIC_VEHICLE">Electric Vehicles (₹200/hr)</a></li>
                        </ul>
                    </div>
                    <div class="col-lg-3 col-md-4">
                        <h6 class="text-white fw-bold mb-3">Contact Us</h6>
                        <ul class="list-unstyled small d-grid gap-2">
                            <li><i class="bi bi-geo-alt text-info me-2"></i>100ft Road, Indiranagar, Bengaluru 560038</li>
                            <li><i class="bi bi-telephone text-info me-2"></i>+91 80 4123 9800</li>
                            <li><i class="bi bi-envelope text-info me-2"></i>support@driveon.com</li>
                            <li><i class="bi bi-clock text-info me-2"></i>24/7 Fleet Assistance</li>
                        </ul>
                    </div>
                </div>
                <hr class="border-secondary my-4">
                <div class="d-flex flex-wrap justify-content-between small">
                    <span>&copy; 2026 DRIVEON Mobility Pvt. Ltd. All rights reserved.</span>
                    <span>Built with Java Spring Boot, OOPS &amp; MySQL</span>
                </div>
            </div>
        </footer>`;
    }

    return {
        getToken,
        getUser,
        saveAuth,
        logout,
        isLoggedIn,
        isAdmin,
        showLoading,
        toast,
        confirmDialog,
        api,
        formatCurrency,
        formatDateTime,
        escapeHtml,
        renderNavbar,
        renderFooter
    };
})();
