/* Individual profile editor. */
(function () {
    'use strict';

    const TYPES = ['INTERNSHIP', 'JOB', 'SCHOLARSHIP', 'FELLOWSHIP', 'COMPETITION', 'HACKATHON',
        'TRAINING', 'GRANT', 'PARTNERSHIP', 'EVENT', 'RESEARCH', 'VOLUNTEER'];

    function el(id) {
        return document.getElementById(id);
    }

    function skillRow(skill) {
        const row = document.createElement('div');
        row.className = 'skill-row';
        row.innerHTML = ''
            + '<div class="field"><label class="sr-only">Skill name</label>'
            + '<input class="skill-name" maxlength="80" placeholder="Skill name" value="'
            + UI.escape(skill ? skill.name : '') + '"></div>'
            + '<div class="field"><label class="sr-only">Proficiency</label>'
            + '<select class="skill-level">'
            + ['', 'BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT'].map(function (level) {
                const selected = skill && skill.proficiencyLevel === level ? ' selected' : '';
                return '<option value="' + level + '"' + selected + '>'
                    + (level ? UI.label(level) : 'Level not stated') + '</option>';
            }).join('')
            + '</select></div>'
            + '<div class="field"><label class="sr-only">Years of experience</label>'
            + '<input class="skill-years" type="number" min="0" max="60" step="0.5" placeholder="Years"'
            + (skill && skill.yearsExperience !== null && skill.yearsExperience !== undefined
                ? ' value="' + UI.escape(skill.yearsExperience) + '"' : '') + '></div>'
            + '<button class="btn btn-sm btn-danger remove-skill" type="button">Remove</button>';
        row.querySelector('.remove-skill').addEventListener('click', function () {
            row.remove();
        });
        return row;
    }

    function addSkill(skill) {
        const container = el('skills-container');
        if (container.children.length >= 50) {
            UI.toast('You can add up to 50 skills.', 'error');
            return;
        }
        container.appendChild(skillRow(skill || null));
    }

    function renderTypes(selected) {
        const grid = el('types-grid');
        grid.innerHTML = TYPES.map(function (type) {
            const checked = selected && selected.indexOf(type) >= 0 ? ' checked' : '';
            return '<label class="checkbox"><input type="checkbox" value="' + type + '"' + checked + '>'
                + UI.label(type) + '</label>';
        }).join('');
    }

    function collectSkills() {
        return Array.from(document.querySelectorAll('#skills-container .skill-row')).map(function (row) {
            const name = row.querySelector('.skill-name').value.trim();
            const level = row.querySelector('.skill-level').value;
            const years = row.querySelector('.skill-years').value;
            if (!name) {
                return null;
            }
            return {
                name: name,
                proficiencyLevel: level || null,
                yearsExperience: years === '' ? null : Number(years)
            };
        }).filter(function (value) {
            return value !== null;
        });
    }

    function collectPayload() {
        const numberOrNull = function (id) {
            const value = el(id).value.trim();
            return value === '' ? null : Number(value);
        };
        return {
            educationLevel: el('educationLevel').value || null,
            fieldOfStudy: el('fieldOfStudy').value.trim() || null,
            institution: el('institution').value.trim() || null,
            graduationYear: numberOrNull('graduationYear'),
            yearsExperience: numberOrNull('yearsExperience'),
            experienceLevel: el('experienceLevel').value || null,
            careerGoals: el('careerGoals').value.trim() || null,
            preferredLocation: el('preferredLocation').value.trim() || null,
            preferredMode: el('preferredMode').value || null,
            availableHoursPerWeek: numberOrNull('availableHoursPerWeek'),
            skills: collectSkills(),
            interests: el('interests').value.split(',').map(function (value) {
                return value.trim();
            }).filter(Boolean),
            preferredTypes: Array.from(document.querySelectorAll('#types-grid input:checked')).map(function (input) {
                return input.value;
            })
        };
    }

    function showCompleteness(profile) {
        el('completeness-meter').querySelector('span').style.width = profile.completeness + '%';
        el('completeness-text').textContent = 'Profile completeness: ' + profile.completeness + '%';
        const panel = el('suggestions-panel');
        if (profile.suggestions && profile.suggestions.length) {
            panel.hidden = false;
            el('suggestions-list').innerHTML = profile.suggestions.map(function (suggestion) {
                return '<li>' + UI.escape(suggestion) + '</li>';
            }).join('');
        } else {
            panel.hidden = true;
        }
    }

    async function load() {
        const notice = el('profile-notice');
        try {
            const profile = await Api.get('/api/profile');
            el('educationLevel').value = profile.educationLevel || '';
            el('fieldOfStudy').value = profile.fieldOfStudy || '';
            el('institution').value = profile.institution || '';
            el('graduationYear').value = profile.graduationYear || '';
            el('yearsExperience').value = profile.yearsExperience === null ? '' : profile.yearsExperience;
            el('experienceLevel').value = profile.experienceLevel || '';
            el('careerGoals').value = profile.careerGoals || '';
            el('preferredLocation').value = profile.preferredLocation || '';
            el('preferredMode').value = profile.preferredMode || '';
            el('availableHoursPerWeek').value = profile.availableHoursPerWeek === null
                ? '' : profile.availableHoursPerWeek;
            el('interests').value = (profile.interests || []).join(', ');
            el('skills-container').innerHTML = '';
            (profile.skills || []).forEach(addSkill);
            if (!profile.skills || !profile.skills.length) {
                addSkill();
            }
            renderTypes(profile.preferredTypes || []);
            showCompleteness(profile);
        } catch (error) {
            if (error.status === 401) {
                UI.go('/login.html?next=/profile.html', {replace: true});
                return;
            }
            if (error.status === 403) {
                UI.go('/organization.html', {replace: true});
                return;
            }
            notice.innerHTML = UI.errorBox(error.message);
        }
    }

    async function save(event) {
        event.preventDefault();
        const button = el('save-profile');
        const notice = el('profile-notice');
        notice.innerHTML = '';
        button.disabled = true;
        button.textContent = 'Saving…';
        try {
            const profile = await Api.put('/api/profile', collectPayload());
            notice.innerHTML = '<div class="notice notice-info">Profile saved.</div>';
            UI.toast('Profile saved.', 'success');
            showCompleteness(profile);
        } catch (error) {
            if (error.fieldErrors) {
                notice.innerHTML = UI.errorBox(Object.values(error.fieldErrors).join(' '));
            } else {
                notice.innerHTML = UI.errorBox(error.message);
            }
        } finally {
            button.disabled = false;
            button.textContent = 'Save profile';
        }
    }

    UI.page('profile', async function () {
        UI.renderFooter();
        const session = await UI.renderHeader('/profile.html');
        if (!session) {
            UI.go('/login.html?next=/profile.html', {replace: true});
            return;
        }
        if (session.accountType === 'ORGANIZATION') {
            UI.go('/organization.html', {replace: true});
            return;
        }
        el('add-skill').addEventListener('click', function () {
            addSkill();
        });
        el('profile-form').addEventListener('submit', save);
        await load();
    });
})();
