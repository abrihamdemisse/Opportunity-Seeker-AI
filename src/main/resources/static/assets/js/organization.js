/* Organization profile editor. */
(function () {
    'use strict';

    const TYPES = ['PARTNERSHIP', 'EVENT', 'GRANT', 'RESEARCH'];

    function el(id) {
        return document.getElementById(id);
    }

    function renderTypes(selected) {
        el('org-types-grid').innerHTML = TYPES.map(function (type) {
            const checked = selected && selected.indexOf(type) >= 0 ? ' checked' : '';
            return '<label class="checkbox"><input type="checkbox" value="' + type + '"' + checked + '>'
                + UI.label(type) + '</label>';
        }).join('');
    }

    async function load() {
        const notice = el('org-notice');
        try {
            const profile = await Api.get('/api/organization-profile');
            if (!profile) {
                renderTypes([]);
                return;
            }
            el('organizationName').value = profile.organizationName || '';
            el('sector').value = profile.sector || '';
            el('website').value = profile.website || '';
            el('location').value = profile.location || '';
            el('description').value = profile.description || '';
            el('goals').value = profile.goals || '';
            el('needs').value = profile.needs || '';
            el('capabilities').value = (profile.capabilities || []).join('\n');
            el('areasOfInterest').value = (profile.areasOfInterest || []).join('\n');
            renderTypes(profile.preferredCategories || []);
        } catch (error) {
            if (error.status === 401) {
                UI.go('/login.html?next=/organization.html', {replace: true});
                return;
            }
            if (error.status === 403) {
                UI.go('/profile.html', {replace: true});
                return;
            }
            notice.innerHTML = UI.errorBox(error.message);
        }
    }

    async function save(event) {
        event.preventDefault();
        const button = el('save-org');
        const notice = el('org-notice');
        notice.innerHTML = '';
        el('organizationName-error').textContent = '';

        const payload = {
            organizationName: el('organizationName').value.trim(),
            sector: el('sector').value.trim() || null,
            website: el('website').value.trim() || null,
            location: el('location').value.trim() || null,
            description: el('description').value.trim() || null,
            goals: el('goals').value.trim() || null,
            needs: el('needs').value.trim() || null,
            capabilities: el('capabilities').value.split('\n').map(function (value) {
                return value.trim();
            }).filter(Boolean),
            areasOfInterest: el('areasOfInterest').value.split('\n').map(function (value) {
                return value.trim();
            }).filter(Boolean),
            preferredCategories: Array.from(document.querySelectorAll('#org-types-grid input:checked'))
                .map(function (input) {
                    return input.value;
                })
        };

        if (!payload.organizationName) {
            el('organizationName-error').textContent = 'Organization name is required.';
            return;
        }

        button.disabled = true;
        button.textContent = 'Saving…';
        try {
            await Api.put('/api/organization-profile', payload);
            notice.innerHTML = '<div class="notice notice-info">Organization profile saved.</div>';
            UI.toast('Organization profile saved.', 'success');
        } catch (error) {
            if (error.fieldErrors) {
                notice.innerHTML = UI.errorBox(Object.values(error.fieldErrors).join(' '));
            } else {
                notice.innerHTML = UI.errorBox(error.message);
            }
        } finally {
            button.disabled = false;
            button.textContent = 'Save organization profile';
        }
    }

    UI.page('organization', async function () {
        UI.renderFooter();
        const session = await UI.renderHeader('/profile.html');
        if (!session) {
            UI.go('/login.html?next=/organization.html', {replace: true});
            return;
        }
        if (session.accountType !== 'ORGANIZATION') {
            UI.go('/profile.html', {replace: true});
            return;
        }
        renderTypes([]);
        el('org-form').addEventListener('submit', save);
        await load();
    });
})();
