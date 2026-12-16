/* Sign in and registration forms. */
(function () {
    'use strict';

    function setFieldErrors(error) {
        const notice = document.getElementById('form-notice');
        notice.innerHTML = '';
        ['email', 'password', 'displayName'].forEach(function (field) {
            const slot = document.getElementById(field + '-error');
            if (slot) {
                slot.textContent = '';
            }
        });
        if (error.fieldErrors) {
            Object.keys(error.fieldErrors).forEach(function (field) {
                const slot = document.getElementById(field + '-error');
                if (slot) {
                    slot.textContent = error.fieldErrors[field];
                }
            });
        }
        notice.innerHTML = UI.errorBox(error.message);
    }

    function nextTarget(session) {
        const requested = new URLSearchParams(window.location.search).get('next');
        if (requested && /^\/[A-Za-z0-9_\-./?=&%]*$/.test(requested)) {
            return requested;
        }
        return session && session.accountType === 'ORGANIZATION' ? '/organization.html' : '/index.html';
    }

    async function handleLogin(event) {
        event.preventDefault();
        const button = document.getElementById('login-submit');
        const email = document.getElementById('email').value.trim();
        const password = document.getElementById('password').value;
        const notice = document.getElementById('form-notice');
        notice.innerHTML = '';

        if (!email || !password) {
            notice.innerHTML = UI.errorBox('Enter your email and password.');
            return;
        }

        button.disabled = true;
        button.textContent = 'Signing in…';
        try {
            const session = await Api.post('/api/auth/login', {email: email, password: password});
            if (session.authToken) {
                Api.setToken(session.authToken);
            }
            UI.go(nextTarget(session), {replace: true});
        } catch (error) {
            if (error.code === 'INVALID_CREDENTIALS') {
                notice.innerHTML = UI.errorBox('Email or password is not correct.');
            } else {
                setFieldErrors(error);
            }
            button.disabled = false;
            button.textContent = 'Sign in';
        }
    }

    async function handleRegister(event) {
        event.preventDefault();
        const button = document.getElementById('register-submit');
        const notice = document.getElementById('form-notice');
        notice.innerHTML = '';
        const accountType = document.querySelector('input[name="accountType"]:checked').value;
        const displayName = document.getElementById('displayName').value.trim();
        const email = document.getElementById('email').value.trim();
        const password = document.getElementById('password').value;

        if (password.length < 8) {
            document.getElementById('password-error').textContent = 'Use at least 8 characters.';
            return;
        }

        button.disabled = true;
        button.textContent = 'Creating account…';
        try {
            const session = await Api.post('/api/auth/register', {
                displayName: displayName,
                email: email,
                password: password,
                accountType: accountType
            });
            if (session.authToken) {
                Api.setToken(session.authToken);
            }
            UI.go(nextTarget(session), {replace: true});
        } catch (error) {
            setFieldErrors(error);
            button.disabled = false;
            button.textContent = 'Create account';
        }
    }

    UI.page('auth', async function () {
        UI.renderFooter();
        const session = await UI.renderHeader(null);
        if (session) {
            UI.go(nextTarget(session), {replace: true});
            return;
        }
        const loginForm = document.getElementById('login-form');
        if (loginForm) {
            loginForm.addEventListener('submit', handleLogin);
        }
        const registerForm = document.getElementById('register-form');
        if (registerForm) {
            registerForm.addEventListener('submit', handleRegister);
        }
    });
})();
