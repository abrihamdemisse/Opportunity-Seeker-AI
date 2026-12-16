/* Shared page chrome, formatting and small view helpers. */
(function (global) {
    'use strict';

    const LABELS = {
        INTERNSHIP: 'Internship',
        JOB: 'Job',
        SCHOLARSHIP: 'Scholarship',
        FELLOWSHIP: 'Fellowship',
        COMPETITION: 'Competition',
        HACKATHON: 'Hackathon',
        TRAINING: 'Training',
        GRANT: 'Grant',
        PARTNERSHIP: 'Partnership',
        EVENT: 'Event',
        RESEARCH: 'Research',
        VOLUNTEER: 'Volunteer',
        REMOTE: 'Remote',
        ONSITE: 'On-site',
        HYBRID: 'Hybrid',
        UNKNOWN: 'Not stated',
        HIGH: 'High',
        MEDIUM: 'Medium',
        LOW: 'Low',
        INSUFFICIENT: 'Insufficient data',
        ELIGIBLE: 'Eligible',
        NOT_ELIGIBLE: 'Not eligible',
        NEEDS_VERIFICATION: 'Needs verification',
        SUCCESS: 'Complete',
        PARTIAL: 'Partial',
        FAILED: 'Failed',
        PENDING: 'Pending',
        NEEDS_REVIEW: 'Needs review',
        SAVED: 'Saved',
        INTERESTED: 'Interested',
        APPLIED: 'Applied',
        INTERVIEW: 'Interview',
        ACCEPTED: 'Accepted',
        REJECTED: 'Rejected',
        EXPIRED: 'Expired',
        ACTIVE: 'Active',
        CLOSED: 'Closed',
        MATCHED: 'Matched',
        NOT_MATCHED: 'Not matched',
        HIGH_SCHOOL: 'High school'
    };

    function label(value) {
        if (value === null || value === undefined || value === '') {
            return 'Not stated';
        }
        return LABELS[value] || String(value).replace(/_/g, ' ').toLowerCase().replace(/^\w/, function (c) {
            return c.toUpperCase();
        });
    }

    function escape(value) {
        if (value === null || value === undefined) {
            return '';
        }
        return String(value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function formatDate(value) {
        if (!value) {
            return 'Not stated';
        }
        const date = new Date(value);
        if (Number.isNaN(date.getTime())) {
            return String(value);
        }
        return date.toLocaleDateString(undefined, {day: 'numeric', month: 'short', year: 'numeric'});
    }

    function formatDateTime(value) {
        if (!value) {
            return 'Not stated';
        }
        const date = new Date(value);
        if (Number.isNaN(date.getTime())) {
            return String(value);
        }
        return date.toLocaleString(undefined,
            {day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit'});
    }

    function safeUrl(value) {
        if (!value) {
            return null;
        }
        const trimmed = String(value).trim();
        return /^https?:\/\//i.test(trimmed) ? trimmed : null;
    }

    function deadlineBadge(opportunity) {
        const state = opportunity.deadlineState;
        if (state === 'EXPIRED') {
            return '<span class="badge badge-not-eligible">Deadline passed</span>';
        }
        if (state === 'DUE_SOON') {
            return '<span class="badge badge-verification">Closing soon</span>';
        }
        if (state === 'NO_DEADLINE') {
            return '<span class="badge">Deadline unknown</span>';
        }
        return '<span class="badge badge-eligible">Open</span>';
    }

    function matchBadge(match) {
        if (!match || !match.matchLevel) {
            return '';
        }
        const css = match.matchLevel === 'HIGH' ? 'badge-high'
            : match.matchLevel === 'MEDIUM' ? 'badge-medium'
                : match.matchLevel === 'LOW' ? 'badge-low' : 'badge-insufficient';
        const text = match.score === null || match.score === undefined
            ? 'No score'
            : match.score + '% match';
        return '<span class="badge ' + css + '">' + escape(text) + '</span>';
    }

    function eligibilityBadge(status) {
        if (!status) {
            return '<span class="badge">Eligibility: not assessed</span>';
        }
        const css = status === 'ELIGIBLE' ? 'badge-eligible'
            : status === 'NOT_ELIGIBLE' ? 'badge-not-eligible' : 'badge-verification';
        return '<span class="badge ' + css + '">' + escape(label(status)) + '</span>';
    }

    function sampleBadge(origin) {
        return origin === 'SAMPLE'
            ? '<span class="badge badge-sample" title="This record is for demonstration only">Sample data</span>'
            : '';
    }

    /** A large printed score stamp, used on cards and on the detail page. */
    function scoreStamp(match, size) {
        const extra = size ? ' stamp-' + size : '';
        if (!match || match.score === null || match.score === undefined) {
            return '<div class="stamp-score stamp-empty' + extra + '">'
                + '<b>—</b><small>no score</small></div>';
        }
        const level = (match.matchLevel || 'low').toLowerCase();
        return '<div class="stamp-score stamp-' + level + extra + '" style="--p:' + Number(match.score) + '">'
            + '<b>' + Math.round(Number(match.score)) + '</b><span>%</span>'
            + '<small>' + escape(UI_label(match.matchLevel)) + '</small></div>';
    }

    function UI_label(value) {
        return label(value);
    }

    function factRow(term, value) {
        if (!value) {
            return '';
        }
        return '<div><dt>' + escape(term) + '</dt><dd>' + escape(value) + '</dd></div>';
    }

    function opportunityCard(opportunity, match) {
        const href = '/opportunity.html?id=' + encodeURIComponent(opportunity.id);
        const score = match
            ? scoreStamp(match, 'sm')
            : '<div class="stamp-score stamp-empty stamp-sm"><b>?</b><small>sign in</small></div>';
        const sourceUrl = safeUrl(opportunity.sourceUrl);

        return ''
            + '<article class="opportunity-card">'
            + '<div class="card-head">'
            + '<span class="card-type">' + escape(label(opportunity.opportunityType)) + '</span>'
            + '<span class="card-flags">' + deadlineBadge(opportunity) + sampleBadge(opportunity.dataOrigin) + '</span>'
            + '</div>'
            + '<div class="card-main">'
            + '<h3><a href="' + href + '">' + escape(opportunity.title) + '</a></h3>'
            + '<p class="card-org">' + escape(opportunity.organizationName || 'Organization not stated') + '</p>'
            + '<dl class="card-facts">'
            + factRow('Place', opportunity.location)
            + factRow('Mode', label(opportunity.mode))
            + factRow('Deadline', opportunity.deadline ? formatDate(opportunity.deadline) : 'Not stated')
            + '</dl>'
            + '</div>'
            + '<div class="card-foot">'
            + score
            + '<div class="card-actions">'
            + '<a class="btn btn-sm btn-primary" href="' + href + '">Read record</a>'
            + (sourceUrl
                ? '<a class="btn btn-sm btn-quiet" rel="noopener noreferrer nofollow" target="_blank" href="'
                + escape(sourceUrl) + '">Source</a>'
                : '')
            + '</div>'
            + '</div>'
            + '</article>';
    }

    function loading(target, text) {
        if (target) {
            target.innerHTML = '<div class="loading"><span class="spinner" aria-hidden="true"></span>'
                + '<span>' + escape(text || 'Loading…') + '</span></div>';
        }
    }

    function errorBox(message) {
        return '<div class="notice notice-error" role="alert">' + escape(message) + '</div>';
    }

    function emptyState(message, actionHtml) {
        return '<div class="empty-state"><p>' + escape(message) + '</p>' + (actionHtml || '') + '</div>';
    }

    let toastTimer = null;

    function toast(message, kind) {
        const existing = document.querySelector('.toast');
        if (existing) {
            existing.remove();
        }
        const element = document.createElement('div');
        element.className = 'toast ' + (kind || '');
        element.setAttribute('role', 'status');
        element.textContent = message;
        document.body.appendChild(element);
        clearTimeout(toastTimer);
        toastTimer = setTimeout(function () {
            element.remove();
        }, 4200);
    }

    /* Per-history-entry page state and scroll memory. */
    const STATE_PREFIX = 'os.pageState:';
    const SCROLL_PREFIX = 'os.scroll:';

    function readJson(key) {
        try {
            const raw = window.sessionStorage.getItem(key);
            return raw ? JSON.parse(raw) : null;
        } catch (error) {
            return null;
        }
    }

    function writeJson(key, value) {
        try {
            if (value === null || value === undefined) {
                window.sessionStorage.removeItem(key);
            } else {
                window.sessionStorage.setItem(key, JSON.stringify(value));
            }
        } catch (error) {
            // Storage can be blocked or full. The page still works without it.
        }
    }

    function historyEntryKey() {
        try {
            if (!window.history.state || !window.history.state.osKey) {
                const key = 'os-' + Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 8);
                const next = Object.assign({}, window.history.state || {}, {osKey: key});
                window.history.replaceState(next, '');
            }
            return window.history.state.osKey;
        } catch (error) {
            return 'default';
        }
    }

    function loadPageState() {
        return readJson(STATE_PREFIX + historyEntryKey());
    }

    function savePageState(state) {
        writeJson(STATE_PREFIX + historyEntryKey(), state);
    }

    let scrollMemoryStarted = false;
    let scrollUserMoved = false;
    let scrollWindowOpen = true;
    let scrollSaveLocked = false;

    function restoreScroll(force) {
        if (scrollUserMoved && !force) {
            return;
        }
        const saved = readJson(SCROLL_PREFIX + historyEntryKey());
        if (saved && typeof saved.y === 'number' && saved.y > 0) {
            window.scrollTo(0, saved.y);
        }
    }

    /** Saves the current scroll position for the given history entry key. */
    function rememberScroll(key) {
        writeJson(SCROLL_PREFIX + (key || historyEntryKey()),
            {y: window.scrollY || window.pageYOffset || 0});
    }

    function lockScrollSave(locked) {
        scrollSaveLocked = Boolean(locked);
    }

    function initScrollMemory() {
        if (scrollMemoryStarted) {
            return;
        }
        scrollMemoryStarted = true;
        try {
            if ('scrollRestoration' in window.history) {
                window.history.scrollRestoration = 'manual';
            }
        } catch (error) {
            // Older browsers ignore this setting.
        }

        let saveTimer = null;
        const saveScroll = function () {
            if (scrollSaveLocked) {
                return;
            }
            if (scrollWindowOpen && !scrollUserMoved) {
                return;
            }
            writeJson(SCROLL_PREFIX + historyEntryKey(), {y: window.scrollY || window.pageYOffset || 0});
        };
        window.addEventListener('pagehide', saveScroll);
        window.addEventListener('scroll', function () {
            if (saveTimer) {
                clearTimeout(saveTimer);
            }
            saveTimer = setTimeout(saveScroll, 120);
        }, {passive: true});
        ['wheel', 'touchstart', 'mousedown', 'keydown'].forEach(function (name) {
            window.addEventListener(name, function () {
                scrollUserMoved = true;
                scrollWindowOpen = false;
            }, {passive: true});
        });
        [0, 150, 400, 800, 1500].forEach(function (delay) {
            setTimeout(restoreScroll, delay);
        });
        setTimeout(function () {
            scrollWindowOpen = false;
        }, 1200);
    }

    initScrollMemory();

    /** Marks the header link that matches the current page. */
    function setActiveNav(pathname) {
        const page = pathname === '/' ? '/index.html' : pathname;
        const links = document.querySelectorAll('.site-header .nav a[href]');
        links.forEach(function (link) {
            const href = link.getAttribute('href');
            const isProfileLink = href === '/profile.html' || href === '/organization.html';
            const active = href === page
                || (isProfileLink && (page === '/profile.html' || page === '/organization.html'));
            link.classList.toggle('active', active);
        });
    }

    const NAV_ITEMS = [
        {href: '/index.html', text: 'Home'},
        {href: '/search.html', text: 'Search'},
        {href: '/dashboard.html', text: 'My saved'},
        {href: '/profile.html', text: 'Profile'}
    ];

    async function currentSession() {
        try {
            return await global.Api.get('/api/auth/me');
        } catch (error) {
            if (error.status === 401 || error.status === 403) {
                global.Api.setToken(null);
                return null;
            }
            throw error;
        }
    }

    async function renderHeader(activeHref) {
        const holder = document.getElementById('site-header');
        if (!holder) {
            return null;
        }
        let session = null;
        try {
            session = await currentSession();
        } catch (error) {
            session = null;
        }
        const links = NAV_ITEMS.map(function (item) {
            const active = item.href === activeHref ? ' active' : '';
            if (item.href === '/profile.html' && session && session.accountType === 'ORGANIZATION') {
                return '<a class="' + active.trim() + '" href="/organization.html">Organization</a>';
            }
            return '<a class="' + active.trim() + '" href="' + item.href + '">' + item.text + '</a>';
        }).join('');

        const account = session
            ? '<span class="nav-user">' + escape(session.displayName) + '</span>'
            + '<button class="btn btn-sm btn-quiet" id="sign-out" type="button">Sign out</button>'
            : '<a href="/login.html">Sign in</a><a class="btn btn-sm btn-primary" href="/register.html">Create account</a>';

        holder.innerHTML = '<header class="site-header"><div class="container header-inner">'
            + '<a class="brand" href="/index.html">'
            + '<span class="brand-mark" aria-hidden="true">OS</span>'
            + '<span class="brand-text"><strong>Opportunity Seeker</strong>'
            + '<small>Field ledger · Debre Birhan University</small></span>'
            + '</a>'
            + '<nav class="nav" aria-label="Main navigation">' + links + account + '</nav>'
            + '</div></header>';

        const signOut = document.getElementById('sign-out');
        if (signOut) {
            signOut.addEventListener('click', async function () {
                try {
                    await global.Api.post('/api/auth/logout', {});
                    global.Api.setToken(null);
                    window.location.href = '/index.html';
                } catch (error) {
                    global.Api.setToken(null);
                    window.location.href = '/index.html';
                }
            });
        }
        return session;
    }

    function renderFooter() {
        const holder = document.getElementById('site-footer');
        if (!holder) {
            return;
        }
        holder.innerHTML = '<footer class="site-footer"><div class="container footer-inner">'
            + '<span class="footer-mark">Opportunity Seeker</span>'
            + '<span>Academic project · COSC3053 Advanced Programming</span>'
            + '<span>Compatibility scores are indicators, not acceptance probabilities.</span>'
            + '</div></footer>';
    }

    global.UI = {
        label: label,
        escape: escape,
        formatDate: formatDate,
        formatDateTime: formatDateTime,
        safeUrl: safeUrl,
        deadlineBadge: deadlineBadge,
        matchBadge: matchBadge,
        eligibilityBadge: eligibilityBadge,
        sampleBadge: sampleBadge,
        scoreStamp: scoreStamp,
        opportunityCard: opportunityCard,
        loading: loading,
        errorBox: errorBox,
        emptyState: emptyState,
        toast: toast,
        currentSession: currentSession,
        renderHeader: renderHeader,
        renderFooter: renderFooter,
        loadPageState: loadPageState,
        savePageState: savePageState,
        restoreScroll: restoreScroll,
        rememberScroll: rememberScroll,
        lockScrollSave: lockScrollSave,
        entryKey: historyEntryKey,
        setActiveNav: setActiveNav
    };
})(window);
