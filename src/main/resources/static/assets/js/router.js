/* Single-page router: swaps <main> without a full reload and caches visited pages. */
(function (global) {
    'use strict';

    const ROUTES = {
        '/': {page: 'home'},
        '/index.html': {page: 'home'},
        '/search.html': {page: 'search', script: '/assets/js/search.js'},
        '/opportunity.html': {page: 'opportunity', script: '/assets/js/opportunity.js'},
        '/dashboard.html': {page: 'dashboard', script: '/assets/js/dashboard.js'},
        '/profile.html': {page: 'profile', script: '/assets/js/profile.js'},
        '/organization.html': {page: 'organization', script: '/assets/js/organization.js'},
        '/login.html': {page: 'auth', script: '/assets/js/auth.js'},
        '/register.html': {page: 'auth', script: '/assets/js/auth.js'}
    };

    // Stateful pages rebuild from their saved state or the API on each visit.
    const NO_CACHE = ['/search.html', '/opportunity.html', '/login.html', '/register.html'];

    const modules = {};
    const cache = new Map();
    const loadedScripts = new Map();
    let current = null;
    let navToken = 0;

    function addScript(src) {
        if (!loadedScripts.has(src)) {
            loadedScripts.set(src, new Promise(function (resolve, reject) {
                const script = document.createElement('script');
                script.src = src;
                script.onload = function () {
                    resolve();
                };
                script.onerror = function () {
                    loadedScripts.delete(src);
                    reject(new Error('Could not load ' + src));
                };
                document.head.appendChild(script);
            }));
        }
        return loadedScripts.get(src);
    }

    function newKey() {
        return 'os-' + Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 8);
    }

    function routeOf(pathname) {
        return ROUTES[pathname] || null;
    }

    function isCacheable(pathname) {
        return NO_CACHE.indexOf(pathname) < 0;
    }

    function ensureMain() {
        let main = document.querySelector('main');
        if (!main) {
            main = document.createElement('main');
            main.className = 'container';
            document.body.insertBefore(main, document.getElementById('site-footer'));
        }
        return main;
    }

    /** Keeps the page the user is leaving so Back can restore it instantly. */
    function stashCurrent(notifyPage) {
        if (!current) {
            return;
        }
        UI.rememberScroll(current.key);
        if (notifyPage) {
            window.dispatchEvent(new Event('os:leave'));
        }
        if (current.cacheable) {
            cache.set(current.key, {
                path: current.path,
                title: current.title,
                main: current.main
            });
        }
    }

    function showMain(main) {
        const old = document.querySelector('main');
        main.classList.remove('page-enter');
        // Force the entrance animation to replay.
        void main.offsetWidth;
        main.classList.add('page-enter');
        if (old && old !== main) {
            old.replaceWith(main);
        } else if (!old) {
            document.body.insertBefore(main, document.getElementById('site-footer'));
        }
        if (typeof UI.hydrateAlegria === 'function') {
            UI.hydrateAlegria(main);
        }
    }

    function setTitle(title) {
        if (title) {
            document.title = title;
        }
    }

    async function loadFresh(route, url) {
        const response = await fetch(url, {
            headers: {Accept: 'text/html'},
            credentials: 'same-origin'
        });
        if (!response.ok) {
            throw new Error('Page could not be loaded.');
        }
        const html = await response.text();
        const doc = new DOMParser().parseFromString(html, 'text/html');
        const sourceMain = doc.querySelector('main');
        if (!sourceMain) {
            throw new Error('Page has no main section.');
        }
        if (route.script) {
            await addScript(route.script);
        }
        return {main: document.importNode(sourceMain, true), title: doc.title};
    }

    function finishScroll(opts) {
        if (opts.restoreScroll) {
            requestAnimationFrame(function () {
                UI.restoreScroll(true);
                setTimeout(function () {
                    UI.restoreScroll(true);
                    UI.lockScrollSave(false);
                }, 150);
            });
        } else {
            window.scrollTo(0, 0);
            setTimeout(function () {
                UI.lockScrollSave(false);
            }, 60);
        }
    }

    async function renderEntry(entry, opts) {
        const token = ++navToken;
        const pathname = entry.pathname;
        const route = routeOf(pathname);
        const cached = isCacheable(pathname) ? cache.get(entry.key) : null;

        if (cached && cached.path === pathname) {
            if (token !== navToken) {
                return;
            }
            showMain(cached.main);
            setTitle(cached.title);
            UI.setActiveNav(pathname);
            current = {
                key: entry.key,
                path: pathname,
                title: cached.title,
                main: cached.main,
                cacheable: true
            };
            finishScroll(opts);
            return;
        }

        if (!route) {
            window.location.href = entry.url;
            return;
        }

        let loaded;
        try {
            loaded = await loadFresh(route, entry.url);
        } catch (error) {
            if (token === navToken) {
                window.location.href = entry.url;
            }
            return;
        }
        if (token !== navToken) {
            return;
        }
        showMain(loaded.main);
        setTitle(loaded.title);
        UI.setActiveNav(pathname);
        current = {
            key: entry.key,
            path: pathname,
            title: loaded.title,
            main: loaded.main,
            cacheable: isCacheable(pathname)
        };
        try {
            const module = modules[route.page];
            if (module) {
                await module(loaded.main);
            }
        } catch (error) {
            // The page script shows its own errors.
        }
        if (token === navToken) {
            finishScroll(opts);
        }
    }

    async function navigate(url, options) {
        const config = options || {};
        const target = new URL(url, window.location.href);
        if (target.origin !== window.location.origin || !routeOf(target.pathname)) {
            window.location.href = target.href;
            return;
        }
        stashCurrent(true);
        UI.lockScrollSave(true);

        const key = newKey();
        const relative = target.pathname + target.search + target.hash;
        if (config.replace) {
            history.replaceState({osKey: key}, '', relative);
        } else {
            history.pushState({osKey: key}, '', relative);
        }
        await renderEntry({
            key: key,
            url: relative,
            pathname: target.pathname
        }, {restoreScroll: false});
    }

    function onPopState(event) {
        const state = event.state || {};
        const key = state.osKey || UI.entryKey();
        const url = window.location.pathname + window.location.search + window.location.hash;
        // The browser already moved to the target entry. Keep the page being left
        // and its scroll position under its own key before rendering the target.
        stashCurrent(false);
        UI.lockScrollSave(true);
        renderEntry({
            key: key,
            url: url,
            pathname: window.location.pathname
        }, {restoreScroll: true});
    }

    function onClick(event) {
        if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey
            || event.shiftKey || event.altKey) {
            return;
        }
        const anchor = event.target.closest ? event.target.closest('a[href]') : null;
        if (!anchor || anchor.hasAttribute('download')
            || (anchor.target && anchor.target !== '_self')) {
            return;
        }
        const href = anchor.getAttribute('href');
        if (!href || href.charAt(0) === '#' || /^(mailto:|tel:|javascript:)/i.test(href)) {
            return;
        }
        const target = new URL(anchor.href, window.location.href);
        if (target.origin !== window.location.origin || !routeOf(target.pathname)) {
            return;
        }
        event.preventDefault();
        // A header link to the page you are already on only scrolls to the top.
        if (target.pathname === window.location.pathname && target.search === window.location.search
            && anchor.closest('.site-header')) {
            window.scrollTo({top: 0, behavior: 'smooth'});
            return;
        }
        navigate(target.href, {});
    }

    function start() {
        const pathname = window.location.pathname === '/' ? '/' : window.location.pathname;
        const route = routeOf(pathname);
        const main = ensureMain();
        const key = UI.entryKey();
        current = {
            key: key,
            path: pathname,
            title: document.title,
            main: main,
            cacheable: isCacheable(pathname)
        };
        document.addEventListener('click', onClick);
        window.addEventListener('popstate', onPopState);

        if (!route) {
            return;
        }
        const module = modules[route.page];
        if (module) {
            Promise.resolve().then(function () {
                return module(main);
            }).catch(function () {
                // The page script shows its own errors.
            });
        } else if (route.script) {
            addScript(route.script).then(function () {
                if (modules[route.page]) {
                    return modules[route.page](main);
                }
                return null;
            }).catch(function () {
                // Links fall back to normal page loads.
            });
        }
    }

    UI.page = function (name, init) {
        modules[name] = init;
    };

    UI.go = function (url, options) {
        navigate(url, options).catch(function () {
            window.location.href = url;
        });
    };

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', start);
    } else {
        start();
    }
})(window);
