/* Shared API client: JSON requests, sign-in token, CSRF token and controlled errors. */
(function (global) {
    'use strict';

    const TOKEN_KEY = 'os.authToken';

    class ApiError extends Error {
        constructor(status, code, message, fieldErrors) {
            super(message);
            this.status = status;
            this.code = code;
            this.fieldErrors = fieldErrors || null;
        }
    }

    function token() {
        try {
            return window.localStorage.getItem(TOKEN_KEY);
        } catch (error) {
            return null;
        }
    }

    function setToken(value) {
        try {
            if (value) {
                window.localStorage.setItem(TOKEN_KEY, value);
            } else {
                window.localStorage.removeItem(TOKEN_KEY);
            }
        } catch (error) {
            // Private browsing may block storage. The session cookie still works.
        }
    }

    async function csrfToken() {
        const response = await fetch('/api/auth/csrf', {
            headers: {Accept: 'application/json'},
            credentials: 'same-origin'
        });
        if (!response.ok) {
            throw new ApiError(response.status, 'CSRF_ERROR', 'The security token could not be loaded.');
        }
        return response.json();
    }

    async function request(path, options) {
        const config = options || {};
        const method = (config.method || 'GET').toUpperCase();
        const headers = Object.assign({
            Accept: 'application/json',
            'X-Requested-With': 'XMLHttpRequest'
        }, config.headers || {});
        if (config.body !== undefined) {
            headers['Content-Type'] = 'application/json';
        }
        const authToken = token();
        if (authToken) {
            headers['X-Auth-Token'] = authToken;
        }
        if (method !== 'GET' && method !== 'HEAD' && !authToken) {
            const csrf = await csrfToken();
            headers[csrf.headerName] = csrf.token;
        }

        let response;
        try {
            response = await fetch(path, {
                method: method,
                headers: headers,
                credentials: 'same-origin',
                body: config.body === undefined ? undefined : JSON.stringify(config.body)
            });
        } catch (error) {
            throw new ApiError(0, 'NETWORK_ERROR', 'The server could not be reached. Check your connection.');
        }

        if (response.status === 204) {
            return null;
        }

        const contentType = response.headers.get('content-type') || '';
        const payload = contentType.includes('application/json') ? await response.json() : null;

        if (!response.ok) {
            const message = payload && payload.message
                ? payload.message
                : 'The request failed. Please try again.';
            throw new ApiError(response.status, payload && payload.code ? payload.code : 'ERROR',
                message, payload ? payload.fieldErrors : null);
        }
        return payload;
    }

    global.Api = {
        ApiError: ApiError,
        get: function (path) {
            return request(path);
        },
        post: function (path, body) {
            return request(path, {method: 'POST', body: body});
        },
        put: function (path, body) {
            return request(path, {method: 'PUT', body: body});
        },
        patch: function (path, body) {
            return request(path, {method: 'PATCH', body: body});
        },
        delete: function (path) {
            return request(path, {method: 'DELETE'});
        },
        csrfToken: csrfToken,
        token: token,
        setToken: setToken
    };
})(window);
