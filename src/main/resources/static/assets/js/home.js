/* Home page: slogan, search entry point, recently viewed and personalized grid. */
(function () {
    'use strict';

    const TYPES = ['INTERNSHIP', 'JOB', 'SCHOLARSHIP', 'FELLOWSHIP', 'COMPETITION', 'HACKATHON',
        'TRAINING', 'GRANT', 'PARTNERSHIP', 'EVENT', 'RESEARCH', 'VOLUNTEER'];
    const ORG_TYPES = ['PARTNERSHIP', 'EVENT', 'GRANT', 'RESEARCH'];

    function isOrganization(session) {
        return Boolean(session && session.accountType === 'ORGANIZATION');
    }

    function fillTypeSelect(session) {
        const select = document.getElementById('type');
        if (!select) {
            return;
        }
        const types = isOrganization(session) ? ORG_TYPES : TYPES;
        const options = types.map(function (type) {
            return '<option value="' + type + '">' + UI.label(type) + '</option>';
        }).join('');
        select.insertAdjacentHTML('beforeend', options);
    }

    async function renderRecentlyViewed(session) {
        const section = document.getElementById('recently-viewed-section');
        const container = document.getElementById('recently-viewed');
        const clearBtn = document.getElementById('recently-viewed-clear');
        if (!section || !container) {
            return;
        }
        if (!session) {
            section.hidden = true;
            return;
        }
        let list = [];
        try {
            list = await Api.get('/api/recently-viewed');
        } catch (error) {
            list = [];
        }
        if (!Array.isArray(list)) {
            list = [];
        }
        list = list.filter(function (item) {
            return item && item.opportunityType !== 'OTHER';
        });
        if (!list.length) {
            section.hidden = true;
            return;
        }
        section.hidden = false;
        if (clearBtn) {
            clearBtn.hidden = false;
        }
        container.innerHTML = list.map(function (item) {
            return UI.opportunityCard(item, null);
        }).join('');
    }

    async function clearRecentlyViewed() {
        const button = document.getElementById('recently-viewed-clear');
        if (!button || button.disabled) {
            return;
        }
        button.disabled = true;
        try {
            await Api.delete('/api/recently-viewed');
            const section = document.getElementById('recently-viewed-section');
            if (section) {
                section.hidden = true;
            }
            UI.toast('Recently viewed history cleared.');
        } catch (error) {
            UI.toast(error.message, 'error');
        } finally {
            button.disabled = false;
        }
    }

    function renderForYou(data, showAdded) {
        const results = document.getElementById('for-you-results');
        const meta = document.getElementById('for-you-meta');
        const notices = document.getElementById('for-you-notices');
        if (!results) {
            return;
        }
        const items = data.results || [];
        if (meta) {
            let text = items.length + ' opportunit' + (items.length === 1 ? 'y' : 'ies') + ' for today';
            if (data.cached) {
                text += ' · saved for today';
            } else if (showAdded) {
                text += ' · ' + (data.addedCount || 0) + ' new';
            } else {
                text += ' · fresh today';
            }
            meta.textContent = text;
        }
        if (notices) {
            notices.innerHTML = (data.notices || []).map(function (notice) {
                return '<div class="notice notice-info">' + UI.escape(notice) + '</div>';
            }).join('');
        }
        if (!items.length) {
            results.innerHTML = UI.emptyState('No opportunities matched your profile yet.',
                '<p class="hint">Complete your profile to improve matches, then use Refresh today.</p>');
        } else {
            results.innerHTML = items.map(function (item) {
                return UI.opportunityCard(item.opportunity, item.match);
            }).join('');
        }
    }

    async function loadForYou(session) {
        const results = document.getElementById('for-you-results');
        const meta = document.getElementById('for-you-meta');
        const notices = document.getElementById('for-you-notices');
        const refreshBtn = document.getElementById('for-you-refresh');
        if (!results) {
            return;
        }
        const canUseDaily = Boolean(session && session.accountType !== 'ORGANIZATION');
        if (refreshBtn) {
            refreshBtn.hidden = !canUseDaily;
        }
        UI.loading(results, 'Loading opportunities for you…');
        if (meta) {
            meta.textContent = '';
        }
        if (notices) {
            notices.innerHTML = '';
        }

        if (canUseDaily) {
            try {
                const data = await Api.get('/api/for-you');
                renderForYou(data, false);
                return;
            } catch (error) {
                if (notices && error.code && error.code !== 'SEARCH_PROVIDER_NOT_CONFIGURED') {
                    notices.innerHTML = UI.errorBox('Personalized search could not load. Showing stored opportunities.');
                }
            }
        }

        try {
            const page = await Api.get('/api/opportunities?page=0&size=12');
            let items = page.items || [];
            if (isOrganization(session)) {
                items = items.filter(function (item) {
                    return item && item.opportunity && ORG_TYPES.indexOf(item.opportunity.opportunityType) !== -1;
                });
            }
            if (meta) {
                meta.textContent = items.length + ' stored opportunit' + (items.length === 1 ? 'y' : 'ies');
            }
            if (!items.length) {
                results.innerHTML = UI.emptyState('No stored opportunities are available yet.');
            } else {
                results.innerHTML = items.map(function (item) {
                    return UI.opportunityCard(item.opportunity, item.match);
                }).join('');
            }
        } catch (error) {
            results.innerHTML = UI.errorBox(error.message);
        }
    }

    async function refreshForYou() {
        const refreshBtn = document.getElementById('for-you-refresh');
        const results = document.getElementById('for-you-results');
        const notices = document.getElementById('for-you-notices');
        if (!refreshBtn || refreshBtn.disabled) {
            return;
        }
        const originalText = refreshBtn.textContent;
        refreshBtn.disabled = true;
        refreshBtn.textContent = 'Refreshing…';
        UI.loading(results, 'Searching for new opportunities today…');
        if (notices) {
            notices.innerHTML = '';
        }
        try {
            const data = await Api.post('/api/for-you/refresh', {});
            renderForYou(data, true);
            if (!data.addedCount) {
                UI.toast('No new opportunities were found today.');
            }
        } catch (error) {
            try {
                const saved = await Api.get('/api/for-you');
                renderForYou(saved, false);
            } catch (ignored) {
                results.innerHTML = UI.emptyState('Today\'s list could not be loaded.');
            }
            if (notices) {
                notices.innerHTML = UI.errorBox(error.message || 'Could not refresh opportunities today.');
            }
        } finally {
            refreshBtn.disabled = false;
            refreshBtn.textContent = originalText;
        }
    }

    UI.page('home', async function () {
        UI.renderFooter();
        const session = await UI.renderHeader('/index.html');
        fillTypeSelect(session);
        const clearRecentBtn = document.getElementById('recently-viewed-clear');
        if (clearRecentBtn) {
            clearRecentBtn.hidden = true;
            clearRecentBtn.addEventListener('click', clearRecentlyViewed);
        }
        await renderRecentlyViewed(session);
        const refreshBtn = document.getElementById('for-you-refresh');
        if (refreshBtn) {
            refreshBtn.addEventListener('click', refreshForYou);
        }
        await loadForYou(session);

        document.getElementById('search-form').addEventListener('submit', function (event) {
            event.preventDefault();
            const query = document.getElementById('query').value.trim();
            if (!query) {
                document.getElementById('query-error').textContent = 'Enter a search query.';
                document.getElementById('query').focus();
                return;
            }
            document.getElementById('query-error').textContent = '';
            const params = new URLSearchParams();
            params.set('query', query);
            const type = document.getElementById('type').value;
            const location = document.getElementById('location').value.trim();
            const mode = document.getElementById('mode').value;
            if (type) {
                params.set('type', type);
            }
            if (location) {
                params.set('location', location);
            }
            if (mode) {
                params.set('mode', mode);
            }
            UI.go('/search.html?' + params.toString());
        });
    });
})();