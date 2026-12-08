import {api, session, esc, money} from './api.js';

const app = document.querySelector('#guest-app');
let view = 'rooms';
let rooms = [];
let profile = null;
let afterAuthRoom = null;
let reservationCache = [];
let bookingFilter = 'all';

const customer = () => session.get()?.role === 'CUSTOMER';
const localDate = date => `${date.getFullYear()}-${String(date.getMonth()+1).padStart(2,'0')}-${String(date.getDate()).padStart(2,'0')}`;
const today = () => localDate(new Date());
const dateIn = () => { const date=new Date(); date.setDate(date.getDate()+1); return localDate(date); };

function shell() {
  const who = session.get();
  app.innerHTML = `<header class="site-header">
    <a href="/" class="brand"><span>STAYWISE<small>HOTEL · ROOMS & RESERVATIONS</small></span></a>
    <nav class="guest-nav"><button data-view="rooms" class="${view==='rooms'?'selected':''}">Discover</button><button data-view="bookings" class="${view==='bookings'?'selected':''}">My reservations</button><button data-view="profile" class="${view==='profile'?'selected':''}">Profile</button><button data-view="requests" class="${view==='requests'?'selected':''}">My requests</button></nav>
    <div class="header-actions">${customer()?`<span class="signed-in">${esc(profile?.fullName||who.username)}</span><button class="button ghost" data-action="logout">Sign out</button>`:`<button class="button ghost" data-action="auth-login">Sign in</button><a class="button light-button" href="/management.html">Management</a>`}</div>
  </header><main id="guest-content" class="guest-content"><div class="loading"><i></i>Loading</div></main>`;
  renderView();
}

async function renderView() {
  const host = document.querySelector('#guest-content');
  if (!host) return;
  if (view === 'rooms') return browse(host);
  if (!customer()) { view='rooms'; shell(); openAuth('login'); return; }
  if (view === 'bookings') return reservations(host);
  if (view === 'profile') return profilePage(host);
  if (view === 'requests') return myRequests(host);
}

function browse(host) {
  host.innerHTML = `<section class="guest-hero"><div class="hero-copy"><div class="eyebrow">STAYWISE · ROOMS & RESERVATIONS</div><h1>Make space<br>to <span>settle in.</span></h1><p>Find a room for your dates, compare the details, and reserve directly with the hotel.</p><a class="hero-link" href="#room-collection">Explore the room collection <span>↓</span></a></div><aside class="hero-scene" aria-label="Abstract architectural artwork. Room photographs are shown below."><div class="scene-meta"><span>STAYWISE</span><span>ROOM COLLECTION</span></div><div class="scene-window" aria-hidden="true"><i></i><i></i><i></i></div><div class="scene-wall" aria-hidden="true"></div><div class="scene-floor" aria-hidden="true"></div><div class="scene-caption"><span class="eyebrow">A MORE CONSIDERED STAY</span><p>Browse current room details and check availability before you book.</p><small>VIEW THE ROOM COLLECTION</small></div></aside></section>
  <section class="search-panel guest-search"><form id="room-search" class="search-grid">
    <label>Check in<input name="checkIn" type="date" min="${today()}"></label>
    <label>Check out<input name="checkOut" type="date" min="${dateIn()}"></label>
    <label>Guests<select name="guests"><option value="">Any</option><option>1</option><option>2</option><option>3</option><option>4</option></select></label>
    <label>Room type<select name="type"><option value="">All types</option><option>SINGLE</option><option>DOUBLE</option><option>DELUXE</option><option>SUITE</option></select></label>
    <button class="button light-button" type="submit">Search rooms <span>→</span></button>
  </form></section>
  <section class="guest-assurance" aria-label="Booking information"><div><span class="assurance-index">01</span><p><b>Browse the rooms</b><small>Review capacity, type and nightly price.</small></p></div><div><span class="assurance-index">02</span><p><b>Check your dates</b><small>Availability comes from the live room inventory.</small></p></div><div><span class="assurance-index">03</span><p><b>Keep your stay together</b><small>Sign in to manage your reservation and profile.</small></p></div></section>
  <section class="room-section" id="room-collection"><div class="section-heading"><div><div class="eyebrow">ROOM COLLECTION</div><h2>Choose your stay</h2><p class="section-intro">Explore available rooms and compare the details that matter for your trip.</p></div><span id="room-count" class="muted"></span></div><div id="room-list" class="room-grid"><div class="loading"><i></i>Checking room availability</div></div></section>`;
  const form = document.querySelector('#room-search');
  form.addEventListener('submit', e => { e.preventDefault(); loadRooms(); });
  form.elements.checkIn.addEventListener('change', () => {
    if (!form.elements.checkIn.value) return;
    const checkoutMin = new Date(`${form.elements.checkIn.value}T00:00:00`);
    checkoutMin.setDate(checkoutMin.getDate()+1);
    form.elements.checkOut.min = localDate(checkoutMin);
    if (form.elements.checkOut.value && form.elements.checkOut.value < form.elements.checkOut.min)
      form.elements.checkOut.value = form.elements.checkOut.min;
  });
  loadRooms();
}

async function loadRooms() {
  const grid = document.querySelector('#room-list');
  if (!grid) return;
  const form = Object.fromEntries(new FormData(document.querySelector('#room-search')));
  if (Boolean(form.checkIn) !== Boolean(form.checkOut)) {
    toast('Choose both check-in and check-out dates to search availability.', 'error'); return;
  }
  if (form.checkIn && form.checkOut && form.checkOut <= form.checkIn) {
    toast('Check-out must be after check-in.', 'error'); return;
  }
  grid.innerHTML = '<div class="loading"><i></i>Checking room availability</div>';
  try {
    rooms = await api('/api/public/rooms', {auth:false, query:form});
    document.querySelector('#room-count').textContent = `${rooms.length} room${rooms.length===1?'':'s'} found`;
    grid.innerHTML = rooms.map(roomCard).join('') || `<div class="empty-state"><h3>No rooms match those dates</h3><p>Try a different date range or guest count.</p></div>`;
  } catch (error) {
    grid.innerHTML = `<div class="error-card"><h3>Rooms could not be loaded</h3><p>${esc(error.message)}</p><button class="button ghost" data-action="reload-rooms">Try again</button></div>`;
  }
}

function roomImage(room) { return room.id % 2 ? '/assets/images/guest-room-01.jpg' : '/assets/images/guest-room-02.jpg'; }

function roomCard(room) {
  return `<article class="room-card"><div class="room-card-visual"><img class="room-card-image" src="${roomImage(room)}" alt="Hotel room ${esc(room.roomNumber)}" loading="lazy"><span class="room-visual-index">ROOM ${esc(room.roomNumber)}</span><span class="room-visual-type">${esc(room.type)}</span></div><div class="room-card-content"><div class="room-card-top"><span class="room-type">${esc(room.type)}</span><span class="capacity">Sleeps ${esc(room.capacity)}</span></div>
    <div class="room-number">Room ${esc(room.roomNumber)}</div><div class="room-card-rule"></div>
    ${room.description?`<p class="room-description">${esc(room.description)}</p>`:`<p class="room-description room-description-empty">Room details are available from the hotel team.</p>`}${room.amenities?`<p class="room-amenities"><b>Facilities</b> · ${esc(room.amenities)}</p>`:''}
    <div class="room-card-bottom"><div><strong>${money(room.pricePerNight)}</strong><small> / night</small></div><div class="card-actions"><button class="text-button" data-detail="${room.id}">Details</button><button class="button light-button" data-book="${room.id}">Reserve</button></div></div></div></article>`;
}

async function roomDetails(id) {
  try {
    const room = await api(`/api/public/rooms/${id}`, {auth:false});
    document.body.insertAdjacentHTML('beforeend', `<div class="modal-backdrop" id="guest-modal"><section class="modal room-detail-modal"><div class="modal-head"><div><div class="eyebrow">ROOM DETAILS</div><h2>${esc(room.type)} · ${esc(room.roomNumber)}</h2></div><button class="icon-button" data-action="close" aria-label="Close">×</button></div>
      <img class="room-detail-image" src="${roomImage(room)}" alt="Hotel room ${esc(room.roomNumber)}"><div class="detail-price">${money(room.pricePerNight)} <small>per night</small></div><p>${esc(room.description || 'Room description has not been added yet.')}</p>${room.amenities?`<p><b>Facilities:</b> ${esc(room.amenities)}</p>`:''}
      <div class="detail-facts"><span><small>CAPACITY</small><b>${esc(room.capacity)} guests</b></span><span><small>ROOM TYPE</small><b>${esc(room.type)}</b></span><span><small>STATUS</small><b>${esc(room.status)}</b></span></div>
      <p class="muted detail-note">Room information shown here is maintained by the hotel team.</p><div class="modal-actions"><button class="button light-button" data-book="${room.id}">Reserve this room</button></div></section></div>`);
  } catch(error) { toast(error.message, 'error'); }
}

function openBooking(id) {
  const room = rooms.find(r => r.id === Number(id));
  if (!room) return toast('Refresh the room list and try again.', 'error');
  document.querySelector('#guest-modal')?.remove();
  if (!customer()) { afterAuthRoom=room.id; openAuth('login'); return; }
  const search = Object.fromEntries(new FormData(document.querySelector('#room-search')));
  document.body.insertAdjacentHTML('beforeend', `<div class="modal-backdrop" id="guest-modal"><form class="modal" id="booking-form" data-room-id="${room.id}"><div class="modal-head"><div><div class="eyebrow">NEW RESERVATION</div><h2>${esc(room.type)} · ${esc(room.roomNumber)}</h2></div><button type="button" class="icon-button" data-action="close">×</button></div>
    <div class="detail-price">${money(room.pricePerNight)} <small>per night · up to ${esc(room.capacity)} guests</small></div>
    <div class="form-grid"><label>Check in<input name="checkIn" type="date" min="${today()}" value="${esc(search.checkIn||'')}" required></label><label>Check out<input name="checkOut" type="date" min="${dateIn()}" value="${esc(search.checkOut||'')}" required></label><label>Guests<select name="guests" required>${Array.from({length:room.capacity},(_,i)=>`<option value="${i+1}" ${String(search.guests||1)===String(i+1)?'selected':''}>${i+1}</option>`).join('')}</select></label></div>
    <div class="modal-actions"><button type="button" class="button ghost" data-action="close">Back</button><button class="button light-button" type="submit">Confirm reservation</button></div><p class="fine-print">Availability is confirmed by the server when you reserve.</p></form></div>`);
}

function openAuth(mode='login') {
  document.querySelector('#guest-modal')?.remove();
  document.body.insertAdjacentHTML('beforeend', `<div class="modal-backdrop" id="guest-modal"><form class="modal" id="auth-form" data-mode="${mode}"><div class="modal-head"><div><div class="eyebrow">YOUR STAY, YOUR WAY</div><h2>${mode==='register'?'Create your account':'Welcome back'}</h2></div><button type="button" class="icon-button" data-action="close">×</button></div>
    ${mode==='register'?`<div class="form-grid"><label>Full name<input name="fullName" maxlength="100" required></label><label>Email<input name="email" type="email" maxlength="50" autocomplete="email" required></label><label>Phone<input name="phone" maxlength="30" required></label><label>Identification number<input name="idNumber" maxlength="50" required></label><label class="full-field">Address<input name="address" maxlength="200"></label><label class="full-field">Password<input name="password" type="password" minlength="8" maxlength="100" autocomplete="new-password" required></label></div>`:`<label>Email or username<input name="username" autocomplete="username" required></label><label>Password<input name="password" type="password" autocomplete="current-password" required></label>`}
    <div id="auth-error" class="form-error"></div><div class="modal-actions auth-actions"><button type="button" class="text-button" data-action="auth-switch">${mode==='register'?'Already have an account? Sign in':'New here? Create an account'}</button><button class="button light-button" type="submit">${mode==='register'?'Create account':'Sign in'}</button></div></form></div>`);
}

async function reservations(host) {
  host.innerHTML = '<div class="loading"><i></i>Loading your reservations</div>';
  try {
    reservationCache = await api('/api/account/bookings');
    const currentStays=reservationCache.filter(b=>b.status==='CHECKED_IN'&&b.checkOut>=today());
    const upcoming=reservationCache.filter(b=>b.checkOut>=today()&&b.status==='CONFIRMED').length;
    const closed=reservationCache.length-upcoming-currentStays.length;
    const visible=reservationCache.filter(b=>bookingFilter==='all'||(bookingFilter==='upcoming'&&b.checkOut>=today()&&['CONFIRMED','CHECKED_IN'].includes(b.status))||(bookingFilter==='history'&&(b.checkOut<today()||['CHECKED_OUT','CANCELLED','NO_SHOW'].includes(b.status))));
    host.innerHTML = `<section class="account-heading"><div class="eyebrow">YOUR ACCOUNT</div><h1>My reservations</h1><p>Review stay details, check booking status and manage eligible future bookings.</p><div class="account-summary"><div><b>${upcoming}</b><span>Upcoming stays</span></div><div><b>${currentStays.length}</b><span>Current stays</span></div><div><b>${closed}</b><span>Past or closed</span></div><div><b>${reservationCache.length}</b><span>Total reservations</span></div></div></section><section class="reservation-toolbar"><label>Show<select id="booking-filter"><option value="all" ${bookingFilter==='all'?'selected':''}>All reservations</option><option value="upcoming" ${bookingFilter==='upcoming'?'selected':''}>Upcoming stays</option><option value="history" ${bookingFilter==='history'?'selected':''}>Past and closed</option></select></label><button class="button secondary" data-view="profile">Manage profile</button></section><div class="reservation-list">${visible.map(b=>`<article class="reservation-card"><div><div class="eyebrow">RESERVATION #${b.id}</div><h2>${esc(b.roomType)} · Room ${esc(b.roomNumber)}</h2><p>${esc(b.checkIn)} <span>→</span> ${esc(b.checkOut)} · ${esc(b.guests)} guest${b.guests===1?'':'s'}</p><p class="muted">${b.status==='CONFIRMED'?'Your stay is confirmed.':b.status==='CHECKED_IN'?'You are checked in.':b.status==='CHECKED_OUT'?'Stay completed.':`Reservation ${b.status.toLowerCase().replace('_',' ')}.`}${b.paymentStatus==='PAID'?` Payment recorded: ${b.paymentMethod==='MOBILE_BANKING'?'mobile banking':b.paymentMethod.toLowerCase()}.`:''}</p></div><div class="reservation-side"><b>${money(b.totalPrice)}</b><span class="badge ${String(b.status).toLowerCase()}">${esc(b.status==='NO_SHOW'?'NO SHOW':b.status.replaceAll('_',' '))}</span>${b.status==='CONFIRMED'&&b.checkIn>today()?`<button class="text-button" data-guest-request="${b.id}" data-request-type="CHANGE_DATES">Request date change</button><button class="text-button danger-text" data-guest-request="${b.id}" data-request-type="CANCEL_BOOKING">Request cancellation</button>`:''}${b.status==='CHECKED_IN'?`<button class="button secondary" data-guest-request="${b.id}" data-request-type="ROOM_CLEANING">Request housekeeping</button><button class="text-button" data-guest-request="${b.id}" data-request-type="EXTRA_TOWELS">Request towels</button><button class="text-button" data-guest-request="${b.id}" data-request-type="MAINTENANCE">Report an issue</button><button class="text-button" data-guest-request="${b.id}" data-request-type="OTHER">Other request</button>`:''}${b.status==='CHECKED_OUT'?`<button class="button secondary" data-receipt="${b.id}">Print receipt</button>`:''}</div></article>`).join('') || (reservationCache.length?'<div class="empty-state"><h3>No reservations in this view</h3><p>Choose another filter to review your stays.</p></div>':'<div class="empty-state"><h3>No reservations yet</h3><p>Find a room that suits your trip and make your first reservation.</p><button class="button light-button" data-view="rooms">Browse rooms</button></div>')}</div>`;
    document.querySelector('#booking-filter').addEventListener('change',e=>{bookingFilter=e.target.value;reservations(host)});
  } catch(error) { host.innerHTML = `<div class="error-card"><h3>Reservations unavailable</h3><p>${esc(error.message)}</p><button class="button ghost" data-action="retry-view">Try again</button></div>`; }
}

async function myRequests(host) {
  host.innerHTML = '<div class="loading"><i></i>Loading your requests</div>';
  try {
    const rows = await api('/api/account/requests');
    host.innerHTML = `<section class="account-heading"><div class="eyebrow">YOUR ACCOUNT</div><h1>My requests</h1><p>Track booking changes and requests made during a current stay.</p></section>${rows.length?`<div class="reservation-list">${rows.map(r=>`<article class="reservation-card"><div><div class="eyebrow">REQUEST #${r.id} · BOOKING #${r.bookingId}</div><h2>${esc(r.type.replaceAll('_',' '))} · Room ${esc(r.roomNumber)}</h2><p>${esc(r.details||'No extra details provided.')}</p>${r.requestedCheckIn?`<p>Requested dates: ${esc(r.requestedCheckIn)} → ${esc(r.requestedCheckOut)}</p>`:''}${r.response?`<p class="muted">Hotel response: ${esc(r.response)}</p>`:''}</div><div class="reservation-side"><span class="badge ${esc(r.status.toLowerCase())}">${esc(r.status.replaceAll('_',' '))}</span><small>${esc(r.createdAt.slice(0,10))}</small></div></article>`).join('')}</div>`:'<div class="empty-state"><h3>No requests yet</h3><p>Request a booking change or in-stay service from a reservation.</p><button class="button light-button" data-view="bookings">View reservations</button></div>'}`;
  } catch(error) { host.innerHTML = `<div class="error-card"><h3>Requests unavailable</h3><p>${esc(error.message)}</p><button class="button ghost" data-action="retry-view">Try again</button></div>`; }
}

function openGuestRequest(bookingId,type) {
  const labels={CHANGE_DATES:'Request new stay dates',CANCEL_BOOKING:'Request cancellation',ROOM_CLEANING:'Request room cleaning',EXTRA_TOWELS:'Request extra towels',MAINTENANCE:'Report a room issue',OTHER:'Other request'};
  document.querySelector('#guest-modal')?.remove();
  document.body.insertAdjacentHTML('beforeend',`<div class="modal-backdrop" id="guest-modal"><form class="modal" id="guest-action-form" data-booking-id="${esc(bookingId)}" data-request-type="${esc(type)}"><div class="modal-head"><div><div class="eyebrow">GUEST REQUEST</div><h2>${esc(labels[type]||'Request help')}</h2></div><button type="button" class="icon-button" data-action="close">×</button></div>${type==='CHANGE_DATES'?`<div class="form-grid"><label>New check-in<input type="date" name="requestedCheckIn" min="${dateIn()}" required></label><label>New check-out<input type="date" name="requestedCheckOut" min="${dateIn()}" required></label></div>`:''}<label>${type==='CANCEL_BOOKING'?'Reason (optional)':'Details (optional)'}<input name="details" maxlength="500" placeholder="Add a note for the hotel team"></label>${type==='CHANGE_DATES'?'<p class="muted">Choose future dates. The hotel checks room availability before approving.</p>':''}<p class="muted">${['CHANGE_DATES','CANCEL_BOOKING'].includes(type)?'The hotel team will review this request. A date change or cancellation takes effect only after approval.':'Stay service requests are available after hotel staff checks you in.'}</p><div id="guest-action-error" class="form-error" role="alert"></div><div class="modal-actions"><button type="button" class="button secondary" data-action="close">Back</button><button class="button primary" type="submit">Send request</button></div></form></div>`);
  const checkIn=document.querySelector('#guest-action-form [name="requestedCheckIn"]');
  const checkOut=document.querySelector('#guest-action-form [name="requestedCheckOut"]');
  if(checkIn&&checkOut)checkIn.addEventListener('change',()=>{if(!checkIn.value)return;const next=new Date(`${checkIn.value}T00:00:00`);next.setDate(next.getDate()+1);checkOut.min=localDate(next);if(checkOut.value&&checkOut.value<checkOut.min)checkOut.value=checkOut.min;});
}

function printReceipt(booking) {
  const method = booking.paymentMethod === 'MOBILE_BANKING' ? 'Mobile banking' : (booking.paymentMethod || '—');
  document.querySelector('#guest-modal')?.remove();
  document.body.insertAdjacentHTML('beforeend', `<div class="modal-backdrop" id="guest-modal"><section class="modal receipt-modal"><div class="modal-head"><div><div class="eyebrow">COMPLETED STAY</div><h2>Receipt #${esc(booking.id)}</h2></div><button class="icon-button" data-action="close" aria-label="Close">×</button></div><article class="receipt-paper"><header><span>STAYWISE</span><small>HOTEL RECEIPT</small></header><div class="receipt-row"><span>Reservation</span><b>#${esc(booking.id)}</b></div><div class="receipt-row"><span>Room</span><b>${esc(booking.roomType)} · ${esc(booking.roomNumber)}</b></div><div class="receipt-row"><span>Guests</span><b>${esc(booking.guests)}</b></div><div class="receipt-row"><span>Check in</span><b>${esc(booking.checkIn)}</b></div><div class="receipt-row"><span>Check out</span><b>${esc(booking.checkOut)}</b></div><div class="receipt-row"><span>Payment method</span><b>${esc(method)}</b></div><div class="receipt-row receipt-total"><span>Total paid</span><b>${money(booking.totalPrice)}</b></div><p>Thank you for staying with Staywise.</p></article><div class="modal-actions"><button class="button secondary" data-action="close">Close</button><button class="button primary" data-action="print-receipt-now">Print / Save as PDF</button></div></section></div>`);
}

async function profilePage(host) {
  host.innerHTML = '<div class="loading"><i></i>Loading your profile</div>';
  try {
    const [loadedProfile, bookings] = await Promise.all([api('/api/auth/me'), api('/api/account/bookings')]);
    profile = loadedProfile;
    const activeStays = bookings.filter(booking => booking.status === 'CHECKED_IN');
    const signedIn=document.querySelector('.signed-in');if(signedIn)signedIn.textContent=profile.fullName||profile.email;
    const target = document.querySelector('#guest-content');
    target.innerHTML = `<section class="account-heading"><div class="eyebrow">ACCOUNT SETTINGS</div><h1>Your profile</h1><p>Keep your contact details up to date for your reservations.</p></section>${activeStays.length?`<section class="current-stays"><div class="eyebrow">CURRENT STAY</div>${activeStays.map(stay=>`<article class="current-stay-card"><img src="${roomImage({id:stay.roomId})}" alt="Room ${esc(stay.roomNumber)}"><div><b>${esc(stay.roomType)} · Room ${esc(stay.roomNumber)}</b><span>${esc(stay.checkIn)} → ${esc(stay.checkOut)}</span><small>Checked in · Reservation #${esc(stay.id)}</small></div><span class="badge checked_in">CHECKED IN</span></article>`).join('')}</section>`:''}<form id="profile-form" class="profile-card"><div class="form-grid"><label>Full name<input name="fullName" value="${esc(profile.fullName)}" maxlength="100" required></label><label>Email<input name="email" type="email" value="${esc(profile.email)}" maxlength="50" required></label><label>Phone<input name="phone" value="${esc(profile.phone)}" maxlength="30" required></label><label>Identification number<input name="idNumber" value="${esc(profile.idNumber)}" maxlength="50" required></label><label class="full-field">Address<input name="address" value="${esc(profile.address||'')}" maxlength="200"></label></div><div class="modal-actions"><span id="profile-status" class="muted"></span><button class="button light-button">Save profile</button></div></form>`;
  } catch(error) { host.innerHTML = `<div class="error-card"><h3>Profile unavailable</h3><p>${esc(error.message)}</p><button class="button ghost" data-action="retry-view">Try again</button></div>`; }
}

function toast(message, type='success') {
  const root = document.querySelector('#toast-root');
  const node = document.createElement('div'); node.className=`toast ${type}`; node.textContent=message; root.append(node);
  setTimeout(()=>node.remove(), 4000);
}

document.body.addEventListener('click', async event => {
  const viewButton = event.target.closest('[data-view]');
  if (viewButton) { view=viewButton.dataset.view; if(view!=='rooms'&&!customer()){openAuth('login');return;} shell(); return; }
  const detail = event.target.closest('[data-detail]'); if(detail){roomDetails(detail.dataset.detail);return;}
  const reserve = event.target.closest('[data-book]'); if(reserve){openBooking(reserve.dataset.book);return;}
  const guestRequest=event.target.closest('[data-guest-request]');if(guestRequest){openGuestRequest(guestRequest.dataset.guestRequest,guestRequest.dataset.requestType);return;}
  const receipt = event.target.closest('[data-receipt]'); if(receipt){const booking=reservationCache.find(item=>String(item.id)===receipt.dataset.receipt);if(booking)printReceipt(booking);return;}
  const action = event.target.closest('[data-action]')?.dataset.action;
  if(action==='close'){document.querySelector('#guest-modal')?.remove();return;}
  if(action==='print-receipt-now'){window.print();return;}
  if(action==='logout'){session.clear();profile=null;view='rooms';shell();toast('You have signed out');return;}
  if(action==='auth-login')return openAuth('login');
  if(action==='auth-switch')return openAuth(document.querySelector('#auth-form')?.dataset.mode==='login'?'register':'login');
  if(action==='reload-rooms')return loadRooms();
  if(action==='retry-view')return renderView();
});

document.body.addEventListener('click', event => {
  if(event.target.id==='guest-modal') event.target.remove();
});

document.body.addEventListener('submit', async event => {
  const form=event.target;
  if(form.id==='guest-action-form'){event.preventDefault();const button=form.querySelector('button[type="submit"]');const errorBox=form.querySelector('#guest-action-error');const data=Object.fromEntries(new FormData(form));data.bookingId=Number(form.dataset.bookingId);data.type=form.dataset.requestType;button.disabled=true;button.textContent='Sending…';errorBox.textContent='';try{await api('/api/account/requests',{method:'POST',body:data});document.querySelector('#guest-modal')?.remove();view='requests';shell();toast('Request sent to the hotel team');}catch(error){errorBox.textContent=error.message;button.disabled=false;button.textContent='Send request';}return;}
  if(form.id==='auth-form'){
    event.preventDefault();const mode=form.dataset.mode;const button=form.querySelector('button[type=submit]');button.disabled=true;
    try{
      const data=Object.fromEntries(new FormData(form));
      const result=mode==='register'?await api('/api/auth/register',{method:'POST',auth:false,body:data}):await api('/api/auth/login',{method:'POST',auth:false,body:data});
      if(result.role!=='CUSTOMER')throw new Error('This sign-in is for customer accounts. Use the management portal for staff access.');
      session.set(result);profile=null;document.querySelector('#guest-modal')?.remove();toast(mode==='register'?'Your account is ready.':'Welcome back.');shell();
      if(afterAuthRoom){const id=afterAuthRoom;afterAuthRoom=null;openBooking(id);}
    }catch(error){const err=document.querySelector('#auth-error');if(err)err.textContent=error.message;button.disabled=false;}
    return;
  }
  if(form.id==='booking-form'){
    event.preventDefault();
    const data=Object.fromEntries(new FormData(form));data.roomId=Number(form.dataset.roomId);data.guests=Number(data.guests);
    if(!data.roomId)return toast('Room selection was lost. Please select the room again.','error');
    if(data.checkOut<=data.checkIn)return toast('Check-out must be after check-in.','error');
    const button=form.querySelector('button[type=submit]');button.disabled=true;
    try{const saved=await api('/api/account/bookings',{method:'POST',body:data});document.querySelector('#guest-modal')?.remove();toast(`Reservation #${saved.id} confirmed`);view='bookings';shell();}
    catch(error){toast(error.message,'error');button.disabled=false;}return;
  }
  if(form.id==='profile-form'){
    event.preventDefault();const status=document.querySelector('#profile-status');
    try{profile=await api('/api/auth/me',{method:'PUT',body:Object.fromEntries(new FormData(form))});status.textContent='Profile saved';shell();view='profile';await profilePage(document.querySelector('#guest-content'));toast('Profile updated');}
    catch(error){status.textContent=error.message;status.classList.add('form-error');}return;
  }
});

shell();
