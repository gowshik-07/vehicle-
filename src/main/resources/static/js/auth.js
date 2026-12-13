document.addEventListener('DOMContentLoaded', () => {
    DRIVEON.renderNavbar();
    DRIVEON.renderFooter();

    const togglePwdBtn = document.getElementById('togglePwdBtn');
    if (togglePwdBtn) {
        togglePwdBtn.addEventListener('click', () => {
            const pwdInput = document.getElementById('loginPassword');
            const isPwd = pwdInput.type === 'password';
            pwdInput.type = isPwd ? 'text' : 'password';
            togglePwdBtn.innerHTML = isPwd ? '<i class="bi bi-eye-slash"></i>' : '<i class="bi bi-eye"></i>';
        });
    }

    const loginForm = document.getElementById('loginForm');
    if (loginForm) {
        loginForm.addEventListener('submit', handleLogin);
    }

    const registerForm = document.getElementById('registerForm');
    if (registerForm) {
        registerForm.addEventListener('submit', handleRegister);
    }
});

function fillDemo(email, password) {
    document.getElementById('loginEmail').value = email;
    document.getElementById('loginPassword').value = password;
}

function showAuthError(msg) {
    const box = document.getElementById('authErrorBox');
    box.textContent = msg;
    box.classList.remove('d-none');
}

async function handleLogin(e) {
    e.preventDefault();
    document.getElementById('authErrorBox').classList.add('d-none');
    const email = document.getElementById('loginEmail').value.trim();
    const password = document.getElementById('loginPassword').value;

    if (!email || !password) {
        showAuthError('Please enter both email and password.');
        return;
    }

    try {
        const res = await DRIVEON.api('/api/auth/login', {
            method: 'POST',
            body: JSON.stringify({ email, password })
        });
        DRIVEON.saveAuth(res);
        DRIVEON.toast(`Welcome back, ${res.name}!`, 'success');

        const params = new URLSearchParams(window.location.search);
        const redirect = params.get('redirect');
        setTimeout(() => {
            if (redirect) {
                window.location.href = redirect;
            } else if (res.role === 'ADMIN') {
                window.location.href = '/admin-dashboard.html';
            } else {
                window.location.href = '/customer-dashboard.html';
            }
        }, 450);
    } catch (err) {
        showAuthError(err.message);
    }
}

async function handleRegister(e) {
    e.preventDefault();
    document.getElementById('authErrorBox').classList.add('d-none');

    const name = document.getElementById('regName').value.trim();
    const email = document.getElementById('regEmail').value.trim();
    const phone = document.getElementById('regPhone').value.trim();
    const drivingLicense = document.getElementById('regLicense').value.trim();
    const address = document.getElementById('regAddress').value.trim();
    const password = document.getElementById('regPassword').value;
    const confirmPassword = document.getElementById('regConfirmPassword').value;

    if (!name || name.length < 2) return showAuthError('Please enter your full name.');
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return showAuthError('Please enter a valid email address.');
    if (phone.replace(/\D/g, '').length < 10) return showAuthError('Phone number must contain at least 10 digits.');
    if (drivingLicense.length < 5) return showAuthError('Please enter a valid driving licence number.');
    if (address.length < 5) return showAuthError('Please enter your complete residential address.');
    if (password.length < 6) return showAuthError('Password must be at least 6 characters.');
    if (password !== confirmPassword) return showAuthError('Passwords do not match.');

    try {
        const res = await DRIVEON.api('/api/auth/register', {
            method: 'POST',
            body: JSON.stringify({ name, email, phone, drivingLicense, address, password })
        });
        DRIVEON.saveAuth(res);
        DRIVEON.toast('Registration successful! Welcome to DRIVEON.', 'success');
        setTimeout(() => {
            window.location.href = '/customer-dashboard.html';
        }, 500);
    } catch (err) {
        showAuthError(err.message);
    }
}
