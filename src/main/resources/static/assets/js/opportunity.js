/* Opportunity detail, match explanation and save action. */
(function () {
    'use strict';

    let opportunityId = null;
    let savedId = null;
    let session = null;

    function el(id) {
        return document.getElementById(id);
    }

    function criteriaList(criteria) {
        return '<ul class="criteria">' + criteria.map(function (criterion) {
            const status = criterion.status;
            const mark = status === 'MATCHED' ? '<span class="mark mark-yes">yes</span>'
                : status === 'NOT_MATCHED' ? '<span class="mark mark-no">no</span>'
                    : '<span class="mark mark-unknown">?</span>';
            return '<li>' + mark + '<div class="criteria-body">'
                + '<div class="criteria-head"><span>' + UI.escape(criterion.label) + '</span></div>'
                + '<p>' + UI.escape(criterion.evidence) + '</p></div></li>';
        }).join('') + '</ul>';
    }

    function eligibilityBlock(match) {
        if (!match.eligibilityStatus) {
            return '<p class="hint">' + UI.escape(match.eligibilityMessage || '') + '</p>';
        }
        const reasons = (match.eligibilityReasons || []).map(function (reason) {
            const css = reason.status === 'ELIGIBLE' ? 'badge-eligible'
                : reason.status === 'NOT_ELIGIBLE' ? 'badge-not-eligible' : 'badge-verification';
            return '<li><div class="criteria-head"><span>' + UI.escape(reason.requirement) + '</span>'
                + '<span class="badge ' + css + '">' + UI.escape(UI.label(reason.status)) + '</span></div>'
                + '<p>' + UI.escape(reason.detail) + '</p></li>';
        }).join('');
        return '<div style="margin-top:1rem">'
            + '<div class="criteria-head"><strong>Eligibility</strong>' + UI.eligibilityBadge(match.eligibilityStatus)
            + '</div>'
            + '<p class="hint">' + UI.escape(match.eligibilityMessage) + '</p>'
            + (reasons ? '<ul class="criteria criteria-plain">' + reasons + '</ul>' : '')
            + '</div>';
    }

    function renderMatch(match) {
        const panel = el('match-panel');
        if (!match) {
            panel.innerHTML = UI.alegria('match-prompt', 'alegria-mini')
                + '<p class="hint">Add a profile to see compatibility and eligibility.</p>'
                + '<a class="btn btn-sm btn-primary" href="/profile.html">Complete profile</a>';
            return;
        }
        const winnable = (match.criteria || []).filter(function (criterion) {
            return criterion.status === 'NOT_MATCHED';
        }).length;
        panel.innerHTML = ''
            + '<div class="match-feature">' + UI.scoreStamp(match, 'lg')
            + '<div><p class="match-level">' + UI.escape(match.matchLevelLabel || 'No score') + '</p>'
            + '<p class="hint">' + UI.escape(match.message || '') + '</p></div></div>'
            + eligibilityBlock(match)
            + '<h3 class="ledger-title">Scoring ledger</h3>'
            + '<p class="hint">Each row below counts once. Unknown rows affect the matching by 0.5%.</p>'
            + criteriaList(match.criteria || [])
            + (winnable ? '<p class="hint">' + winnable + ' row(s) can be improved from your profile.'
                + ' <a href="/profile.html">Edit profile</a></p>' : '');
    }

    function renderDetail(detail) {
        const notices = (detail.notices || []).map(function (notice) {
            return '<div class="notice notice-info">' + UI.escape(notice) + '</div>';
        }).join('');

        const requirements = (detail.requirements || []).length
            ? '<ul class="list-plain">' + detail.requirements.map(function (requirement) {
                return '<li>' + UI.escape(requirement.text)
                    + (requirement.mandatory
                        ? ' <span class="badge badge-verification">Mandatory</span>' : '')
                    + '</li>';
            }).join('') + '</ul>'
            : '<p class="hint">The source does not state structured requirements.</p>';

        const skills = (detail.skills || []).length
            ? '<div class="tag-list">' + detail.skills.map(function (skill) {
                return '<span class="chip">' + UI.escape(skill.name)
                    + (skill.requirementLevel === 'PREFERRED' ? ' (preferred)' : '') + '</span>';
            }).join('') + '</div>'
            : '<p class="hint">No skills were extracted.</p>';

        const sources = (detail.sources || []).map(function (source) {
            const url = UI.safeUrl(source.url);
            return '<li>' + (url
                ? '<a href="' + UI.escape(url) + '" target="_blank" rel="noopener noreferrer nofollow">'
                + UI.escape(source.sourceName || source.url) + '</a>'
                : UI.escape(source.sourceName || source.url))
                + ' — retrieved ' + UI.formatDateTime(source.retrievedAt)
                + ' · ' + UI.escape(UI.label(source.extractionStatus)) + '</li>';
        }).join('');

        el('detail-main').innerHTML = ''
            + '<div class="card-meta" style="margin-bottom:0.6rem">'
            + '<span class="badge">' + UI.escape(UI.label(detail.opportunityType)) + '</span>'
            + UI.deadlineBadge(detail)
            + UI.sampleBadge(detail.dataOrigin)
            + '<span class="badge">Extraction: ' + UI.escape(UI.label(detail.extractionStatus)) + '</span>'
            + '</div>'
            + '<h1>' + UI.escape(detail.title) + '</h1>'
            + '<div class="card-meta" style="margin-bottom:1rem">'
            + '<span>' + UI.escape(detail.organizationName || 'Organization not stated') + '</span>'
            + '<span>' + UI.escape(detail.location || 'Location not stated') + '</span>'
            + '<span>' + UI.escape(UI.label(detail.mode)) + '</span>'
            + '<span>Deadline: ' + (detail.deadline ? UI.escape(UI.formatDate(detail.deadline)) : 'unknown') + '</span>'
            + (detail.weeklyHours ? '<span>' + UI.escape(detail.weeklyHours) + ' hours/week</span>' : '')
            + '</div>'
            + notices
            + '<h2 style="margin-top:1.2rem">Description</h2>'
            + '<p>' + UI.escape(detail.description || 'The source does not provide a description.') + '</p>'
            + '<h2 style="margin-top:1.2rem">Requirements</h2>'
            + requirements
            + (detail.eligibilitySummary
                ? '<h2 style="margin-top:1.2rem">Eligibility summary from the source</h2><p>'
                + UI.escape(detail.eligibilitySummary) + '</p>' : '')
            + '<h2 style="margin-top:1.2rem">Skills</h2>'
            + skills
            + '<h2 style="margin-top:1.2rem">Sources</h2>'
            + '<ul class="list-plain">' + (sources || '<li>No source is stored.</li>') + '</ul>';

        const apply = el('apply-link');
        const sourceUrls = (detail.sources || []).map(function (source) {
            return UI.safeUrl(source.url);
        }).filter(Boolean);
        const applicationUrl = UI.safeUrl(detail.applicationUrl) || sourceUrls[0] || null;
        if (applicationUrl) {
            apply.href = applicationUrl;
            apply.hidden = false;
        } else {
            apply.removeAttribute('href');
            apply.hidden = true;
        }
        const saveButton = el('save-button');
        saveButton.disabled = false;
        saveButton.textContent = session ? 'Save opportunity' : 'Sign in to save';
        saveButton.dataset.ready = 'true';
    }

    async function loadSavedState() {
        if (!session) {
            return;
        }
        try {
            const saved = await Api.get('/api/saved-opportunities');
            const match = saved.find(function (item) {
                return item.opportunity.id === opportunityId;
            });
            savedId = match ? match.id : null;
            const button = el('save-button');
            button.textContent = savedId ? 'Remove from saved' : 'Save opportunity';
            button.classList.toggle('btn-danger', Boolean(savedId));
            button.classList.toggle('btn-primary', !savedId);
        } catch (error) {
            // A missing saved list must not block the page.
        }
    }

    async function toggleSave() {
        const button = el('save-button');
        if (!session) {
            UI.go('/login.html?next=' + encodeURIComponent('/opportunity.html?id=' + opportunityId));
            return;
        }
        button.disabled = true;
        try {
            if (savedId) {
                await Api.delete('/api/saved-opportunities/' + savedId);
                savedId = null;
                button.textContent = 'Save opportunity';
                button.classList.remove('btn-danger');
                button.classList.add('btn-primary');
                UI.toast('Removed from your saved list.', 'success');
            } else {
                const created = await Api.post('/api/saved-opportunities', {opportunityId: opportunityId});
                savedId = created.id;
                button.textContent = 'Remove from saved';
                button.classList.remove('btn-primary');
                button.classList.add('btn-danger');
                UI.toast('Saved. Track it from My saved.', 'success');
            }
        } catch (error) {
            UI.toast(error.message, 'error');
        } finally {
            button.disabled = false;
        }
    }

    async function loadMatch() {
        const panel = el('match-panel');
        if (!session) {
            panel.innerHTML = UI.alegria('match-prompt', 'alegria-mini')
                + '<p class="hint">Sign in and complete a profile to see compatibility and '
                + 'eligibility for this opportunity.</p>'
                + '<a class="btn btn-sm btn-outline" href="/login.html?next='
                + encodeURIComponent('/opportunity.html?id=' + opportunityId) + '">Sign in</a>';
            return;
        }
        UI.loading(panel, 'Calculating compatibility…');
        try {
            const match = await Api.post('/api/opportunities/' + opportunityId + '/match', {});
            renderMatch(match);
        } catch (error) {
            panel.innerHTML = UI.errorBox('The match could not be calculated. ' + error.message);
        }
    }

    function bindBackLink() {
        const link = document.querySelector('.back-link a');
        if (!link) {
            return;
        }
        link.addEventListener('click', function (event) {
            if (event.defaultPrevented || event.button !== 0 || event.metaKey
                || event.ctrlKey || event.shiftKey || event.altKey) {
                return;
            }
            event.preventDefault();
            event.stopPropagation();
            // Same as the browser Back button. Fall back to search when there is no history.
            if (window.history.length > 1) {
                window.history.back();
            } else {
                UI.go('/search.html');
            }
        });
    }

    UI.page('opportunity', async function () {
        UI.renderFooter();
        bindBackLink();
        opportunityId = null;
        savedId = null;
        session = await UI.renderHeader('/index.html');
        const params = new URLSearchParams(window.location.search);
        opportunityId = Number(params.get('id'));
        if (!opportunityId || Number.isNaN(opportunityId)) {
            el('detail-main').innerHTML = UI.errorBox('No opportunity was selected.');
            return;
        }

        try {
            const detail = await Api.get('/api/opportunities/' + opportunityId);
            document.title = detail.title + ' — Opportunity Seeker AI';
            renderDetail(detail);
            await loadSavedState();
            await loadMatch();
        } catch (error) {
            el('detail-main').innerHTML = UI.errorBox(
                error.status === 404 ? 'This opportunity does not exist.' : error.message);
            return;
        }

        el('save-button').addEventListener('click', toggleSave);
    });
})();
