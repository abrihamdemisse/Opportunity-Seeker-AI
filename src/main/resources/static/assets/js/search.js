/* Search page: live search plus browsing stored opportunities. */
(function () {
    'use strict';

    const TYPES = ['INTERNSHIP', 'JOB', 'SCHOLARSHIP', 'FELLOWSHIP', 'COMPETITION', 'HACKATHON',
        'TRAINING', 'GRANT', 'PARTNERSHIP', 'EVENT', 'RESEARCH', 'VOLUNTEER'];
    const ORG_TYPES = ['PARTNERSHIP', 'EVENT', 'GRANT', 'RESEARCH'];
    let currentSession = null;

    let browsePage = 0;
    let browseTotalPages = 1;

    let liveResults = [];
    let livePage = 0;
    let liveSearching = false;
    const LIVE_PAGE_SIZE = 9;

    function isLiveVisible() {
        const section = document.getElementById('live-results-section');
        return Boolean(section && !section.hidden);
    }

    function saveSearchState() {
        if (liveSearching || !document.getElementById('browse-query')) {
            return;
        }
        const meta = document.getElementById('live-results-meta');
        const notices = document.getElementById('live-notices');
        const resultsEl = document.getElementById('live-results');
        const pageInfo = document.getElementById('live-page-info');
        const prev = document.getElementById('live-prev');
        const next = document.getElementById('live-next');
        const pagination = document.getElementById('live-pagination');
        UI.savePageState({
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
            },
            browse: {
                page: browsePage,
                query: document.getElementById('browse-query').value,
                type: document.getElementById('browse-type').value,
                location: document.getElementById('browse-location').value,
                mode: document.getElementById('browse-mode').value,
                deadline: document.getElementById('browse-deadline').value
            }
        });
    }

    function restoreSearchState(state) {
        if (!state) {
            return false;
        }
        const setValue = function (id, value) {
            const input = document.getElementById(id);
            if (input && value !== undefined && value !== null) {
                input.value = value;
            }
        };
        const browse = state.browse || {};
        setValue('browse-query', browse.query);
        setValue('browse-type', browse.type);
        setValue('browse-location', browse.location);
        setValue('browse-mode', browse.mode);
        setValue('browse-deadline', browse.deadline);
        browsePage = Math.max(Number(browse.page) || 0, 0);

        const live = state.live;
        if (!live) {
            return true;
        }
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
        setSearchMode(Boolean(live.visible));
        return true;
    }

    function setSearchMode(active) {
        const browse = document.getElementById('browse-section');
        if (browse) {
            browse.hidden = Boolean(active);
        }
        const liveSection = document.getElementById('live-results-section');
        if (liveSection && !active) {
            // Keep live section visibility managed by search state.
        }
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
        const browseTypeSelect = document.getElementById('browse-type');
        if (typeSelect) {
            typeSelect.insertAdjacentHTML('beforeend', options);
        }
        if (browseTypeSelect) {
            browseTypeSelect.insertAdjacentHTML('beforeend', options);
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
                '<p class="hint">Try broader keywords, or browse the stored opportunities below.</p>');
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
        setSearchMode(true);
        if (section) {
            section.hidden = false;
        }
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
                    return '<div class="notice notice-info">' + UI.escape(notice) + '</div>';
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
                    + 'provider key. You can still browse the stored opportunities below.';
            } else if (error.code === 'SEARCH_PROVIDER_ERROR') {
                message = 'The search service did not respond. Check your connection and try again. '
                    + 'Stored opportunities are still available.';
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
                    '<button class="btn btn-sm btn-outline" type="button" id="retry-search">Try again</button>');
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

    async function loadBrowse() {
        const results = document.getElementById('browse-results');
        const status = document.getElementById('browse-status');
        if (results) {
            UI.loading(results, 'Loading stored opportunities…');
        }
        if (status) {
            status.textContent = 'Loading stored opportunities.';
        }

        const params = new URLSearchParams();
        const query = document.getElementById('browse-query').value.trim();
        const type = document.getElementById('browse-type').value;
        const location = document.getElementById('browse-location').value.trim();
        const mode = document.getElementById('browse-mode').value;
        const deadline = document.getElementById('browse-deadline').value;
        if (query) {
            params.set('query', query);
        }
        if (type) {
            params.set('type', type);
        }
        if (location) {
            params.set('location', location);
        }
        if (mode) {
            params.set('mode', mode);
        }
        if (deadline) {
            params.set('deadlineBefore', deadline);
        }
        params.set('page', String(browsePage));
        params.set('size', '9');

        try {
            const page = await Api.get('/api/opportunities?' + params.toString());
            browseTotalPages = Math.max(page.totalPages, 1);
            const pageInfo = document.getElementById('browse-page-info');
            if (pageInfo) {
                pageInfo.textContent =
                    'Page ' + (page.page + 1) + ' of ' + browseTotalPages + ' · ' + page.totalItems + ' record'
                    + (page.totalItems === 1 ? '' : 's');
            }
            const prev = document.getElementById('browse-prev');
            const next = document.getElementById('browse-next');
            if (prev) {
                prev.disabled = page.page <= 0;
            }
            if (next) {
                next.disabled = page.page + 1 >= browseTotalPages;
            }

            if (!page.items.length) {
                if (results) {
                    results.innerHTML = UI.emptyState('No stored opportunities match these filters.');
                }
                if (status) {
                    status.textContent = 'No stored opportunities match these filters.';
                }
            } else {
                let items = page.items;
                if (isOrganization()) {
                    items = items.filter(function (item) {
                        return item && item.opportunity && ORG_TYPES.indexOf(item.opportunity.opportunityType) !== -1;
                    });
                }
                if (results) {
                    results.innerHTML = items.map(function (item) {
                        return UI.opportunityCard(item.opportunity, item.match);
                    }).join('');
                }
                if (status) {
                    status.textContent = items.length + ' stored opportunities loaded.';
                }
            }
        } catch (error) {
            if (results) {
                results.innerHTML = UI.errorBox(error.message);
            }
            if (status) {
                status.textContent = 'Stored opportunities could not be loaded.';
            }
        }
        saveSearchState();
    }

    // Save filters and results before the router swaps this page out.
    window.addEventListener('os:leave', saveSearchState);

    UI.page('search', async function () {
        UI.renderFooter();
        currentSession = await UI.renderHeader('/search.html');
        fillTypeSelects();

        const restored = restoreSearchState(UI.loadPageState());
        await loadBrowse();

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
        window.addEventListener('pagehide', saveSearchState);

        const searchForm = document.getElementById('search-form');
        if (searchForm) {
            searchForm.addEventListener('submit', runLiveSearch);
        }
        const clearResults = document.getElementById('clear-results');
        if (clearResults) {
            clearResults.addEventListener('click', function () {
                setSearchMode(false);
                const liveSection = document.getElementById('live-results-section');
                if (liveSection) {
                    liveSection.hidden = true;
                }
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
        const browseFilters = document.getElementById('browse-filters');
        if (browseFilters) {
            browseFilters.addEventListener('submit', function (event) {
                event.preventDefault();
                browsePage = 0;
                loadBrowse();
            });
        }
        const browsePrev = document.getElementById('browse-prev');
        if (browsePrev) {
            browsePrev.addEventListener('click', function () {
                if (browsePage > 0) {
                    browsePage -= 1;
                    loadBrowse();
                }
            });
        }
        const browseNext = document.getElementById('browse-next');
        if (browseNext) {
            browseNext.addEventListener('click', function () {
                if (browsePage + 1 < browseTotalPages) {
                    browsePage += 1;
                    loadBrowse();
                }
            });
        }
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