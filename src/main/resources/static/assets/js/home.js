/* Home page: slogan, search entry point and recently viewed. */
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