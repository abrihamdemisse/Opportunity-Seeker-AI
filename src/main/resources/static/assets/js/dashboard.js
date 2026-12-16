/* Saved opportunities, application status and private notes. */
(function () {
    'use strict';

    const STATUSES = ['SAVED', 'INTERESTED', 'APPLIED', 'INTERVIEW', 'ACCEPTED', 'REJECTED', 'EXPIRED'];

    function el(id) {
        return document.getElementById(id);
    }

    function stats(items) {
        const dueSoon = items.filter(function (item) {
            return item.opportunity.deadlineState === 'DUE_SOON';
        }).length;
        const applied = items.filter(function (item) {
            return ['APPLIED', 'INTERVIEW', 'ACCEPTED'].indexOf(item.applicationStatus) >= 0;
        }).length;
        const cards = [
            {label: 'Saved opportunities', value: items.length},
            {label: 'Closing within 7 days', value: dueSoon},
            {label: 'Applications in progress', value: applied}
        ];
        el('stats').innerHTML = cards.map(function (card) {
            return '<div class="stat-card"><span class="stat-label">' + UI.escape(card.label) + '</span>'
                + '<span class="stat-value">' + card.value + '</span></div>';
        }).join('');
    }

    function noteHtml(saved, note) {
        return '<div class="note" data-note-id="' + note.id + '">'
            + '<time>' + UI.formatDateTime(note.updatedAt) + '</time>'
            + '<div class="note-text">' + UI.escape(note.noteText) + '</div>'
            + '<div class="actions-cell" style="margin-top:0.4rem">'
            + '<button class="btn btn-sm btn-outline" type="button" data-action="edit-note" data-saved="'
            + saved.id + '" data-note="' + note.id + '">Edit</button>'
            + '<button class="btn btn-sm btn-danger" type="button" data-action="delete-note" data-saved="'
            + saved.id + '" data-note="' + note.id + '">Delete</button>'
            + '</div></div>';
    }

    function savedHtml(saved) {
        const opportunity = saved.opportunity;
        const notes = (saved.notes || []).map(function (note) {
            return noteHtml(saved, note);
        }).join('');

        return '<article class="saved-item" data-saved-id="' + saved.id + '">'
            + '<header>'
            + '<div><h3><a href="/opportunity.html?id=' + opportunity.id + '">'
            + UI.escape(opportunity.title) + '</a></h3>'
            + '<div class="card-meta">'
            + '<span>' + UI.escape(opportunity.organizationName || 'Organization not stated') + '</span>'
            + '<span>' + UI.escape(opportunity.location || 'Location not stated') + '</span>'
            + '<span>Deadline: ' + (opportunity.deadline ? UI.escape(UI.formatDate(opportunity.deadline))
                : 'unknown') + '</span>'
            + UI.deadlineBadge(opportunity) + UI.sampleBadge(opportunity.dataOrigin)
            + '</div></div>'
            + '<div class="field" style="min-width:190px">'
            + '<label for="status-' + saved.id + '">Application status</label>'
            + '<select id="status-' + saved.id + '" data-action="status" data-saved="' + saved.id + '">'
            + STATUSES.map(function (status) {
                return '<option value="' + status + '"'
                    + (status === saved.applicationStatus ? ' selected' : '') + '>'
                    + UI.label(status) + '</option>';
            }).join('')
            + '</select></div>'
            + '</header>'
            + '<div class="btn-row" style="margin-top:0.8rem">'
            + '<a class="btn btn-sm btn-primary" href="/opportunity.html?id=' + opportunity.id + '">Open</a>'
            + (UI.safeUrl(opportunity.sourceUrl)
                ? '<a class="btn btn-sm btn-outline" href="' + UI.escape(UI.safeUrl(opportunity.sourceUrl))
                + '" target="_blank" rel="noopener noreferrer nofollow">Source</a>' : '')
            + '<button class="btn btn-sm btn-danger" type="button" data-action="remove" data-saved="'
            + saved.id + '">Remove</button>'
            + '</div>'
            + '<div class="notes">'
            + (notes || '<p class="hint">No private notes yet.</p>')
            + '<form data-action="add-note" data-saved="' + saved.id + '">'
            + '<div class="field"><label class="sr-only" for="note-' + saved.id + '">New note</label>'
            + '<textarea id="note-' + saved.id + '" maxlength="4000" rows="2" '
            + 'placeholder="Private note, e.g. documents to prepare"></textarea></div>'
            + '<div class="btn-row" style="margin-top:0.4rem">'
            + '<button class="btn btn-sm btn-outline" type="submit">Add note</button>'
            + '</div></form>'
            + '</div>'
            + '</article>';
    }

    async function load() {
        const list = el('saved-list');
        UI.loading(list, 'Loading your saved opportunities…');
        try {
            const saved = await Api.get('/api/saved-opportunities');
            stats(saved);
            if (!saved.length) {
                list.innerHTML = UI.emptyState('You have not saved an opportunity yet.',
                    '<a class="btn btn-sm btn-primary" href="/search.html">Discover opportunities</a>',
                    'desk');
                return;
            }
            list.innerHTML = saved.map(savedHtml).join('');
        } catch (error) {
            if (error.status === 401) {
                UI.go('/login.html?next=/dashboard.html', {replace: true});
                return;
            }
            list.innerHTML = UI.errorBox(error.message);
        }
    }

    async function handleChange(event) {
        const target = event.target;
        const action = target.dataset.action;
        if (action !== 'status') {
            return;
        }
        try {
            await Api.patch('/api/saved-opportunities/' + target.dataset.saved,
                {applicationStatus: target.value});
            UI.toast('Status updated.', 'success');
            load();
        } catch (error) {
            UI.toast(error.message, 'error');
        }
    }

    async function handleClick(event) {
        const button = event.target.closest('button[data-action]');
        if (!button) {
            return;
        }
        const action = button.dataset.action;
        const savedId = button.dataset.saved;
        try {
            if (action === 'remove') {
                if (!window.confirm('Remove this opportunity from your saved list?')) {
                    return;
                }
                await Api.delete('/api/saved-opportunities/' + savedId);
                UI.toast('Removed.', 'success');
                load();
            } else if (action === 'delete-note') {
                await Api.delete('/api/saved-opportunities/' + savedId + '/notes/' + button.dataset.note);
                UI.toast('Note deleted.', 'success');
                load();
            } else if (action === 'edit-note') {
                const noteId = button.dataset.note;
                const holder = button.closest('.note').querySelector('.note-text');
                const updated = window.prompt('Edit your private note:', holder.textContent);
                if (updated === null || !updated.trim()) {
                    return;
                }
                await Api.patch('/api/saved-opportunities/' + savedId + '/notes/' + noteId,
                    {noteText: updated.trim()});
                UI.toast('Note updated.', 'success');
                load();
            }
        } catch (error) {
            UI.toast(error.message, 'error');
        }
    }

    async function handleSubmit(event) {
        const form = event.target.closest('form[data-action="add-note"]');
        if (!form) {
            return;
        }
        event.preventDefault();
        const savedId = form.dataset.saved;
        const textarea = form.querySelector('textarea');
        const noteText = textarea.value.trim();
        if (!noteText) {
            UI.toast('Write a note first.', 'error');
            return;
        }
        try {
            await Api.post('/api/saved-opportunities/' + savedId + '/notes', {noteText: noteText});
            textarea.value = '';
            UI.toast('Note added.', 'success');
            load();
        } catch (error) {
            UI.toast(error.message, 'error');
        }
    }

    UI.page('dashboard', async function (root) {
        UI.renderFooter();
        const session = await UI.renderHeader('/dashboard.html');
        if (!session) {
            UI.go('/login.html?next=/dashboard.html', {replace: true});
            return;
        }
        // Listen on this page's main element so cached copies keep their own listeners.
        root.addEventListener('change', handleChange);
        root.addEventListener('click', handleClick);
        root.addEventListener('submit', handleSubmit);
        await load();
    });
})();
