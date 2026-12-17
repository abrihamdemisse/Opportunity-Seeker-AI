/* Search page: live search. */
(function () {
    'use strict';

    const TYPES = ['INTERNSHIP', 'JOB', 'SCHOLARSHIP', 'FELLOWSHIP', 'COMPETITION', 'HACKATHON',
        'TRAINING', 'GRANT', 'PARTNERSHIP', 'EVENT', 'RESEARCH', 'VOLUNTEER'];
    const ORG_TYPES = ['PARTNERSHIP', 'EVENT', 'GRANT', 'RESEARCH'];
    let currentSession = null;

    let liveResults = [];
    let livePage = 0;
    let liveSearching = false;
    const LIVE_PAGE_SIZE = 9;

    function isLiveVisible() {
        const section = document.getElementById('live-results-section');
        return Boolean(section && !section.hidden);
    }

    function syncSearchIntro() {
        const intro = document.getElementById('search-intro');
        if (intro) {
            intro.hidden = isLiveVisible();
        }
    }

    // The last search is kept across history entries so the Back link on a
    // record can return to the search the user came from.
    const LAST_SEARCH_KEY = 'os.lastSearchState';

    function readLastSearch() {
        try {
            const raw = window.sessionStorage.getItem(LAST_SEARCH_KEY);
            return raw ? JSON.parse(raw) : null;
        } catch (error) {
            return null;
        }
    }

    function writeLastSearch(state) {
        try {
            window.sessionStorage.setItem(LAST_SEARCH_KEY, JSON.stringify(state));
        } catch (error) {
            // Storage can be blocked or full. The page still works without it.
        }
    }

    function saveSearchState() {
        if (liveSearching || !document.getElementById('search-form')) {
            return;
        }
        const meta = document.getElementById('live-results-meta');
        const notices = document.getElementById('live-notices');
        const resultsEl = document.getElementById('live-results');
        const pageInfo = document.getElementById('live-page-info');
        const prev = document.getElementById('live-prev');
        const next = document.getElementById('live-next');
        const pagination = document.getElementById('live-pagination');
        const state = {
            scrollY: window.scrollY || window.pageYOffset || 0,
            live: {
                visible: isLiveVisible(),
                query: document.getElementById('query').value,
                type: document.getElementById('type').value,
                location: document.getElementById('location').value,
                mode: document.getElementById('mode').value,
                results: liveResults,
                page: livePage,
                resultsHtml: resultsEl ? resultsEl.innerHTML : '',
                meta: meta ? meta.textContent : '',
                noticesHtml: notices ? notices.innerHTML : '',
                pageInfo: pageInfo ? pageInfo.textContent : '',
                prevDisabled: prev ? prev.disabled : true,
                nextDisabled: next ? next.disabled : true,
                paginationHidden: pagination ? pagination.hidden : true
            }
        };
        UI.savePageState(state);
        writeLastSearch(state);
    }

    function restoreSearchState(state) {
        if (!state || !state.live) {
            return false;
        }
        const live = state.live;
        const setValue = function (id, value) {
            const input = document.getElementById(id);
            if (input && value !== undefined && value !== null) {
                input.value = value;
            }
        };
        setValue('query', live.query);
        setValue('type', live.type);
        setValue('location', live.location);
        setValue('mode', live.mode);
        liveResults = Array.isArray(live.results) ? live.results : [];
        livePage = Math.max(Number(live.page) || 0, 0);
        const section = document.getElementById('live-results-section');
        const resultsEl = document.getElementById('live-results');
        const meta = document.getElementById('live-results-meta');
        const notices = document.getElementById('live-notices');
        const pageInfo = document.getElementById('live-page-info');
        const prev = document.getElementById('live-prev');
        const next = document.getElementById('live-next');
        const pagination = document.getElementById('live-pagination');
        if (resultsEl) {
            resultsEl.innerHTML = live.resultsHtml || '';
        }
        if (meta) {
            meta.textContent = live.meta || '';
        }
        if (notices) {
            notices.innerHTML = live.noticesHtml || '';
        }
        if (pageInfo) {
            pageInfo.textContent = live.pageInfo || 'Page 1';
        }
        if (prev) {
            prev.disabled = live.prevDisabled !== false;
        }
        if (next) {
            next.disabled = live.nextDisabled !== false;
        }
        if (pagination) {
            pagination.hidden = live.paginationHidden !== false;
        }
        if (section) {
            section.hidden = !live.visible;
        }
        syncSearchIntro();
        return true;
    }

    function isOrganization() {
        return Boolean(currentSession && currentSession.accountType === 'ORGANIZATION');
    }

    function fillTypeSelects() {
        const types = isOrganization() ? ORG_TYPES : TYPES;
        const options = types.map(function (type) {
            return '<option value="' + type + '">' + UI.label(type) + '</option>';
        }).join('');
        const typeSelect = document.getElementById('type');
        if (typeSelect) {
            typeSelect.insertAdjacentHTML('beforeend', options);
        }
    }

    function readSearchFilters() {
        return {
            type: document.getElementById('type').value || null,
            location: document.getElementById('location').value.trim() || null,
            mode: document.getElementById('mode').value || null
        };
    }

    function renderLivePage() {
        const results = document.getElementById('live-results');
        const pagination = document.getElementById('live-pagination');
        if (!results) {
            return;
        }
        const totalPages = Math.max(Math.ceil(liveResults.length / LIVE_PAGE_SIZE), 1);
        if (livePage >= totalPages) {
            livePage = totalPages - 1;
        }
        if (livePage < 0) {
            livePage = 0;
        }
        const start = livePage * LIVE_PAGE_SIZE;
        const slice = liveResults.slice(start, start + LIVE_PAGE_SIZE);

        if (!liveResults.length) {
            results.innerHTML = UI.emptyState('No live results were found for this query.',
                '<p class="hint">Try broader keywords.</p>', 'discover');
            if (pagination) {
                pagination.hidden = true;
            }
            return;
        }
        results.innerHTML = slice.map(function (item) {
            return UI.opportunityCard(item.opportunity, item.match);
        }).join('');
        const pageInfo = document.getElementById('live-page-info');
        if (pageInfo) {
            pageInfo.textContent =
                'Page ' + (livePage + 1) + ' of ' + totalPages + ' · ' + liveResults.length + ' result'
                + (liveResults.length === 1 ? '' : 's');
        }
        const prev = document.getElementById('live-prev');
        const next = document.getElementById('live-next');
        if (prev) {
            prev.disabled = livePage <= 0;
        }
        if (next) {
            next.disabled = livePage + 1 >= totalPages;
        }
        if (pagination) {
            pagination.hidden = totalPages <= 1;
        }
    }

    async function runLiveSearch(event) {
        if (event) {
            event.preventDefault();
        }
        const queryInput = document.getElementById('query');
        const errorSlot = document.getElementById('query-error');
        const notices = document.getElementById('live-notices');
        const section = document.getElementById('live-results-section');
        const meta = document.getElementById('live-results-meta');
        const submit = document.getElementById('search-submit');
        const query = queryInput.value.trim();

        if (errorSlot) {
            errorSlot.textContent = '';
        }
        if (!query) {
            if (errorSlot) {
                errorSlot.textContent = 'Enter a search query.';
            }
            if (queryInput) {
                queryInput.focus();
            }
            return;
        }

        const filters = readSearchFilters();
        if (section) {
            section.hidden = false;
        }
        syncSearchIntro();
        if (meta) {
            meta.textContent = 'Searching for “' + query + '”…';
        }
        if (notices) {
            notices.innerHTML = '';
        }
        UI.loading(document.getElementById('live-results'), 'Searching the web and reading each page. This can take a few seconds.');
        const pagination = document.getElementById('live-pagination');
        if (pagination) {
            pagination.hidden = true;
        }
        if (submit) {
            submit.disabled = true;
            submit.textContent = 'Searching…';
        }
        liveSearching = true;

        try {
            const response = await Api.post('/api/search', {
                query: query,
                type: filters.type,
                location: filters.location,
                mode: filters.mode,
                page: 0,
                size: 50
            });
            liveResults = response.results || [];
            if (isOrganization()) {
                liveResults = liveResults.filter(function (item) {
                    return item && item.opportunity && ORG_TYPES.indexOf(item.opportunity.opportunityType) !== -1;
                });
            }
            livePage = 0;
            if (meta) {
                meta.textContent = liveResults.length + ' result' + (liveResults.length === 1 ? '' : 's')
                    + ' from ' + response.provider + ' for “' + response.query + '”';
            }
            if (notices) {
                notices.innerHTML = (response.notices || []).map(function (notice) {
                    return '<div class=\"notice notice-info\">' + UI.escape(notice) + '</div>';
                }).join('');
            }
            renderLivePage();
            if (section) {
                section.scrollIntoView({behavior: 'smooth', block: 'start'});
            }
        } catch (error) {
            liveResults = [];
            let message = error.message;
            if (error.code === 'SEARCH_PROVIDER_NOT_CONFIGURED') {
                message = 'Live search is not set up on this server yet. An administrator must add a search '
                    + 'provider key.';
            } else if (error.code === 'SEARCH_PROVIDER_ERROR') {
                message = 'The search service did not respond. Check your connection and try again.';
            }
            if (meta) {
                meta.textContent = '';
            }
            if (notices) {
                notices.innerHTML = UI.errorBox(message);
            }
            const resultsEl = document.getElementById('live-results');
            if (resultsEl) {
                resultsEl.innerHTML = UI.emptyState('No live results to show.',
                    '<button class="btn btn-sm btn-outline" type="button" id="retry-search">Try again</button>',
                    'discover');
            }
            const retry = document.getElementById('retry-search');
            if (retry) {
                retry.addEventListener('click', function () {
                    const form = document.getElementById('search-form');
                    if (form) {
                        form.requestSubmit();
                    }
                });
            }
            if (pagination) {
                pagination.hidden = true;
            }
        } finally {
            if (submit) {
                submit.disabled = false;
                submit.textContent = 'Search live';
            }
            liveSearching = false;
            saveSearchState();
        }
    }

    window.addEventListener('os:leave', saveSearchState);
    window.addEventListener('pagehide', saveSearchState);

    UI.page('search', async function () {
        UI.renderFooter();
        currentSession = await UI.renderHeader('/search.html');
        fillTypeSelects();

        let restoredState = UI.loadPageState();
        let restored = restoreSearchState(restoredState);
        if (!restored) {
            restoredState = readLastSearch();
            restored = restoreSearchState(restoredState);
        }
        const savedScrollY = restored && restoredState && Number(restoredState.scrollY) > 0
            ? Number(restoredState.scrollY) : 0;
        const params = new URLSearchParams(window.location.search);
        if (!restored && params.get('query')) {
            const queryInput = document.getElementById('query');
            if (queryInput) {
                queryInput.value = params.get('query');
            }
            const typeSelect = document.getElementById('type');
            if (typeSelect && params.get('type')) {
                typeSelect.value = params.get('type');
            }
            const locationInput = document.getElementById('location');
            if (locationInput && params.get('location')) {
                locationInput.value = params.get('location');
            }
            const modeSelect = document.getElementById('mode');
            if (modeSelect && params.get('mode')) {
                modeSelect.value = params.get('mode');
            }
            await runLiveSearch();
        }
        UI.restoreScroll();
        if (savedScrollY > 0) {
            // Scroll after the router finishes its own reset so the user is back
            // at the same spot in the results list.
            [80, 180, 400].forEach(function (delay) {
                setTimeout(function () {
                    window.scrollTo(0, savedScrollY);
                }, delay);
            });
        }

        const searchForm = document.getElementById('search-form');
        if (searchForm) {
            searchForm.addEventListener('submit', runLiveSearch);
        }
        const clearResults = document.getElementById('clear-results');
        if (clearResults) {
            clearResults.addEventListener('click', function () {
                const liveSection = document.getElementById('live-results-section');
                if (liveSection) {
                    liveSection.hidden = true;
                }
                syncSearchIntro();
                const liveResultsEl = document.getElementById('live-results');
                if (liveResultsEl) {
                    liveResultsEl.innerHTML = '';
                }
                const liveNotices = document.getElementById('live-notices');
                if (liveNotices) {
                    liveNotices.innerHTML = '';
                }
                const livePagination = document.getElementById('live-pagination');
                if (livePagination) {
                    livePagination.hidden = true;
                }
                liveResults = [];
                saveSearchState();
            });
        }
        const searchIntro = document.getElementById('search-intro');
        if (searchIntro) {
            searchIntro.addEventListener('click', function (event) {
                const chip = event.target.closest('.prompt-chip[data-query]');
                if (!chip) {
                    return;
                }
                const queryInput = document.getElementById('query');
                const form = document.getElementById('search-form');
                if (queryInput && form) {
                    queryInput.value = chip.getAttribute('data-query') || '';
                    form.requestSubmit();
                }
            });
        }
        syncSearchIntro();
        const livePrev = document.getElementById('live-prev');
        if (livePrev) {
            livePrev.addEventListener('click', function () {
                if (livePage > 0) {
                    livePage -= 1;
                    renderLivePage();
                    saveSearchState();
                }
            });
        }
        const liveNext = document.getElementById('live-next');
        if (liveNext) {
            liveNext.addEventListener('click', function () {
                const totalPages = Math.max(Math.ceil(liveResults.length / LIVE_PAGE_SIZE), 1);
                if (livePage + 1 < totalPages) {
                    livePage += 1;
                    renderLivePage();
                    saveSearchState();
                }
            });
        }
    });
})();