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

    function emptyState(message, actionHtml, alegriaKey) {
        const art = alegriaKey ? '<div class="alegria-empty">' + alegria(alegriaKey) + '</div>' : '';
        return '<div class="empty-state">' + art + '<p>' + escape(message) + '</p>' + (actionHtml || '') + '</div>';
    }

    const ALEGRIA_ARTS = {
        hero: '<svg class="alegria-svg" viewBox="0 0 440 320" fill="none" xmlns="http://www.w3.org/2000/svg" role="img" aria-hidden="true">'
            + '<path d="M58 244C22 190 42 94 126 66C204 40 264 92 330 76C394 60 426 124 402 198C378 272 288 292 206 286C128 280 94 298 58 244Z" fill="var(--svg-backdrop)"/>'
            + '<ellipse cx="222" cy="276" rx="142" ry="12" fill="var(--svg-ground)"/>'
            + '<path class="alegria-float-slow" d="M74 260C66 226 52 196 34 176C54 178 72 194 82 216C78 190 84 166 96 150C98 176 96 212 92 260Z" fill="#21443A"/>'
            + '<path class="alegria-float-slow" d="M366 266C366 232 378 198 400 178C380 182 364 198 356 222C358 196 352 172 340 156C338 184 342 220 348 266Z" fill="#4B8572"/>'
            + '<g class="alegria-float">'
            + '<rect x="256" y="42" width="128" height="82" rx="10" fill="var(--svg-card)" stroke="var(--svg-stroke)" stroke-width="2.5"/>'
            + '<rect x="270" y="56" width="54" height="14" rx="7" fill="#2C6B3F"/>'
            + '<circle cx="364" cy="63" r="10" fill="#B23A25"/>'
            + '<rect x="270" y="80" width="96" height="8" rx="4" fill="var(--svg-stroke)" opacity="0.85"/>'
            + '<rect x="270" y="96" width="72" height="7" rx="3.5" fill="var(--muted)" opacity="0.65"/>'
            + '</g>'
            + '<g class="alegria-float-slow">'
            + '<rect x="52" y="66" width="94" height="58" rx="9" fill="#35507E" stroke="var(--svg-stroke)" stroke-width="2"/>'
            + '<rect x="66" y="82" width="44" height="7" rx="3.5" fill="#FFFDF6"/>'
            + '<rect x="66" y="96" width="64" height="6" rx="3" fill="#B7CBEB"/>'
            + '</g>'
            + '<path d="M188 186C174 218 158 248 136 270L154 274C178 248 198 220 212 192Z" fill="#21443A"/>'
            + '<path d="M214 186C232 216 250 246 276 268L260 274C234 252 210 222 196 192Z" fill="#18332B"/>'
            + '<path d="M134 268C124 270 116 275 118 279H156V270Z" fill="#D89428"/>'
            + '<path d="M258 270L292 273C296 274 297 279 291 279H256Z" fill="#D89428"/>'
            + '<path d="M174 114C176 96 218 94 228 116C236 134 230 172 222 190L174 190C166 168 172 134 174 114Z" fill="#B23A25"/>'
            + '<path d="M218 114C244 104 276 94 298 84C304 82 308 89 302 94C280 110 250 124 224 134Z" fill="#B23A25"/>'
            + '<circle cx="304" cy="86" r="7.5" fill="#B86442"/>'
            + '<path d="M176 116C150 126 126 140 116 156C112 162 120 168 126 162C140 148 162 136 184 130Z" fill="#9E2F1C"/>'
            + '<circle cx="118" cy="160" r="7.5" fill="#B86442"/>'
            + '<g transform="translate(86 134) rotate(-18)">'
            + '<circle cx="24" cy="24" r="19" fill="var(--svg-card)" fill-opacity="0.82" stroke="var(--svg-stroke)" stroke-width="3"/>'
            + '<circle cx="24" cy="24" r="12" stroke="#D89428" stroke-width="2.5"/>'
            + '<rect x="21" y="42" width="6" height="22" rx="3" fill="var(--svg-stroke)"/>'
            + '</g>'
            + '<circle cx="198" cy="82" r="15" fill="#B86442"/>'
            + '<path d="M184 78C184 64 202 58 214 66C220 71 218 82 212 85C208 77 194 74 184 78Z" fill="#1C1813"/>'
            + '<circle cx="188" cy="64" r="7" fill="#1C1813"/>'
            + '<path class="alegria-sparkle" d="M226 42L230 52L240 56L230 60L226 70L222 60L212 56L222 52Z" fill="#D89428"/>'
            + '<path class="alegria-sparkle" d="M388 134L391 141L398 144L391 147L388 154L385 147L378 144L385 141Z" fill="#B23A25"/>'
            + '<path class="alegria-float" d="M148 56L172 46L160 68L156 59Z" fill="#D89428"/>'
            + '</svg>',

        discover: '<svg class="alegria-svg" viewBox="0 0 380 250" fill="none" xmlns="http://www.w3.org/2000/svg" role="img" aria-hidden="true">'
            + '<path d="M44 196C18 144 48 64 128 46C208 28 312 42 338 112C364 182 304 226 202 224C112 222 70 248 44 196Z" fill="var(--svg-backdrop)"/>'
            + '<ellipse cx="190" cy="218" rx="126" ry="10" fill="var(--svg-ground)"/>'
            + '<path class="alegria-float-slow" d="M62 210C54 184 42 160 28 146C46 148 62 162 70 180C68 160 72 140 82 128C86 150 84 180 78 210Z" fill="#4B8572"/>'
            + '<g class="alegria-float">'
            + '<rect x="148" y="42" width="164" height="44" rx="22" fill="var(--svg-card)" stroke="var(--svg-stroke)" stroke-width="2.5"/>'
            + '<circle cx="174" cy="64" r="10" stroke="#B23A25" stroke-width="2.5"/>'
            + '<path d="M181 71L188 78" stroke="#B23A25" stroke-width="2.5" stroke-linecap="round"/>'
            + '<rect x="198" y="59" width="84" height="10" rx="5" fill="var(--svg-stroke)" opacity="0.78"/>'
            + '</g>'
            + '<g class="alegria-float-slow">'
            + '<rect x="234" y="102" width="96" height="58" rx="8" fill="var(--svg-card)" stroke="var(--svg-stroke)" stroke-width="2"/>'
            + '<circle cx="256" cy="122" r="9" fill="#35507E"/>'
            + '<rect x="272" y="118" width="44" height="7" rx="3.5" fill="var(--svg-stroke)"/>'
            + '<rect x="248" y="138" width="66" height="6" rx="3" fill="var(--muted)" opacity="0.6"/>'
            + '</g>'
            + '<path d="M128 164C122 184 114 202 104 214L120 216C134 202 144 184 148 166Z" fill="#35507E"/>'
            + '<path d="M148 164C162 184 176 200 196 214L182 216C162 204 146 186 136 168Z" fill="#263D63"/>'
            + '<path d="M116 106C122 92 156 92 162 110C166 126 162 152 156 168H118C114 148 112 122 116 106Z" fill="#D89428"/>'
            + '<path d="M158 112C178 106 198 94 212 80C218 76 222 83 216 90C202 106 180 120 158 126Z" fill="#D89428"/>'
            + '<circle cx="216" cy="82" r="6.5" fill="#7D4934"/>'
            + '<path d="M118 112C100 124 88 142 84 156C82 162 90 164 94 158C102 146 112 134 124 126Z" fill="#BA7B1C"/>'
            + '<circle cx="88" cy="158" r="6.5" fill="#7D4934"/>'
            + '<circle cx="138" cy="78" r="13.5" fill="#7D4934"/>'
            + '<path d="M126 76C126 62 142 58 152 68C154 74 150 82 144 84C140 76 132 74 126 76Z" fill="#1C1813"/>'
            + '<path class="alegria-sparkle" d="M98 48L102 58L112 62L102 66L98 76L94 66L84 62L94 58Z" fill="#B23A25"/>'
            + '<path class="alegria-sparkle" d="M326 64L329 72L337 75L329 78L326 86L323 78L315 75L323 72Z" fill="#D89428"/>'
            + '</svg>',

        desk: '<svg class="alegria-svg" viewBox="0 0 340 230" fill="none" xmlns="http://www.w3.org/2000/svg" role="img" aria-hidden="true">'
            + '<path d="M46 184C24 134 62 56 144 42C226 28 294 64 304 128C314 192 252 212 168 208C92 204 68 234 46 184Z" fill="var(--svg-backdrop)"/>'
            + '<ellipse cx="172" cy="204" rx="116" ry="9" fill="var(--svg-ground)"/>'
            + '<rect x="170" y="168" width="96" height="20" rx="3" fill="#21443A" stroke="var(--svg-stroke)" stroke-width="2"/>'
            + '<rect x="178" y="148" width="84" height="20" rx="3" fill="#35507E" stroke="var(--svg-stroke)" stroke-width="2"/>'
            + '<rect x="186" y="128" width="76" height="20" rx="3" fill="#D89428" stroke="var(--svg-stroke)" stroke-width="2"/>'
            + '<g class="alegria-float">'
            + '<rect x="206" y="44" width="88" height="66" rx="8" fill="var(--svg-card)" stroke="var(--svg-stroke)" stroke-width="2"/>'
            + '<path d="M266 44V74L274 68L282 74V44Z" fill="#B23A25"/>'
            + '<rect x="218" y="60" width="38" height="8" rx="4" fill="var(--svg-stroke)"/>'
            + '<rect x="218" y="76" width="56" height="6" rx="3" fill="var(--muted)" opacity="0.6"/>'
            + '<rect x="218" y="88" width="42" height="6" rx="3" fill="var(--muted)" opacity="0.48"/>'
            + '</g>'
            + '<path d="M126 154C116 172 104 188 94 200L110 202C124 188 136 172 142 156Z" fill="#21443A"/>'
            + '<path d="M142 154C154 174 166 190 176 200L160 202C146 190 134 174 128 158Z" fill="#18332B"/>'
            + '<path d="M112 96C116 82 148 82 154 100C158 116 154 142 148 156H112C108 136 108 112 112 96Z" fill="#B23A25"/>'
            + '<path d="M150 102C170 96 192 86 208 74C214 70 218 78 212 84C196 100 174 112 152 118Z" fill="#B23A25"/>'
            + '<circle cx="212" cy="76" r="6.5" fill="#C97B55"/>'
            + '<circle cx="132" cy="68" r="13" fill="#C97B55"/>'
            + '<path d="M120 66C120 52 138 48 146 58C150 64 144 72 138 74C134 66 126 64 120 66Z" fill="#1C1813"/>'
            + '<path class="alegria-sparkle" d="M84 68L88 77L97 81L88 85L84 94L80 85L71 81L80 77Z" fill="#D89428"/>'
            + '</svg>',

        'auth-login': '<svg class="alegria-svg" viewBox="0 0 300 190" fill="none" xmlns="http://www.w3.org/2000/svg" role="img" aria-hidden="true">'
            + '<path d="M34 142C18 98 54 34 134 26C214 18 278 62 268 120C258 178 182 174 116 170C58 166 50 186 34 142Z" fill="#FFFDF6" fill-opacity="0.10"/>'
            + '<path class="alegria-float-slow" d="M46 168C40 144 30 124 18 112C34 114 48 126 54 142C52 126 56 108 64 98C68 118 66 144 62 168Z" fill="#5EA38C"/>'
            + '<g class="alegria-float">'
            + '<rect x="164" y="34" width="96" height="70" rx="8" fill="#FFFDF6"/>'
            + '<circle cx="186" cy="56" r="11" fill="#B23A25"/>'
            + '<path d="M181 56L185 60L192 52" stroke="#FFFDF6" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>'
            + '<rect x="204" y="52" width="42" height="7" rx="3.5" fill="#1C1813"/>'
            + '<rect x="176" y="76" width="70" height="6" rx="3" fill="#CDbfa5"/>'
            + '<rect x="176" y="88" width="52" height="6" rx="3" fill="#CDbfa5"/>'
            + '</g>'
            + '<path d="M108 134C102 150 94 162 86 172L100 174C112 162 122 148 126 134Z" fill="#F3ECDD"/>'
            + '<path d="M126 134C138 150 148 162 162 172L148 174C134 164 122 150 116 136Z" fill="#D8CCB4"/>'
            + '<path d="M98 84C102 72 132 72 138 88C142 102 138 122 132 136H100C96 120 96 98 98 84Z" fill="#E8A849"/>'
            + '<path d="M134 88C150 84 164 74 176 62C180 58 184 64 178 70C166 84 150 94 134 98Z" fill="#E8A849"/>'
            + '<circle cx="178" cy="64" r="5.5" fill="#B86442"/>'
            + '<circle cx="116" cy="58" r="12" fill="#B86442"/>'
            + '<path d="M105 56C106 44 122 40 130 50C132 55 128 62 122 64C118 57 110 55 105 56Z" fill="#1C1813"/>'
            + '<path class="alegria-sparkle" d="M248 118L251 125L258 128L251 131L248 138L245 131L238 128L245 125Z" fill="#E8A849"/>'
            + '</svg>',

        'auth-register': '<svg class="alegria-svg" viewBox="0 0 300 190" fill="none" xmlns="http://www.w3.org/2000/svg" role="img" aria-hidden="true">'
            + '<path d="M30 140C14 96 58 32 142 26C226 20 284 68 272 124C260 180 176 176 110 170C54 166 46 184 30 140Z" fill="#FFFDF6" fill-opacity="0.10"/>'
            + '<g class="alegria-float">'
            + '<rect x="114" y="28" width="76" height="50" rx="8" fill="#FFFDF6"/>'
            + '<circle cx="134" cy="48" r="8" fill="#E8A849"/>'
            + '<rect x="148" y="44" width="30" height="6" rx="3" fill="#1C1813"/>'
            + '<rect x="126" y="62" width="50" height="5" rx="2.5" fill="#CDbfa5"/>'
            + '</g>'
            + '<path d="M90 132C84 148 76 162 68 172L82 174C94 162 102 148 106 134Z" fill="#F3ECDD"/>'
            + '<path d="M104 132C112 148 120 162 130 172L118 174C106 162 98 148 94 134Z" fill="#D8CCB4"/>'
            + '<path d="M80 86C84 74 112 74 118 90C120 104 116 122 110 134H82C78 120 78 100 80 86Z" fill="#E27248"/>'
            + '<circle cx="98" cy="60" r="11" fill="#7D4934"/>'
            + '<path d="M88 58C88 47 104 44 110 53C112 58 108 63 102 65C98 59 92 57 88 58Z" fill="#1C1813"/>'
            + '<path d="M188 134C182 150 174 162 166 172L180 174C190 162 198 148 202 134Z" fill="#F3ECDD"/>'
            + '<path d="M202 134C212 150 220 162 230 172L216 174C206 162 198 148 194 134Z" fill="#D8CCB4"/>'
            + '<path d="M180 86C184 74 212 74 218 90C220 104 216 122 210 134H182C178 120 178 100 180 86Z" fill="#7FA0D6"/>'
            + '<circle cx="198" cy="60" r="11" fill="#C97B55"/>'
            + '<path d="M188 58C190 46 204 44 210 53C212 58 208 64 202 65C198 58 192 56 188 58Z" fill="#1C1813"/>'
            + '<path d="M114 92C126 84 138 78 148 70" stroke="#E27248" stroke-width="8" stroke-linecap="round"/>'
            + '<path d="M184 92C172 84 160 78 152 70" stroke="#7FA0D6" stroke-width="8" stroke-linecap="round"/>'
            + '<path class="alegria-sparkle" d="M248 48L251 56L259 59L251 62L248 70L245 62L237 59L245 56Z" fill="#E8A849"/>'
            + '<path class="alegria-sparkle" d="M48 64L51 71L58 74L51 77L48 84L45 77L38 74L45 71Z" fill="#5EA38C"/>'
            + '</svg>',

        profile: '<svg class="alegria-svg" viewBox="0 0 180 140" fill="none" xmlns="http://www.w3.org/2000/svg" role="img" aria-hidden="true">'
            + '<path d="M24 108C10 74 36 24 88 18C140 12 172 52 162 94C152 136 96 132 58 128C32 126 38 142 24 108Z" fill="var(--svg-backdrop)"/>'
            + '<g class="alegria-float">'
            + '<rect x="102" y="24" width="54" height="24" rx="12" fill="#35507E" stroke="var(--svg-stroke)" stroke-width="1.8"/>'
            + '<rect x="112" y="33" width="34" height="6" rx="3" fill="#FFFDF6"/>'
            + '</g>'
            + '<g class="alegria-float-slow">'
            + '<rect x="108" y="60" width="52" height="24" rx="12" fill="#D89428" stroke="var(--svg-stroke)" stroke-width="1.8"/>'
            + '<rect x="118" y="69" width="32" height="6" rx="3" fill="#1C1813"/>'
            + '</g>'
            + '<path d="M44 128C44 104 52 80 70 76C88 72 98 92 98 128Z" fill="#B23A25"/>'
            + '<path d="M84 82C96 76 106 72 114 68" stroke="#B23A25" stroke-width="9" stroke-linecap="round"/>'
            + '<circle cx="116" cy="68" r="5" fill="#B86442"/>'
            + '<circle cx="68" cy="52" r="12" fill="#B86442"/>'
            + '<path d="M57 49C58 37 74 34 81 44C82 49 78 55 72 56C69 50 61 48 57 49Z" fill="#1C1813"/>'
            + '<path class="alegria-sparkle" d="M34 38L37 45L44 48L37 51L34 58L31 51L24 48L31 45Z" fill="#21443A"/>'
            + '</svg>',

        organization: '<svg class="alegria-svg" viewBox="0 0 180 140" fill="none" xmlns="http://www.w3.org/2000/svg" role="img" aria-hidden="true">'
            + '<path d="M22 106C10 72 38 22 92 18C146 14 172 56 162 96C152 136 96 130 56 126C32 124 34 140 22 106Z" fill="var(--svg-backdrop)"/>'
            + '<g class="alegria-float">'
            + '<circle cx="90" cy="40" r="18" fill="var(--svg-card)" stroke="var(--svg-stroke)" stroke-width="2"/>'
            + '<path d="M90 29L93 36L100 39L93 42L90 49L87 42L80 39L87 36Z" fill="#D89428"/>'
            + '</g>'
            + '<path d="M36 126C36 102 44 82 60 78C76 74 84 94 84 126Z" fill="#21443A"/>'
            + '<circle cx="58" cy="56" r="10.5" fill="#7D4934"/>'
            + '<path d="M48 54C49 43 63 40 69 49C70 54 66 59 61 60C58 54 52 53 48 54Z" fill="#1C1813"/>'
            + '<path d="M96 126C96 102 104 82 120 78C136 74 144 94 144 126Z" fill="#35507E"/>'
            + '<circle cx="118" cy="56" r="10.5" fill="#C97B55"/>'
            + '<path d="M108 54C109 43 123 40 129 49C130 54 126 59 121 60C118 54 112 53 108 54Z" fill="#1C1813"/>'
            + '<path class="alegria-sparkle" d="M148 40L151 46L157 49L151 52L148 58L145 52L139 49L145 46Z" fill="#B23A25"/>'
            + '</svg>',

        'match-prompt': '<svg class="alegria-svg" viewBox="0 0 180 124" fill="none" xmlns="http://www.w3.org/2000/svg" role="img" aria-hidden="true">'
            + '<path d="M20 92C10 62 38 18 90 16C142 14 168 50 158 86C148 122 96 116 56 114C32 112 30 122 20 92Z" fill="var(--svg-backdrop)"/>'
            + '<g class="alegria-float">'
            + '<circle cx="112" cy="54" r="26" fill="var(--svg-card)" stroke="#2C6B3F" stroke-width="2.5"/>'
            + '<circle cx="112" cy="54" r="20" stroke="#2C6B3F" stroke-width="1.2" stroke-dasharray="3 3"/>'
            + '<text x="112" y="59" text-anchor="middle" fill="#2C6B3F" font-family="Fraunces, Georgia, serif" font-weight="800" font-size="15">FIT</text>'
            + '</g>'
            + '<path d="M36 112C38 88 48 68 64 66C76 64 84 82 82 112Z" fill="#B23A25"/>'
            + '<path d="M74 74C82 70 88 66 94 60" stroke="#B23A25" stroke-width="8" stroke-linecap="round"/>'
            + '<circle cx="62" cy="46" r="10" fill="#B86442"/>'
            + '<path d="M52 44C54 34 67 32 72 40C74 44 70 49 65 50C62 45 56 43 52 44Z" fill="#1C1813"/>'
            + '<path class="alegria-sparkle" d="M148 28L151 34L157 37L151 40L148 46L145 40L139 37L145 34Z" fill="#D89428"/>'
            + '</svg>'
    };

    function alegria(name, className) {
        const svg = ALEGRIA_ARTS[name];
        if (!svg) {
            return '';
        }
        const cls = className ? 'alegria-wrap ' + escape(className) : 'alegria-wrap';
        return '<div class="' + cls + '">' + svg + '</div>';
    }

    function hydrateAlegria(root) {
        const scope = root || document;
        const nodes = scope.querySelectorAll('[data-alegria]');
        nodes.forEach(function (node) {
            const name = node.getAttribute('data-alegria');
            const svg = ALEGRIA_ARTS[name];
            if (svg && !node.querySelector('svg')) {
                node.innerHTML = svg;
            }
        });
    }

    function ensureBackdrop() {
        if (!document.body || document.querySelector('.bg-blobs')) {
            return;
        }
        const backdrop = document.createElement('div');
        backdrop.className = 'bg-blobs';
        backdrop.setAttribute('aria-hidden', 'true');
        backdrop.innerHTML = ''
            + '<span class="bg-blob bg-blob-1"></span>'
            + '<span class="bg-blob bg-blob-2"></span>';
        document.body.insertBefore(backdrop, document.body.firstChild);
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', function () {
            ensureBackdrop();
            hydrateAlegria(document);
        });
    } else {
        ensureBackdrop();
        hydrateAlegria(document);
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

    const THEME_KEY = 'os.theme';

    function currentTheme() {
        try {
            const stored = window.localStorage.getItem(THEME_KEY);
            if (stored === 'dark' || stored === 'light') {
                return stored;
            }
        } catch (error) {
            // Storage unavailable.
        }
        if (window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches) {
            return 'dark';
        }
        return 'light';
    }

    function themeButtonHtml(theme) {
        const isDark = theme === 'dark';
        const icon = isDark
            ? '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" aria-hidden="true"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41"/></svg>'
            : '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" aria-hidden="true"><path d="M21 12.79A9 9 0 1 1 11.21 3a7 7 0 0 0 9.79 9.79z"/></svg>';
        const text = isDark ? 'Light' : 'Dark';
        return '<button class="theme-toggle" id="theme-toggle" type="button" aria-pressed="' + isDark + '" title="Toggle light/dark mode">'
            + icon + '<span>' + text + '</span></button>';
    }

    function updateThemeToggle(theme) {
        const btn = document.getElementById('theme-toggle');
        if (!btn) {
            return;
        }
        const temp = document.createElement('div');
        temp.innerHTML = themeButtonHtml(theme);
        const fresh = temp.firstChild;
        fresh.addEventListener('click', toggleTheme);
        btn.replaceWith(fresh);
    }

    function applyTheme(theme) {
        const resolved = theme === 'dark' ? 'dark' : 'light';
        document.documentElement.setAttribute('data-theme', resolved);
        try {
            window.localStorage.setItem(THEME_KEY, resolved);
        } catch (error) {
            // Storage unavailable.
        }
        updateThemeToggle(resolved);
        return resolved;
    }

    function toggleTheme() {
        const next = document.documentElement.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
        return applyTheme(next);
    }

    applyTheme(currentTheme());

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

        const theme = currentTheme();
        holder.innerHTML = '<header class="site-header">'
            + '<div class="container header-inner">'
            + '<a class="brand" href="/index.html">'
            + '<span class="brand-mark" aria-hidden="true">OS</span>'
            + '<span class="brand-text"><strong>Opportunity Seeker</strong>'
            + '<small><span class="ethio-tag">ዕድል</span> · Field ledger · Debre Birhan University</small></span>'
            + '</a>'
            + '<nav class="nav" aria-label="Main navigation">' + links + account + themeButtonHtml(theme) + '</nav>'
            + '</div>'
            + '<div class="tilet-bar tilet-bar-sm" aria-hidden="true"></div>'
            + '</header>';

        const themeBtn = document.getElementById('theme-toggle');
        if (themeBtn) {
            themeBtn.addEventListener('click', toggleTheme);
        }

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
        holder.innerHTML = '<footer class="site-footer">'
            + '<div class="tilet-bar" aria-hidden="true"></div>'
            + '<div class="container footer-inner">'
            + '<span class="footer-mark"><span class="ethio-tag">ዕድል</span> · Opportunity Seeker</span>'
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
        alegria: alegria,
        hydrateAlegria: hydrateAlegria,
        ensureBackdrop: ensureBackdrop,
        toast: toast,
        currentSession: currentSession,
        renderHeader: renderHeader,
        renderFooter: renderFooter,
        currentTheme: currentTheme,
        applyTheme: applyTheme,
        toggleTheme: toggleTheme,
        loadPageState: loadPageState,
        savePageState: savePageState,
        restoreScroll: restoreScroll,
        rememberScroll: rememberScroll,
        lockScrollSave: lockScrollSave,
        entryKey: historyEntryKey,
        setActiveNav: setActiveNav
    };
})(window);
