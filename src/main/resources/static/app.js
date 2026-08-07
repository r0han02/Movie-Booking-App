/* MovieBookerz frontend — vanilla JS, no build step. */

(() => {
    'use strict';

    // ------------------------------------------------------------- identity

    /**
     * There is no login. A UUID kept in localStorage is the whole identity
     * model — it goes out as X-Customer-Id so "My Tickets" survives reloads.
     */
    const CUSTOMER_KEY = 'moviebookerz.customerId';
    const NAME_KEY = 'moviebookerz.customerName';

    function customerId() {
        let id = localStorage.getItem(CUSTOMER_KEY);
        if (!id) {
            id = (crypto.randomUUID && crypto.randomUUID()) ||
                'c-' + Math.random().toString(36).slice(2) + Date.now().toString(36);
            localStorage.setItem(CUSTOMER_KEY, id);
        }
        return id;
    }

    // ------------------------------------------------------------------ api

    async function api(path, options = {}) {
        const response = await fetch(path, {
            ...options,
            headers: {
                'Content-Type': 'application/json',
                'X-Customer-Id': customerId(),
                ...(options.headers || {})
            }
        });

        if (response.status === 204) return null;

        const text = await response.text();
        const body = text ? JSON.parse(text) : null;

        if (!response.ok) {
            const error = new Error((body && body.message) || `Request failed (${response.status})`);
            error.status = response.status;
            error.seats = (body && body.seats) || [];
            throw error;
        }
        return body;
    }

    // ---------------------------------------------------------------- state

    const state = {
        movies: [],
        query: '',
        movie: null,
        format: null,
        seatMap: null,
        selected: new Set(),
        bookings: [],
        heroIndex: 0
    };

    const $ = (id) => document.getElementById(id);
    const money = (n) => '$' + Number(n).toFixed(2);
    const esc = (s) => String(s).replace(/[&<>"']/g,
        (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

    /** Poster / backdrop art: a CSS gradient plus the title set in type. */
    const art = (m, extra = '') =>
        `<div class="art ${extra}" data-key="${esc(m.posterKey)}">
             <span class="art-emoji">${esc(m.posterEmoji)}</span>
             <span class="art-title">${esc(m.title)}</span>
             <span class="art-shine"></span>
         </div>`;

    // -------------------------------------------------------------- motion

    /**
     * Every pointer-driven 3D effect below is opt-out: if the OS asks for
     * reduced motion we simply never attach the handlers, and the CSS media
     * query flattens the rest.
     */
    const reduceMotion = window.matchMedia
        && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    /** Tilts an element toward the pointer and tracks a sheen highlight. */
    function attachTilt(el, target, maxDeg = 11, lift = 24) {
        if (reduceMotion) return;
        el.addEventListener('pointermove', (e) => {
            const box = el.getBoundingClientRect();
            const x = (e.clientX - box.left) / box.width;
            const y = (e.clientY - box.top) / box.height;
            target.style.setProperty('--ry', ((x - .5) * 2 * maxDeg).toFixed(2) + 'deg');
            target.style.setProperty('--rx', ((.5 - y) * 2 * maxDeg).toFixed(2) + 'deg');
            target.style.setProperty('--lift', lift + 'px');
            target.style.setProperty('--mx', (x * 100).toFixed(1) + '%');
            target.style.setProperty('--my', (y * 100).toFixed(1) + '%');
            el.classList.add('is-tilting');
        });
        el.addEventListener('pointerleave', () => {
            el.classList.remove('is-tilting');
            ['--rx', '--ry', '--lift'].forEach((p) => target.style.removeProperty(p));
        });
    }

    /** Reveals sections as they scroll into view. */
    const revealer = (!reduceMotion && 'IntersectionObserver' in window)
        ? new IntersectionObserver((entries, obs) => {
            entries.forEach((entry) => {
                if (entry.isIntersecting) {
                    entry.target.classList.add('revealed');
                    obs.unobserve(entry.target);
                }
            });
        }, { threshold: 0.12 })
        : null;

    function watchReveals() {
        document.querySelectorAll('.reveal:not(.revealed)').forEach((el) => {
            if (revealer) revealer.observe(el);
            else el.classList.add('revealed');
        });
    }

    /** Stamps --d on a list so CSS can stagger their entrances. */
    const stagger = (nodes) => nodes.forEach((n, i) => n.style.setProperty('--d', i));

    const starRow = (n) =>
        [1, 2, 3, 4, 5].map((i) => `<span class="${i <= n ? '' : 'off'}">★</span>`).join('');

    function showView(name) {
        document.querySelectorAll('.view').forEach((v) => v.classList.remove('is-active'));
        const view = $('view-' + name);
        if (view) view.classList.add('is-active');
        $('pageError').hidden = true;
        $('drawer').hidden = true;
        window.scrollTo({ top: 0, behavior: 'smooth' });
    }

    const setLoading = (on) => { $('loading').hidden = !on; };

    function pageError(message) {
        const el = $('pageError');
        el.textContent = message;
        el.hidden = false;
    }

    let toastTimer;
    function toast(message, bad = false) {
        const el = $('toast');
        el.textContent = message;
        el.classList.toggle('is-bad', bad);
        el.hidden = false;
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => { el.hidden = true; }, 3200);
    }

    // ----------------------------------------------------------- home: hero

    function renderHero() {
        const slides = $('heroSlides');
        const dots = $('heroDots');
        slides.innerHTML = '';
        dots.innerHTML = '';

        state.movies.forEach((m, i) => {
            const slide = document.createElement('button');
            slide.type = 'button';
            slide.className = 'hero-slide' + (i === 0 ? ' is-active' : '');
            slide.innerHTML = `
                ${art(m)}
                <div class="hero-sub">${esc(m.genreLine)}</div>
                <div class="hero-foot">
                    <span class="play-ring"></span>
                    <span>
                        <span class="hero-name">${esc(m.title)}</span>
                        <span class="hero-cert">${esc(m.rating)}</span>
                    </span>
                    <span class="hero-book">Book Now</span>
                </div>`;
            slide.addEventListener('click', () => openMovie(m.id));
            slides.appendChild(slide);

            const dot = document.createElement('button');
            dot.type = 'button';
            dot.className = i === 0 ? 'is-active' : '';
            dot.setAttribute('aria-label', 'Slide ' + (i + 1));
            dot.addEventListener('click', (e) => { e.stopPropagation(); goToSlide(i); });
            dots.appendChild(dot);
        });

        state.heroIndex = 0;
    }

    function goToSlide(index) {
        const slides = [...$('heroSlides').children];
        if (!slides.length) return;
        const previous = state.heroIndex;
        state.heroIndex = (index + slides.length) % slides.length;

        slides.forEach((s, i) => {
            // The outgoing slide swings away on the opposite axis to the one
            // arriving, which is what sells the depth.
            s.classList.toggle('leaving', i === previous && i !== state.heroIndex);
            s.classList.toggle('is-active', i === state.heroIndex);
        });
        [...$('heroDots').children].forEach((d, i) => d.classList.toggle('is-active', i === state.heroIndex));
    }

    /** Parallax: the hero art drifts against the pointer. */
    function attachHeroParallax() {
        if (reduceMotion) return;
        $('hero').addEventListener('pointermove', (e) => {
            const box = $('hero').getBoundingClientRect();
            const x = (e.clientX - box.left) / box.width - .5;
            const y = (e.clientY - box.top) / box.height - .5;
            $('hero').style.setProperty('--px', (-x * 26).toFixed(1) + 'px');
            $('hero').style.setProperty('--py', (-y * 18).toFixed(1) + 'px');
        });
        $('hero').addEventListener('pointerleave', () => {
            $('hero').style.setProperty('--px', '0px');
            $('hero').style.setProperty('--py', '0px');
        });
    }

    let heroTimer;
    function startHeroRotation() {
        clearInterval(heroTimer);
        heroTimer = setInterval(() => {
            if ($('view-movies').classList.contains('is-active')) goToSlide(state.heroIndex + 1);
        }, 6000);
    }

    // ---------------------------------------------------------- home: grids

    async function loadMovies() {
        setLoading(true);
        try {
            const params = new URLSearchParams();
            if (state.query) params.set('q', state.query);
            state.movies = await api('/api/movies?' + params.toString());
            renderMovies();
            renderHero();
            renderTrailers();
        } catch (err) {
            pageError(err.message);
        } finally {
            setLoading(false);
        }
    }

    function renderMovies() {
        const grid = $('movieGrid');
        grid.innerHTML = '';
        $('moviesEmpty').hidden = state.movies.length > 0;

        state.movies.forEach((m) => {
            const card = document.createElement('button');
            card.type = 'button';
            card.className = 'poster-card';
            card.innerHTML = `
                ${art(m)}
                <div class="cap">
                    <b>${esc(m.title)}</b>
                    <span>${esc(m.genreLine)} · ${esc(m.runtime)}</span>
                </div>`;
            card.addEventListener('click', () => openMovie(m.id));
            grid.appendChild(card);
            attachTilt(card, card.querySelector('.art'));
        });
        stagger([...grid.children]);
        watchReveals();
    }

    function renderTrailers() {
        const track = $('trailerTrack');
        track.innerHTML = '';
        state.movies.forEach((m) => {
            const item = document.createElement('button');
            item.type = 'button';
            item.className = 'trailer-item';
            item.title = 'Open ' + m.title;
            item.innerHTML = `${art(m)}<span class="play-ring"></span>`;
            item.addEventListener('click', () => openMovie(m.id));
            track.appendChild(item);
        });
        stagger([...track.children]);
    }

    const scrollRail = (dir) => {
        const track = $('trailerTrack');
        track.scrollBy({ left: dir * Math.max(260, track.clientWidth * 0.7), behavior: 'smooth' });
    };

    // ---------------------------------------------------------- movie detail

    async function openMovie(id) {
        setLoading(true);
        try {
            const detail = await api('/api/movies/' + id);
            state.movie = detail;
            state.format = null;
            renderDetail(detail);
            showView('detail');
        } catch (err) {
            pageError(err.message);
        } finally {
            setLoading(false);
        }
    }

    function renderDetail(detail) {
        const m = detail.movie;

        $('detailBody').innerHTML = `
            <div class="still">
                ${art(m)}
                <div class="still-poster">${art(m)}</div>
                <div class="still-meta">
                    <div><b>Release date</b><span>${esc(m.releaseDate)}</span></div>
                    <div><b>Director</b><span>${esc(m.director)}</span></div>
                    <div><b>Writer</b><span>${esc(m.writers)}</span></div>
                    <div><b>Genre</b><span>${esc(m.genreLine)}</span></div>
                </div>
            </div>
            <div class="detail-main">
                <h1>${esc(m.title)}</h1>
                <p class="detail-line">${m.year} &nbsp;•&nbsp; ${esc(m.runtime)} &nbsp;•&nbsp; ${esc(m.rating)}</p>
                <p class="synopsis">${esc(m.synopsis)}</p>
                <p class="label">RATING</p>
                <div class="stars">${starRow(m.stars)}</div>
                <p class="label">LANGUAGES</p>
                <p class="langs">${esc(m.languages)}</p>
            </div>`;

        const formats = [...new Set(detail.showtimes.map((s) => s.format))].sort();
        if (!state.format || !formats.includes(state.format)) state.format = formats[0] || null;

        $('bookingBar').innerHTML = `
            <div class="theatre-pick">
                <span>${esc(detail.showtimes[0] ? detail.showtimes[0].theatre : 'Bookerz Cineplex')}</span>
                <span class="stepper"><span>▲</span><span>▼</span></span>
            </div>
            <div class="format-toggle">
                ${formats.map((f) => `<button type="button" data-format="${esc(f)}"
                    class="${f === state.format ? 'is-active' : ''}">${esc(f)}</button>`).join('')}
            </div>`;

        $('bookingBar').querySelectorAll('[data-format]').forEach((btn) => {
            btn.addEventListener('click', () => {
                state.format = btn.dataset.format;
                renderDetail(state.movie);
            });
        });

        renderShowtimes(detail);
    }

    function renderShowtimes(detail) {
        const shown = detail.showtimes.filter((s) => !state.format || s.format === state.format);
        const byDay = new Map();
        shown.forEach((s) => {
            const key = s.dayLabel + ', ' + s.dateLabel;
            if (!byDay.has(key)) byDay.set(key, []);
            byDay.get(key).push(s);
        });

        const host = $('dayBlocks');
        host.innerHTML = '';
        if (!shown.length) {
            host.innerHTML = '<p class="empty">No screenings in this format.</p>';
            return;
        }

        byDay.forEach((list, day) => {
            const h = document.createElement('h3');
            h.textContent = day;
            host.appendChild(h);

            const row = document.createElement('div');
            row.className = 'showtimes';
            list.forEach((s) => {
                const soldOut = s.seatsAvailable === 0;
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'showtime';
                btn.disabled = soldOut;
                btn.innerHTML = `
                    <div class="time">${esc(s.timeLabel)}</div>
                    <div class="sub">${esc(s.screen)} · ${esc(s.format)}</div>
                    <div class="sub">${soldOut ? 'Sold out' : s.seatsAvailable + ' seats free'}
                        · from ${money(s.fromPrice)}</div>`;
                btn.addEventListener('click', () => openSeats(s.id));
                row.appendChild(btn);
            });
            stagger([...row.children]);
            host.appendChild(row);
        });
    }

    // ---------------------------------------------------------------- seats

    async function openSeats(showtimeId) {
        setLoading(true);
        try {
            state.seatMap = await api('/api/showtimes/' + showtimeId + '/seats');
            state.selected.clear();
            renderSeats();
            showView('seats');
        } catch (err) {
            pageError(err.message);
        } finally {
            setLoading(false);
        }
    }

    function renderSeats() {
        const { movie: m, showtime: s, rows, tiers } = state.seatMap;

        $('nowBooking').innerHTML = `
            <div class="nb-inner">
                <div class="nb-still">
                    ${art(m)}
                    <div class="nb-poster">${art(m)}</div>
                </div>
                <div class="nb-text">
                    <h2>Now Booking</h2>
                    <p class="film">${esc(m.title)}</p>
                    <p class="where">${esc(s.theatre)}, <b>${esc(s.screen)}</b> · ${esc(s.format)}</p>
                    <p class="when">${esc(s.dayLabel)}, ${esc(s.dateLabel)}, ${esc(s.timeLabel)} – ${esc(s.endTimeLabel)}</p>
                </div>
            </div>`;

        $('screenLabel').textContent = s.screen.toUpperCase();

        $('tierLegend').innerHTML = tiers.map((t) => `
            <li data-tier="${esc(t.name)}">
                <span class="key"></span>
                <span>${esc(t.label)}</span>
                <span class="price">${money(t.price)}</span>
            </li>`).join('');

        stagger([...$('tierLegend').children]);

        const host = $('seatRows');
        host.innerHTML = '';
        rows.forEach((row, rowIndex) => {
            const rowEl = document.createElement('div');
            rowEl.className = 'seat-row';
            // Drives the stadium rake and the staggered row entrance in CSS.
            rowEl.style.setProperty('--i', rowIndex);
            rowEl.appendChild(rowLabel(row.row));

            row.seats.forEach((seat, index) => {
                // Gap between the main block and the side block across the aisle.
                if (index > 0 && seat.sideBlock && !row.seats[index - 1].sideBlock) {
                    const aisle = document.createElement('span');
                    aisle.className = 'aisle';
                    rowEl.appendChild(aisle);
                }
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'seat' + (seat.booked ? ' is-booked' : '');
                btn.dataset.label = seat.label;
                btn.dataset.tier = seat.tier;
                btn.disabled = seat.booked;
                btn.title = seat.booked
                    ? `${seat.label} — taken`
                    : `${seat.label} — ${seat.tierLabel} ${money(seat.price)}`;
                btn.setAttribute('aria-label', btn.title);
                btn.addEventListener('click', () => toggleSeat(seat));
                rowEl.appendChild(btn);
            });

            rowEl.appendChild(rowLabel(row.row));
            host.appendChild(rowEl);
        });

        renderCheckout();
    }

    function rowLabel(letter) {
        const span = document.createElement('span');
        span.className = 'row-label';
        span.textContent = letter;
        return span;
    }

    function toggleSeat(seat) {
        if (state.selected.has(seat.label)) {
            state.selected.delete(seat.label);
        } else {
            if (state.selected.size >= 10) {
                toast('You can book at most 10 seats at a time.', true);
                return;
            }
            state.selected.add(seat.label);
        }
        document.querySelectorAll('#seatRows .seat').forEach((el) => {
            el.classList.toggle('is-selected', state.selected.has(el.dataset.label));
        });
        renderCheckout();
    }

    function selectedSeats() {
        const all = [];
        state.seatMap.rows.forEach((r) => r.seats.forEach((s) => {
            if (state.selected.has(s.label)) all.push(s);
        }));
        return all;
    }

    function renderCheckout() {
        const seats = selectedSeats();
        const total = seats.reduce((sum, s) => sum + s.price, 0);

        $('selectedSummary').textContent = seats.length
            ? `${seats.length} seat${seats.length > 1 ? 's' : ''}: ${seats.map((s) => s.label).join(', ')}`
            : 'No seats selected yet.';

        const totalEl = $('totalAmount');
        const next = money(total);
        if (totalEl.textContent !== next) {
            // The figure is written immediately and then pulsed — never counted
            // up, so what is on screen is always the real total.
            totalEl.textContent = next;
            totalEl.classList.remove('bumped');
            void totalEl.offsetWidth;
            totalEl.classList.add('bumped');
        }

        $('bookBtn').disabled = seats.length === 0;
        $('bookError').hidden = true;
    }

    async function book() {
        const seats = selectedSeats();
        const name = $('customerName').value.trim();
        const errorEl = $('bookError');

        if (!name) {
            errorEl.textContent = 'Please enter a name for the booking.';
            errorEl.hidden = false;
            $('customerName').focus();
            return;
        }

        const btn = $('bookBtn');
        btn.disabled = true;
        btn.textContent = 'Booking…';
        errorEl.hidden = true;

        try {
            const booking = await api('/api/bookings', {
                method: 'POST',
                body: JSON.stringify({
                    showtimeId: state.seatMap.showtime.id,
                    seatLabels: seats.map((s) => s.label),
                    customerName: name
                })
            });
            localStorage.setItem(NAME_KEY, name);
            state.selected.clear();
            // Keep the nav badge in step without a round trip to /api/bookings.
            state.bookings.unshift(booking);
            renderTicket(booking);
            showView('confirm');
            refreshBookingCount();
        } catch (err) {
            errorEl.textContent = err.message;
            errorEl.hidden = false;
            // On a 409 someone else took the seat — reload the map so it shows.
            if (err.status === 409) {
                err.seats.forEach((label) => state.selected.delete(label));
                await openSeats(state.seatMap.showtime.id);
                pageError(err.message);
            }
        } finally {
            btn.disabled = selectedSeats().length === 0;
            btn.textContent = 'Book Now';
        }
    }

    // --------------------------------------------------------------- ticket

    function ticketHtml(b) {
        const m = b.movie;
        return `
        <div class="ticket-wrap">
            <div class="ticket">
                <span class="notch-b"></span><span class="notch-c"></span>
                <div class="ticket-inner">
                    <div class="ticket-main">
                        <div class="tk-row tk-head">
                            <div class="tk-star">★</div>
                            <div>
                                <div class="tk-title"><h2>Movie Ticket</h2></div>
                                <div class="tk-screen">${esc(b.screen)}</div>
                                <div class="tk-film">${esc(m.title)}</div>
                            </div>
                        </div>
                        <div class="tk-row tk-body">
                            <div class="tk-cell poster-cell">${art(m)}</div>
                            <div class="tk-cell">
                                <p><b>Directed by -</b>${esc(m.director)}</p>
                                <p><b>Genre -</b>${esc(m.genreLine)}</p>
                                <p><b>Written by -</b>${esc(m.writers)}</p>
                                <p><b>Music by -</b>${esc(m.music)}</p>
                            </div>
                            <div class="tk-cell">
                                <b>Starring -</b>${esc(m.starring)}
                            </div>
                            <div class="tk-cell tk-when">
                                <div>${esc(b.dateLabel)}</div>
                                <div class="dash"></div>
                                <div>${esc(b.timeLabel)} – ${esc(b.endTimeLabel)}</div>
                            </div>
                        </div>
                    </div>

                    <div class="ticket-stub">
                        <img id="qrImg" alt="QR code for booking ${esc(b.reference)}" width="150" height="150">
                        <p class="stub-cap">Scan at entrance</p>
                        <p class="stub-label">Ticket Number</p>
                        <p class="stub-value">${esc(b.reference)}</p>
                        <p class="stub-label">Seat No.</p>
                        <p class="stub-value">${esc(b.seatLabels.join(', '))}</p>
                        <p class="stub-cap">${esc(b.customerName)} · ${money(b.total)}</p>
                    </div>
                </div>
            </div>
        </div>`;
    }

    async function renderTicket(b) {
        $('ticketHost').innerHTML = ticketHtml(b);

        // The stock tilts toward the pointer, like a ticket held in the hand.
        const ticket = $('ticketHost').querySelector('.ticket');
        if (ticket && !reduceMotion) {
            ticket.addEventListener('pointermove', (e) => {
                const box = ticket.getBoundingClientRect();
                const x = (e.clientX - box.left) / box.width - .5;
                const y = (e.clientY - box.top) / box.height - .5;
                ticket.style.setProperty('--try', (x * 9).toFixed(2) + 'deg');
                ticket.style.setProperty('--trx', (-y * 6).toFixed(2) + 'deg');
                ticket.classList.add('is-tilting');
            });
            ticket.addEventListener('pointerleave', () => {
                ticket.classList.remove('is-tilting');
                ticket.style.removeProperty('--trx');
                ticket.style.removeProperty('--try');
            });
        }

        // The QR endpoint needs the identity header, so fetch it as a blob
        // rather than pointing <img src> straight at the URL.
        try {
            const response = await fetch(b.qrUrl, { headers: { 'X-Customer-Id': customerId() } });
            if (response.ok) {
                const img = $('qrImg');
                if (img) img.src = URL.createObjectURL(await response.blob());
            }
        } catch {
            /* the ticket still reads fine without the code */
        }
    }

    // ----------------------------------------------------------- my tickets

    async function loadBookings() {
        setLoading(true);
        try {
            state.bookings = await api('/api/bookings');
            renderBookings();
        } catch (err) {
            pageError(err.message);
        } finally {
            setLoading(false);
        }
    }

    function renderBookings() {
        const list = $('bookingList');
        list.innerHTML = '';
        $('bookingsEmpty').hidden = state.bookings.length > 0;

        state.bookings.forEach((b) => {
            const card = document.createElement('div');
            card.className = 'mini-ticket';
            card.innerHTML = `
                ${art(b.movie)}
                <div>
                    <div class="ref">${esc(b.reference)}</div>
                    <h3>${esc(b.movie.title)}</h3>
                    <div class="mini-meta">
                        <span class="pill">${esc(b.dayLabel)} ${esc(b.timeLabel)}</span>
                        <span class="pill">${esc(b.screen)} · ${esc(b.format)}</span>
                        <span class="pill">${esc(b.seatLabels.join(', '))}</span>
                    </div>
                </div>
                <div class="mini-actions">
                    <span class="amount">${money(b.total)}</span>
                    <button class="btn-view" type="button">View ticket</button>
                    <button class="btn-cancel" type="button">Cancel</button>
                </div>`;
            card.querySelector('.btn-view').addEventListener('click', () => {
                renderTicket(b);
                showView('confirm');
            });
            card.querySelector('.btn-cancel').addEventListener('click', (e) => cancelBooking(b, e.target));
            list.appendChild(card);
        });
        stagger([...list.children]);
        refreshBookingCount();
    }

    async function cancelBooking(booking, btn) {
        if (!confirm(`Cancel ticket ${booking.reference} (${booking.seatLabels.join(', ')})?`)) return;
        btn.disabled = true;
        btn.textContent = 'Cancelling…';
        try {
            await api('/api/bookings/' + encodeURIComponent(booking.id), { method: 'DELETE' });
            toast(`Ticket ${booking.reference} cancelled — seats released.`);
            await loadBookings();
        } catch (err) {
            toast(err.message, true);
            btn.disabled = false;
            btn.textContent = 'Cancel';
        }
    }

    function refreshBookingCount() {
        const badge = $('bookingCount');
        badge.textContent = state.bookings.length;
        badge.hidden = state.bookings.length === 0;
    }

    // ----------------------------------------------------------------- wire

    function navigate(target) {
        if (target === 'movies') {
            showView('movies');
            loadMovies();
        } else if (target === 'bookings') {
            showView('bookings');
            loadBookings();
        }
    }

    document.addEventListener('click', (e) => {
        const target = e.target.closest('[data-nav]');
        if (target) navigate(target.dataset.nav);
    });

    $('menuBtn').addEventListener('click', () => { $('drawer').hidden = !$('drawer').hidden; });

    /*
     * A raked auditorium looks right but makes individual seats harder to aim
     * at, so the flat view is a first-class option and the choice is remembered.
     */
    const VIEW_KEY = 'moviebookerz.seatView';

    function applySeatView(mode) {
        const flat = mode === 'flat';
        document.querySelector('.hall').classList.toggle('is-flat', flat);
        $('view3dBtn').classList.toggle('is-active', !flat);
        $('viewFlatBtn').classList.toggle('is-active', flat);
        localStorage.setItem(VIEW_KEY, flat ? 'flat' : '3d');
    }

    $('view3dBtn').addEventListener('click', () => applySeatView('3d'));
    $('viewFlatBtn').addEventListener('click', () => applySeatView('flat'));
    applySeatView(reduceMotion ? 'flat' : (localStorage.getItem(VIEW_KEY) || '3d'));
    $('heroPrev').addEventListener('click', (e) => { e.stopPropagation(); goToSlide(state.heroIndex - 1); });
    $('heroNext').addEventListener('click', (e) => { e.stopPropagation(); goToSlide(state.heroIndex + 1); });
    $('trailerPrev').addEventListener('click', () => scrollRail(-1));
    $('trailerNext').addEventListener('click', () => scrollRail(1));

    $('backToDetail').addEventListener('click', async () => {
        if (!state.movie) return navigate('movies');
        showView('detail');
        try {
            // Refresh seat counts, which may have changed since we last looked.
            state.movie = await api('/api/movies/' + state.movie.movie.id);
        } catch {
            /* fall back to the copy we already have */
        }
        renderDetail(state.movie);
    });

    let searchTimer;
    $('searchInput').addEventListener('input', (e) => {
        state.query = e.target.value.trim();
        clearTimeout(searchTimer);
        searchTimer = setTimeout(() => {
            if (!$('view-movies').classList.contains('is-active')) showView('movies');
            loadMovies();
        }, 220);
    });

    $('bookBtn').addEventListener('click', book);
    $('customerName').value = localStorage.getItem(NAME_KEY) || '';

    // -------------------------------------------------------------- startup

    (async function start() {
        await loadMovies();
        attachHeroParallax();
        startHeroRotation();
        watchReveals();
        try {
            state.bookings = await api('/api/bookings');
            refreshBookingCount();
        } catch {
            /* badge just stays hidden */
        }
    })();
})();
